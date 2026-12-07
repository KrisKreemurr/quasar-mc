// Quasium: a small C front for NVIDIA Streamline (Reflex, PC Latency markers, DLSS Frame
// Generation), called from Java (FrameGenNative.java) through the Foreign Function API.
// Ported from Quasar Viewer (indra/newview/vkgfx/qlstreamlinevk.cpp).
//
// How Vulkan reaches Streamline: qlsl_boot() loads NVIDIA's sl.interposer.dll (after
// checking NVIDIA's signature) and calls slInit, before Minecraft loads its Vulkan loader.
// Java then points LWJGL (and through it SDL) at the same sl.interposer.dll, so every
// Vulkan call goes through it: the interposer forwards to the real loader and hooks what
// frame generation needs (instance/device creation, the swapchain, present).
//
// Here: no Vulkan calls at all. Java records the inputs (motion vectors, depth, HUD-less
// colour) with Minecraft's own renderer and passes their raw Vulkan handles in; this file
// only talks to Streamline. Windows only; elsewhere everything reports "not available".
#include <cstdint>
#include <cstring>
#include <cmath>
#include <atomic>
#include <deque>
#include <mutex>
#include <string>

#if defined(_WIN32) && !defined(QL_SYNTAX_CHECK)
#include <windows.h>
#define QL_EXPORT extern "C" __declspec(dllexport)
#else
// syntax check on Linux: stand-ins for the few Windows calls
typedef void* HMODULE;
typedef void* FARPROC;
static HMODULE LoadLibraryW(const wchar_t*) { return nullptr; }
static FARPROC GetProcAddress(HMODULE, const char*) { return nullptr; }
static int FreeLibrary(HMODULE) { return 0; }
static int MultiByteToWideChar(unsigned, unsigned long, const char*, int, wchar_t*, int) { return 0; }
#define CP_UTF8 65001
#define QL_EXPORT extern "C"
#endif

#include <sl.h>
#include <sl_consts.h>
#include <sl_reflex.h>
#include <sl_pcl.h>
#include <sl_dlss_g.h>
#if defined(_WIN32) && !defined(QL_SYNTAX_CHECK)
#include <sl_security.h>
#endif

