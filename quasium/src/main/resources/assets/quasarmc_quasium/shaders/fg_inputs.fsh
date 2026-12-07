#version 330
// needed for "layout(location = 0)" as of MC 26.3
#extension GL_ARB_separate_shader_objects : require
// Quasium frame generation inputs for NVIDIA Streamline (FrameGen.java), written in the swapchain's orientation:
// Minecraft's picture is flipped top to bottom when it is copied to the window, so output row r comes from source
// row (height - 1 - r).
//   FG_MODE 0: camera motion vectors (RG): where this pixel was last frame minus where it is now, in screen UV
//              (x right, y down), from the main depth and the camera's reprojection
//   FG_MODE 1: depth (R), as it is (reverse Z: 0 = far)
//   FG_MODE 2: the HUD-less colour

#if FG_MODE == 2
uniform sampler2D MainColor;
#else
uniform sampler2D MainDepth;
#endif

layout(std140) uniform FgUniforms
{
    mat4 uReproj;  // current clip -> previous frame's clip (camera-relative, both frames)
    vec4 uScreen;  // xy = size in pixels
};

layout(location = 0) in vec2 vNdc;

layout(location = 0) out vec4 fragColor;

void main()
{
    // one pixel step in clip space, in this pass (and the main target's, drawn the same way)
    vec2 sx = dFdx(vNdc);
    vec2 sy = dFdy(vNdc);
    ivec2 size = ivec2(uScreen.xy);
    ivec2 px = ivec2(gl_FragCoord.xy);
    ivec2 src = clamp(ivec2(px.x, size.y - 1 - px.y), ivec2(0), size - 1);
#if FG_MODE == 2
    fragColor = texelFetch(MainColor, src, 0);
#elif FG_MODE == 1
    fragColor = vec4(texelFetch(MainDepth, src, 0).r, 0.0, 0.0, 1.0);
#else
    float d = texelFetch(MainDepth, src, 0).r;
    // the source row mirrors this one, so its clip-space y is mirrored too
    vec2 ndc = vec2(vNdc.x, -vNdc.y);
    vec4 prev = uReproj * vec4(ndc, d, 1.0);
    vec2 m = vec2(0.0);
    if (prev.w > 1e-6 && abs(sx.x) > 0.0 && abs(sy.y) > 0.0) {
        vec2 dn = prev.xy / prev.w - ndc;
        // clip space -> swapchain UV: x one pixel per sx.x; y a swapchain row down is a source row up (-sy.y)
        m = vec2(dn.x / (sx.x * uScreen.x), -dn.y / (sy.y * uScreen.y));
    }
    fragColor = vec4(m, 0.0, 1.0);
#endif
}