namespace
{
std::mutex sLogLock;
std::deque<std::string> sLog;   // for Java's log (qlsl_take_log)
std::string sNote = "not started";
std::atomic<uint32_t> sGenerated{0};

void log(const std::string& m)
{
    std::lock_guard<std::mutex> g(sLogLock);
    if (sLog.size() > 200) sLog.pop_front();
    sLog.push_back(m);
}

HMODULE sInterposer = nullptr;
bool sRunning = false;
bool sFeaturesStarted = false;
PFun_slInit* q_slInit = nullptr;
PFun_slShutdown* q_slShutdown = nullptr;
PFun_slGetFeatureFunction* q_slGetFeatureFunction = nullptr;
PFun_slGetNewFrameToken* q_slGetNewFrameToken = nullptr;
PFun_slSetTagForFrame* q_slSetTagForFrame = nullptr;
PFun_slSetConstants* q_slSetConstants = nullptr;
PFun_slReflexSetOptions* q_slReflexSetOptions = nullptr;
PFun_slReflexSleep* q_slReflexSleep = nullptr;
PFun_slPCLSetMarker* q_slPCLSetMarker = nullptr;
PFun_slDLSSGSetOptions* q_slDLSSGSetOptions = nullptr;
PFun_slDLSSGGetState* q_slDLSSGGetState = nullptr;
sl::FrameToken* sToken = nullptr;
bool sFGLoaded = false;
int  sFGWanted = 0;          // frames to generate wanted (0 = off)
int  sFGOn = 0;              // frames to generate Streamline was last told (0 = off)
int  sFGMax = 1;             // most frames the GPU can generate (1 = 2x only; RTX 50: 3)
bool sFGFailed = false;
bool sFGArmed = false;       // frame generation may run for the frame being recorded
bool sRebuild = false;
int  sReflexMode = -1;
bool sInputsThisFrame = false;
uint32_t sSwapImages = 0, sSwapW = 0, sSwapH = 0, sSwapFormat = 0;
uint32_t sMotionFormat = 0, sDepthFormat = 0, sHudFormat = 0;
uint32_t sFramesSinceSwapchain = 0;
uint32_t sFrame = 0;
uint32_t sLastStatus = 0, sLastShown = 0;
bool sLoggedTags = false, sLoggedConstants = false;
std::wstring sDir;

void slLog(sl::LogType type, const char* msg)
{
    std::string m(msg ? msg : "");
    while (!m.empty() && (m.back() == '\n' || m.back() == '\r')) m.pop_back();
    if (type == sl::LogType::eError) log("Streamline error: " + m);
    else if (type == sl::LogType::eWarn) log("Streamline warning: " + m);
}

sl::ViewportHandle viewport() { return sl::ViewportHandle(0u); }

int clampFrames(int n) { return n < 1 ? 1 : (n > sFGMax ? sFGMax : n); }

void setFrameGenMode(int frames)
{
    if (!q_slDLSSGSetOptions) return;
    sl::DLSSGOptions o{};
    o.mode = frames > 0 ? sl::DLSSGMode::eOn : sl::DLSSGMode::eOff;
    o.numFramesToGenerate = (uint32_t)(frames > 0 ? frames : 1);
    o.flags = sl::DLSSGFlags::eRetainResourcesWhenOff;
    o.numBackBuffers = sSwapImages;
    o.mvecDepthWidth = sSwapW;
    o.mvecDepthHeight = sSwapH;
    o.colorWidth = sSwapW;
    o.colorHeight = sSwapH;
    o.colorBufferFormat = sSwapFormat;
    o.mvecBufferFormat = sMotionFormat;
    o.depthBufferFormat = sDepthFormat;
    o.hudLessBufferFormat = sHudFormat;
    const sl::Result r = q_slDLSSGSetOptions(viewport(), o);
    if (r != sl::Result::eOk)
    {
        log("DLSS Frame Generation " + std::to_string(frames) + ": q_slDLSSGSetOptions failed (sl::Result "
            + std::to_string((int)r) + ")");
        if (frames > 0) { sFGFailed = true; sNote = "DLSS Frame Generation would not switch on"; return; }
    }
    sFGOn = frames;
    log("DLSS Frame Generation " + (frames > 0 ? std::to_string(frames + 1) + "x" : std::string("off")) + ", "
        + std::to_string(sSwapW) + "x" + std::to_string(sSwapH));
}

bool invert4(const float* m, float* inv)
{
    float t[16];
    t[0] = m[5]*m[10]*m[15]-m[5]*m[11]*m[14]-m[9]*m[6]*m[15]+m[9]*m[7]*m[14]+m[13]*m[6]*m[11]-m[13]*m[7]*m[10];
    t[4] = -m[4]*m[10]*m[15]+m[4]*m[11]*m[14]+m[8]*m[6]*m[15]-m[8]*m[7]*m[14]-m[12]*m[6]*m[11]+m[12]*m[7]*m[10];
    t[8] = m[4]*m[9]*m[15]-m[4]*m[11]*m[13]-m[8]*m[5]*m[15]+m[8]*m[7]*m[13]+m[12]*m[5]*m[11]-m[12]*m[7]*m[9];
    t[12] = -m[4]*m[9]*m[14]+m[4]*m[10]*m[13]+m[8]*m[5]*m[14]-m[8]*m[6]*m[13]-m[12]*m[5]*m[10]+m[12]*m[6]*m[9];
    t[1] = -m[1]*m[10]*m[15]+m[1]*m[11]*m[14]+m[9]*m[2]*m[15]-m[9]*m[3]*m[14]-m[13]*m[2]*m[11]+m[13]*m[3]*m[10];
    t[5] = m[0]*m[10]*m[15]-m[0]*m[11]*m[14]-m[8]*m[2]*m[15]+m[8]*m[3]*m[14]+m[12]*m[2]*m[11]-m[12]*m[3]*m[10];
    t[9] = -m[0]*m[9]*m[15]+m[0]*m[11]*m[13]+m[8]*m[1]*m[15]-m[8]*m[3]*m[13]-m[12]*m[1]*m[11]+m[12]*m[3]*m[9];
    t[13] = m[0]*m[9]*m[14]-m[0]*m[10]*m[13]-m[8]*m[1]*m[14]+m[8]*m[2]*m[13]+m[12]*m[1]*m[10]-m[12]*m[2]*m[9];
    t[2] = m[1]*m[6]*m[15]-m[1]*m[7]*m[14]-m[5]*m[2]*m[15]+m[5]*m[3]*m[14]+m[13]*m[2]*m[7]-m[13]*m[3]*m[6];
    t[6] = -m[0]*m[6]*m[15]+m[0]*m[7]*m[14]+m[4]*m[2]*m[15]-m[4]*m[3]*m[14]-m[12]*m[2]*m[7]+m[12]*m[3]*m[6];
    t[10] = m[0]*m[5]*m[15]-m[0]*m[7]*m[13]-m[4]*m[1]*m[15]+m[4]*m[3]*m[13]+m[12]*m[1]*m[7]-m[12]*m[3]*m[5];
    t[14] = -m[0]*m[5]*m[14]+m[0]*m[6]*m[13]+m[4]*m[1]*m[14]-m[4]*m[2]*m[13]-m[12]*m[1]*m[6]+m[12]*m[2]*m[5];
    t[3] = -m[1]*m[6]*m[11]+m[1]*m[7]*m[10]+m[5]*m[2]*m[11]-m[5]*m[3]*m[10]-m[9]*m[2]*m[7]+m[9]*m[3]*m[6];
    t[7] = m[0]*m[6]*m[11]-m[0]*m[7]*m[10]-m[4]*m[2]*m[11]+m[4]*m[3]*m[10]+m[8]*m[2]*m[7]-m[8]*m[3]*m[6];
    t[11] = -m[0]*m[5]*m[11]+m[0]*m[7]*m[9]+m[4]*m[1]*m[11]-m[4]*m[3]*m[9]-m[8]*m[1]*m[7]+m[8]*m[3]*m[5];
    t[15] = m[0]*m[5]*m[10]-m[0]*m[6]*m[9]-m[4]*m[1]*m[10]+m[4]*m[2]*m[9]+m[8]*m[1]*m[6]-m[8]*m[2]*m[5];
    const float det = m[0]*t[0] + m[1]*t[4] + m[2]*t[8] + m[3]*t[12];
    if (std::fabs(det) < 1e-20f) return false;
    for (int i = 0; i < 16; ++i) inv[i] = t[i] / det;
    return true;
}

// view: world (camera-relative) -> view, proj: view -> clip, reproj: clip -> previous clip.
// All column-major, column vectors (JOML's Matrix4f.get(float[]) order).
void setConstants(const float* view, const float* proj, const float* reproj, bool reset, float nearZ, float farZ)
{
    // Streamline's matrices are row-vector (v * M): a column-major column-vector matrix
    // read row by row is exactly that.
    auto matrix = [](sl::float4x4& dst, const float* m)
    {
        for (uint32_t row = 0; row < 4; ++row)
            dst.setRow(row, sl::float4(m[row * 4 + 0], m[row * 4 + 1], m[row * 4 + 2], m[row * 4 + 3]));
    };
    float invProj[16], prevToCur[16], invView[16];
    const float identity[16] = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
    if (!invert4(proj, invProj)) std::memcpy(invProj, identity, sizeof(invProj));
    if (!invert4(reproj, prevToCur)) std::memcpy(prevToCur, identity, sizeof(prevToCur));
    if (!invert4(view, invView)) std::memcpy(invView, identity, sizeof(invView));
    sl::Constants c{};
    matrix(c.cameraViewToClip, proj);
    matrix(c.clipToCameraView, invProj);
    matrix(c.clipToPrevClip, reproj);
    matrix(c.prevClipToClip, prevToCur);
    matrix(c.clipToLensClip, identity);
    c.jitterOffset = sl::float2(0.f, 0.f);       // Minecraft does not jitter
    c.mvecScale = sl::float2(1.f, 1.f);          // fg_motion.fsh writes UV offsets already
    c.cameraPinholeOffset = sl::float2(0.f, 0.f);
    // Camera axes from the inverse view (columns: right, up, back, position).
    c.cameraPos = sl::float3(invView[12], invView[13], invView[14]);
    c.cameraRight = sl::float3(invView[0], invView[1], invView[2]);
    c.cameraUp = sl::float3(invView[4], invView[5], invView[6]);
    c.cameraFwd = sl::float3(-invView[8], -invView[9], -invView[10]);
    c.cameraNear = nearZ;
    c.cameraFar = farZ;
    c.cameraFOV = proj[5] != 0.f ? 2.f * std::atan(1.f / std::fabs(proj[5])) : 1.f;
    c.cameraAspectRatio = (proj[0] != 0.f) ? std::fabs(proj[5] / proj[0]) : 1.f;
    c.depthInverted = sl::Boolean::eTrue;        // Minecraft 26.3 clears depth to 0 (reverse Z)
    c.cameraMotionIncluded = sl::Boolean::eTrue;
    c.motionVectors3D = sl::Boolean::eFalse;
    c.reset = reset ? sl::Boolean::eTrue : sl::Boolean::eFalse;
    c.orthographicProjection = sl::Boolean::eFalse;
    c.motionVectorsDilated = sl::Boolean::eFalse;
    c.motionVectorsJittered = sl::Boolean::eFalse;
    const sl::Result r = q_slSetConstants(c, *sToken, viewport());
    if (r != sl::Result::eOk && !sLoggedConstants)
    {
        log("DLSS Frame Generation: q_slSetConstants failed (sl::Result " + std::to_string((int)r) + ")");
        sLoggedConstants = true;
    }
}

// One input image: its raw Vulkan handles and description, from Java.
// Layout (8 x int64): image, memory, view, width, height, VkFormat, VkImageUsageFlags, VkImageLayout.
sl::Resource resource(const int64_t* r)
{
    sl::Resource res(sl::ResourceType::eTex2d, (void*)(uintptr_t)r[0], (void*)(uintptr_t)r[1],
                     (void*)(uintptr_t)r[2], (uint32_t)r[7]);
    res.width = (uint32_t)r[3];
    res.height = (uint32_t)r[4];
    res.nativeFormat = (uint32_t)r[5];
    res.mipLevels = 1;
    res.arrayLayers = 1;
    res.usage = (uint32_t)r[6];
    return res;
}
} // namespace

// ---- the C API (FrameGenNative.java) ----

// Loads + checks + starts the interposer from dir (UTF-8; the folder with sl.*.dll). 1 = running.
QL_EXPORT int qlsl_boot(const char* dirUtf8)
{
    if (sInterposer) return 1;
    wchar_t wide[1024] = {};
    if (!dirUtf8 || MultiByteToWideChar(CP_UTF8, 0, dirUtf8, -1, wide, 1023) <= 0)
    {
        sNote = "bad folder";
        return 0;
    }
    sDir = wide;
    const std::wstring path = sDir + L"\\sl.interposer.dll";
#if defined(_WIN32) && !defined(QL_SYNTAX_CHECK)
    // Something (the loading screen?) already loaded the Vulkan loader: SDL would refuse a
    // second, different loader, and Minecraft would lose Vulkan. Leave it alone.
    if (GetModuleHandleW(L"vulkan-1.dll"))
    {
        sNote = "the Vulkan loader was already in use before Quasium could hand it to Streamline";
        return 0;
    }
    if (GetFileAttributesW(path.c_str()) == INVALID_FILE_ATTRIBUTES)
    {
        sNote = "sl.interposer.dll is missing";
        return 0;
    }
    if (!sl::security::verifyEmbeddedSignature(path.c_str()))
    {
        sNote = "sl.interposer.dll does not carry NVIDIA's signature";
        return 0;
    }
#endif
    HMODULE h = LoadLibraryW(path.c_str());
    if (!h) { sNote = "sl.interposer.dll did not load"; return 0; }
    q_slInit = reinterpret_cast<PFun_slInit*>(GetProcAddress(h, "slInit"));
    q_slShutdown = reinterpret_cast<PFun_slShutdown*>(GetProcAddress(h, "slShutdown"));
    q_slGetFeatureFunction = reinterpret_cast<PFun_slGetFeatureFunction*>(GetProcAddress(h, "slGetFeatureFunction"));
    q_slGetNewFrameToken = reinterpret_cast<PFun_slGetNewFrameToken*>(GetProcAddress(h, "slGetNewFrameToken"));
    q_slSetTagForFrame = reinterpret_cast<PFun_slSetTagForFrame*>(GetProcAddress(h, "slSetTagForFrame"));
    q_slSetConstants = reinterpret_cast<PFun_slSetConstants*>(GetProcAddress(h, "slSetConstants"));
    if (!q_slInit || !q_slShutdown || !q_slGetFeatureFunction || !q_slGetNewFrameToken || !GetProcAddress(h, "vkCreateInstance"))
    {
        sNote = "sl.interposer.dll lacks the functions it should have";
        FreeLibrary(h);
        return 0;
    }
    static const sl::Feature features[] = {sl::kFeatureReflex, sl::kFeaturePCL, sl::kFeatureDLSS_G};
    static const wchar_t* dirs[1];
    dirs[0] = sDir.c_str();
    sl::Preferences pref{};
    pref.showConsole = false;
    pref.logLevel = sl::LogLevel::eDefault;
    pref.pathsToPlugins = dirs;
    pref.numPathsToPlugins = 1;
    pref.logMessageCallback = slLog;
    pref.flags = sl::PreferenceFlags::eDisableCLStateTracking | sl::PreferenceFlags::eDisableDebugText |
                 sl::PreferenceFlags::eUseFrameBasedResourceTagging;
    pref.featuresToLoad = features;
    pref.numFeaturesToLoad = 3;
    pref.engine = sl::EngineType::eCustom;
    pref.engineVersion = "Quasar MC (Quasium)";
    pref.projectId = "8b2e4f17-3c6a-4d9e-b051-6f7a2c9d3e84";
    pref.renderAPI = sl::RenderAPI::eVulkan;
    const sl::Result r = q_slInit(pref, sl::kSDKVersion);
    if (r != sl::Result::eOk)
    {
        sNote = "slInit failed (sl::Result " + std::to_string((int)r) + ")";
        FreeLibrary(h);
        return 0;
    }
    sInterposer = h;
    sRunning = true;
    sNote = "running";
    log("Streamline started (Reflex, PC Latency, DLSS Frame Generation requested)");
    return 1;
}

QL_EXPORT int qlsl_running() { return sRunning ? 1 : 0; }

// Why not running, or "running". Valid until the next call that changes it.
QL_EXPORT const char* qlsl_note() { return sNote.c_str(); }

// Copies the oldest queued log line into buf (UTF-8, NUL-terminated). 0 = none left.
QL_EXPORT int qlsl_take_log(char* buf, int cap)
{
    std::lock_guard<std::mutex> g(sLogLock);
    if (sLog.empty() || cap <= 1) return 0;
    const std::string& s = sLog.front();
    const size_t n = s.size() < (size_t)(cap - 1) ? s.size() : (size_t)(cap - 1);
    std::memcpy(buf, s.data(), n);
    buf[n] = 0;
    sLog.pop_front();
    return 1;
}

// Once Vulkan's device exists (first frame): the feature functions the frames call.
static void startFeatures()
{
    if (!sRunning || sFeaturesStarted) return;
    sFeaturesStarted = true;
    auto get = [](sl::Feature f, const char* name) -> void*
    {
        void* fn = nullptr;
        return q_slGetFeatureFunction(f, name, fn) == sl::Result::eOk ? fn : nullptr;
    };
    q_slReflexSetOptions = reinterpret_cast<PFun_slReflexSetOptions*>(get(sl::kFeatureReflex, "slReflexSetOptions"));
    q_slReflexSleep = reinterpret_cast<PFun_slReflexSleep*>(get(sl::kFeatureReflex, "slReflexSleep"));
    q_slPCLSetMarker = reinterpret_cast<PFun_slPCLSetMarker*>(get(sl::kFeaturePCL, "slPCLSetMarker"));
    q_slDLSSGSetOptions = reinterpret_cast<PFun_slDLSSGSetOptions*>(get(sl::kFeatureDLSS_G, "slDLSSGSetOptions"));
    q_slDLSSGGetState = reinterpret_cast<PFun_slDLSSGGetState*>(get(sl::kFeatureDLSS_G, "slDLSSGGetState"));
    sFGLoaded = q_slDLSSGSetOptions && q_slDLSSGGetState && q_slSetTagForFrame && q_slSetConstants && q_slPCLSetMarker &&
                q_slReflexSetOptions;
    if (sFGLoaded)
    {
        sl::DLSSGState st{};
        if (q_slDLSSGGetState(viewport(), st, nullptr) == sl::Result::eOk && st.numFramesToGenerateMax >= 1)
            sFGMax = (int)st.numFramesToGenerateMax;
    }
    else
    {
        sNote = "DLSS Frame Generation not available on this GPU/driver";
    }
    log(std::string("Streamline features: Reflex ") + (q_slReflexSetOptions && q_slReflexSleep ? "loaded" : "not loaded")
        + ", PC Latency markers " + (q_slPCLSetMarker ? "loaded" : "not loaded")
        + ", DLSS Frame Generation " + (sFGLoaded ? "loaded (up to " + std::to_string(sFGMax + 1) + "x)" : "not loaded"));
}

// Top of each frame (before input is read): frame token, Reflex sleep, the frame generation
// state for this frame. framesToGenerate: 0 = off, 1 = 2x, 2 = 3x, 3 = 4x (clamped to the GPU).
QL_EXPORT void qlsl_frame_begin(int reflexMode, int framesToGenerate, int vsync)
{
    if (!sRunning) return;
    if (!sFeaturesStarted) startFeatures();
    ++sFrame;
    ++sFramesSinceSwapchain;
    // A frame recorded without the inputs (a menu without a world, loading): off until they return.
    if (sFGOn && !sInputsThisFrame) setFrameGenMode(0);
    sInputsThisFrame = false;
    const int want = framesToGenerate > 0 ? clampFrames(framesToGenerate) : 0;
    if ((want > 0) != (sFGWanted > 0))
    {
        sFGFailed = false;
        if (sFGLoaded) sRebuild = true;   // Streamline: a new swapchain whenever frame generation is switched
        log(std::string("DLSS Frame Generation ") + (want > 0 ? "wanted" : "not wanted"));
    }
    sFGWanted = want;
    sToken = nullptr;
    if (q_slGetNewFrameToken(sToken, nullptr) != sl::Result::eOk) { sToken = nullptr; return; }
    int mode = reflexMode < 0 ? 0 : (reflexMode > 2 ? 2 : reflexMode);
    if (sFGWanted && sFGLoaded && mode == 0) mode = 1;   // frame generation paces itself through Reflex
    if (mode != sReflexMode && q_slReflexSetOptions)
    {
        sl::ReflexOptions o{};
        o.mode = mode == 2 ? sl::ReflexMode::eLowLatencyWithBoost
                           : (mode == 1 ? sl::ReflexMode::eLowLatency : sl::ReflexMode::eOff);
        const sl::Result r = q_slReflexSetOptions(o);
        log(std::string("Reflex ") + (mode == 2 ? "on + boost" : (mode == 1 ? "on" : "off"))
            + (r == sl::Result::eOk ? "" : " (failed)"));
        sReflexMode = mode;
    }
    if (sReflexMode > 0 && q_slReflexSleep) q_slReflexSleep(*sToken);
    if (q_slPCLSetMarker) q_slPCLSetMarker(sl::PCLMarker::eSimulationStart, *sToken);

    // Frame generation's state for this frame, decided before the frame is recorded.
    bool arm = sFGWanted > 0 && sFGLoaded && !sFGFailed;
    if (arm && vsync)
    {
        static bool logged = false;
        if (!logged) { log("DLSS Frame Generation waits: VSync is on, and under Vulkan it needs it off"); logged = true; }
        arm = false;
    }
    if (arm && (sFramesSinceSwapchain < 3 || !sSwapImages)) arm = false;   // a new swapchain settles first
    if (!arm && sFGOn) setFrameGenMode(0);
    sFGArmed = arm;
    // Generated frames Streamline actually showed (for the F3 line).
    if (sFGOn && q_slDLSSGGetState)
    {
        sl::DLSSGState st{};
        if (q_slDLSSGGetState(viewport(), st, nullptr) == sl::Result::eOk)
        {
            sLastShown = st.numFramesActuallyPresented;
            sLastStatus = (uint32_t)st.status;
            if (st.numFramesActuallyPresented > 1)
                sGenerated.fetch_add(st.numFramesActuallyPresented - 1, std::memory_order_relaxed);
            if ((sFrame % 1200) == 0)
                log("DLSS Frame Generation state: " + std::to_string(st.numFramesActuallyPresented)
                    + " frames shown per real frame, status " + std::to_string((int)st.status)
                    + ", minimum size " + std::to_string(st.minWidthOrHeight));
        }
    }
}

// 0 sim end, 1 render submit start, 2 render submit end, 3 present start, 4 present end
QL_EXPORT void qlsl_marker(int m)
{
    if (!sRunning || !sToken || !q_slPCLSetMarker) return;
    sl::PCLMarker k = sl::PCLMarker::eSimulationEnd;
    switch (m)
    {
    case 0: k = sl::PCLMarker::eSimulationEnd; break;
    case 1: k = sl::PCLMarker::eRenderSubmitStart; break;
    case 2: k = sl::PCLMarker::eRenderSubmitEnd; break;
    case 3: k = sl::PCLMarker::ePresentStart; break;
    case 4: k = sl::PCLMarker::ePresentEnd; break;
    default: return;
    }
    q_slPCLSetMarker(k, *sToken);
}

// Frame generation was switched: Streamline wants the swapchain made again. Cleared by the call.
QL_EXPORT int qlsl_take_swapchain_rebuild()
{
    const bool r = sRebuild;
    sRebuild = false;
    return r ? 1 : 0;
}

// The swapchain was (re)made: its image count, size and VkFormat.
QL_EXPORT void qlsl_swapchain_changed(int imageCount, int w, int h, int format)
{
    sSwapImages = (uint32_t)imageCount; sSwapW = (uint32_t)w; sSwapH = (uint32_t)h; sSwapFormat = (uint32_t)format;
    sFramesSinceSwapchain = 0;
    sFGOn = 0;   // switched on again for the new chain once it settles
}

// Frame generation may run for the frame being recorded: Java records the inputs.
QL_EXPORT int qlsl_armed() { return sRunning && sFGArmed && sToken ? 1 : 0; }

// The frame's inputs (3 x 8 int64, see resource(): motion, depth, HUD-less colour, all in
// VK_IMAGE_LAYOUT_GENERAL at the swapchain's size and orientation) and camera (3 x 16 float:
// view, proj, reproj). Streamline copies the images in cmd (a VkCommandBuffer being
// recorded). 1 = tagged, frame generation on for this frame.
QL_EXPORT int qlsl_tag(void* cmd, const int64_t* res, const float* cam, int reset, float nearZ, float farZ)
{
    if (!sRunning || !sFGArmed || !sToken || !cmd || !res || !cam) return 0;
    if ((uint32_t)res[3] != sSwapW || (uint32_t)res[4] != sSwapH) return 0;
    sMotionFormat = (uint32_t)res[5];
    sDepthFormat = (uint32_t)res[8 + 5];
    sHudFormat = (uint32_t)res[16 + 5];
    setConstants(cam, cam + 16, cam + 32, reset != 0, nearZ, farZ);
    sl::Resource motion = resource(res);
    sl::Resource depth = resource(res + 8);
    sl::Resource hud = resource(res + 16);
    const sl::Extent ext{0, 0, sSwapW, sSwapH};
    const sl::ResourceTag tags[3] = {
        sl::ResourceTag(&depth, sl::kBufferTypeDepth, sl::ResourceLifecycle::eOnlyValidNow, &ext),
        sl::ResourceTag(&motion, sl::kBufferTypeMotionVectors, sl::ResourceLifecycle::eOnlyValidNow, &ext),
        sl::ResourceTag(&hud, sl::kBufferTypeHUDLessColor, sl::ResourceLifecycle::eOnlyValidNow, &ext),
    };
    const sl::Result r = q_slSetTagForFrame(*sToken, viewport(), tags, 3, reinterpret_cast<sl::CommandBuffer*>(cmd));
    if (r != sl::Result::eOk && !sLoggedTags)
    {
        log("DLSS Frame Generation: q_slSetTagForFrame failed (sl::Result " + std::to_string((int)r) + ")");
        sLoggedTags = true;
    }
    if (sFGOn != sFGWanted) setFrameGenMode(sFGWanted);
    sInputsThisFrame = true;
    return 1;
}

// Frames to generate Streamline is running with (0 = off).
QL_EXPORT int qlsl_frame_gen_on() { return sRunning ? sFGOn : 0; }
// Most frames this GPU can generate per real frame (1 = 2x, 3 = 4x); 0 = frame generation not available.
QL_EXPORT int qlsl_frame_gen_max() { return sFGLoaded ? sFGMax : 0; }
// Generated frames shown since the last call.
QL_EXPORT int qlsl_take_generated() { return (int)sGenerated.exchange(0, std::memory_order_relaxed); }
// Last DLSSGState: status bits (DLSSGStatus) and frames shown per real frame.
QL_EXPORT int qlsl_status() { return (int)sLastStatus; }
QL_EXPORT int qlsl_frames_shown() { return (int)sLastShown; }

QL_EXPORT void qlsl_shutdown()
{
    if (sRunning && q_slShutdown) q_slShutdown();
    sRunning = false;
}
