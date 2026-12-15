#version 330
// needed for "layout(location = 0)" as of MC 26.3
#extension GL_ARB_separate_shader_objects : require
// Quasium player shadows (see PlayerShadows.java). For each screen pixel: rebuild its world position from the main
// depth image, snap it to the centre of the texture pixel it lies on (crisp, pixel-stepped shadow edges that line up
// with block textures), then look it up in the players' shadow map seen from the sun.

uniform sampler2D MainDepth;
uniform sampler2D ShadowDepth;   // players, redrawn every frame
uniform sampler2D TerrainDepth;  // terrain, cached at the sun step below the real sun angle
uniform sampler2D TerrainDepth2; // terrain, cached at the sun step above (blended in by uTerrainParams.w)
uniform sampler2D FarDepth;      // far cascade: coarse terrain out to the shadow distance (8 / 16 chunks)
uniform sampler2D PlayerData;  // players: camera-relative skin-pixel centre (xyz) + packed true normal (w, 0 = none)
uniform sampler2D PlayerDepth; // the depth those players were drawn at
uniform sampler2D EntityFar;   // mobs, vehicles, trains 14-64 blocks away (coarse, redrawn 20/s)
uniform sampler2D Inset0;      // character maps: a sharp sun shadow map following each nearby player
uniform sampler2D Inset1;
uniform sampler2D Inset2;
uniform sampler2D Inset3;
uniform sampler2D MainColorCopy; // lit-shadows-1: the picture before this pass (its alpha marks lit terrain)

layout(std140) uniform ShadowUniforms
{
    mat4 uInvViewProj;    // inverse(main projection * view rotation): clip space -> camera-relative world
    mat4 uShadowViewProj; // camera-relative world -> shadow-map clip space (orthographic, reverse-Z)
    vec4 uCamFrac;        // xyz = camera position minus its block corner, w = texture pixels per block (16 / 32)
    vec4 uParams;         // x = strength, y = depth bias, z = normal offset (blocks), w = soft radius (shadow-map uv)
    vec4 uScreen;         // xy = screen size in pixels, z = style (0 pixel, 1 smooth pixel, 2 hard, 3 soft), w = 1 / map size
    vec4 uSun;            // xyz = direction towards the sun
    vec4 uMap;            // xyz = camera's block corner relative to the block map origin, w = block shadows on
    vec4 uMap2;           // x = highest map row with anything that blocks sunlight (-1 = none),
                          // y = where the near terrain map fades out, z = shadow distance (blocks),
                          // w = pass: 0 world, 1 players only (shade from terrain, not from players), 2 everything
    mat4 uTerrainViewProj; // camera-relative world -> cached terrain map clip space
    vec4 uTerrainParams;   // x = 1 / terrain map size, y = terrain map valid, z = terrain normal offset (blocks),
                           // w = blend towards the next sun step's map (0 = first map only)
    mat4 uTerrainViewProj2; // camera-relative world -> the next sun step's terrain map clip space
    mat4 uFarViewProj;      // camera-relative world -> far cascade clip space
    vec4 uFarParams;        // x = 1 / far map size, y = far map valid, z = normal offset (blocks), w = depth bias
    vec4 uShadowTint;       // rgb = share of each channel kept in full shadow (0 = plain darkening; a little blue kept at
                            // golden hour / under the moon). The pass multiplies the picture by its output.
    mat4 uInsetViewProj[4]; // camera-relative world -> each character map's clip space (orthographic, reverse-Z)
    vec4 uInsetParams;      // x = character maps in use, y = 1 / map size, z = blocks -> map depth, w = normal offset (blocks)
    vec4 uBody;             // x = terrain shade on bodies, y = skip lit terrain (marker alpha in MainColorCopy)
    mat4 uEntViewProj;      // camera-relative world -> far entity map clip space
    vec4 uEntParams;        // x = 1 / map size, y = valid, z = normal offset (blocks), w = depth bias
};

// block shadows: 64x64x64 blocks, 1 bit each, index x + 64 * (z + 64 * y) (see BlockShadowMap.java)
layout(std140) uniform BlockSolid { uvec4 solidBits[2048]; };  // blocks sunlight: solid blocks and leaves
layout(std140) uniform BlockLeaves { uvec4 leafBits[2048]; };  // sky light step, low bit
layout(std140) uniform BlockSkyHi { uvec4 skyHiBits[2048]; };  // sky light step, high bit

layout(location = 0) in vec2 vNdc;

layout(location = 0) out vec4 fragColor;

vec2 gFlip;

vec3 worldAt(ivec2 px, vec2 ndc)
{
    float d = texelFetch(MainDepth, px, 0).r;
    vec4 p = uInvViewProj * vec4(ndc, d, 1.0);
    return p.xyz / p.w;
}

vec3 snapAxes(vec3 q, bvec3 axes, float n)
{
    vec3 s = (floor(q * n) + 0.5) / n;
    return mix(q, s, vec3(axes));
}

vec3 unpackNormal(float w)
{
    float v = w - 1.0;
    float zSign = 1.0;
    if (v >= 65536.0) { v -= 65536.0; zSign = -1.0; }
    float y = floor(v / 256.0);
    float x = v - y * 256.0;
    vec2 xy = vec2(x, y) / 255.0 * 2.0 - 1.0;
    return normalize(vec3(xy, zSign * sqrt(max(0.0, 1.0 - dot(xy, xy)))));
}

bool mapBit(bool roofLayer, ivec3 c)
{
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, ivec3(64)))) return false;
    int i = c.x + 64 * (c.z + 64 * c.y);
    int w = i >> 5;
    uint bit = 1u << uint(i & 31);
    uint word = roofLayer ? leafBits[w >> 2][w & 3] : solidBits[w >> 2][w & 3];
    return (word & bit) != 0u;
}

bool skyHiBit(ivec3 c)
{
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, ivec3(64)))) return false;
    int i = c.x + 64 * (c.z + 64 * c.y);
    int w = i >> 5;
    return (skyHiBits[w >> 2][w & 3] & (1u << uint(i & 31))) != 0u;
}

// how much sun shadow the open block in front of the surface gets, by its sky light: open sky 1, 10-12: 0.75,
// 6-9: 0.4, below 6: 0. Vanilla already darkens caves and deep indoors gradually; fading with it leaves no hard edge
// at cave mouths (and overhangs / pits keep their shadows).
float skyStepFactor(ivec3 c)
{
    int step = (mapBit(true, c) ? 1 : 0) + (skyHiBit(c) ? 2 : 0);
    return step == 0 ? 1.0 : step == 1 ? 0.75 : step == 2 ? 0.4 : 0.0;
}

// blended between the 8 nearest open blocks (solid ones skipped: they have no sky light of their own), so the fade
// under overhangs and at cave mouths is smooth instead of stepping block by block
float skyShadowFactor(vec3 pos)
{
    if (uMap.w < 0.5) return 1.0;
    vec3 m = pos + uCamFrac.xyz + uMap.xyz - 0.5;
    ivec3 b = ivec3(floor(m));
    vec3 f = m - floor(m);
    float sum = 0.0, wsum = 0.0;
    for (int i = 0; i < 8; i++) {
        ivec3 o = ivec3(i & 1, (i >> 1) & 1, (i >> 2) & 1);
        ivec3 c = b + o;
        if (mapBit(false, c)) continue;
        vec3 wv = mix(1.0 - f, f, vec3(o));
        float w = wv.x * wv.y * wv.z;
        sum += w * skyStepFactor(c);
        wsum += w;
    }
    if (wsum < 1e-4) return skyStepFactor(ivec3(floor(pos + uCamFrac.xyz + uMap.xyz)));
    return sum / wsum;
}

// fraction of a 2x2 neighbourhood of the cached terrain map that is in shadow (same filter as the hard player style)
float terrainMapCoverage(sampler2D map, mat4 viewProj, vec3 pos, float texel, float bias)
{
    vec4 sc = viewProj * vec4(pos, 1.0);
    vec3 sn = sc.xyz / sc.w;
    if (abs(sn.x) >= 1.0 || abs(sn.y) >= 1.0) return 0.0;
    vec2 uv = 0.5 + 0.5 * sn.xy * gFlip;
    float ref = sn.z + bias;
    float t = texel;
    float hits = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2((i & 1) == 0 ? -0.5 : 0.5, (i & 2) == 0 ? -0.5 : 0.5) * t;
        hits += textureLod(map, uv + o, 0.0).r > ref ? 1.0 : 0.0;
    }
    return hits * 0.25;
}

// bilinear-weighted PCF: the 2x2 map pixels around the point, weighted by how close it is to each, so a point moving
// across the map fades through a pixel edge instead of stepping (bodies: they slide over the world-fixed map)
float terrainMapCoverageSmooth(sampler2D map, mat4 viewProj, vec3 pos, float texel, float bias)
{
    vec4 sc = viewProj * vec4(pos, 1.0);
    vec3 sn = sc.xyz / sc.w;
    if (abs(sn.x) >= 1.0 || abs(sn.y) >= 1.0) return 0.0;
    vec2 uv = 0.5 + 0.5 * sn.xy * gFlip;
    float ref = sn.z + bias;
    vec2 g = uv / texel - 0.5;
    vec2 b = floor(g);
    vec2 f = g - b;
    float s00 = textureLod(map, (b + vec2(0.5, 0.5)) * texel, 0.0).r > ref ? 1.0 : 0.0;
    float s10 = textureLod(map, (b + vec2(1.5, 0.5)) * texel, 0.0).r > ref ? 1.0 : 0.0;
    float s01 = textureLod(map, (b + vec2(0.5, 1.5)) * texel, 0.0).r > ref ? 1.0 : 0.0;
    float s11 = textureLod(map, (b + vec2(1.5, 1.5)) * texel, 0.0).r > ref ? 1.0 : 0.0;
    return mix(mix(s00, s10, f.x), mix(s01, s11, f.x), f.y);
}

// the two sun-step maps blended by where the sun is between them: shadows glide instead of snapping each step
float terrainCoverage(vec3 pos)
{
    float a = terrainMapCoverage(TerrainDepth, uTerrainViewProj, pos, uTerrainParams.x, uParams.y);
    if (uTerrainParams.w <= 0.0) return a;
    return mix(a, terrainMapCoverage(TerrainDepth2, uTerrainViewProj2, pos, uTerrainParams.x, uParams.y), uTerrainParams.w);
}

bool inShadow(vec3 pos)
{
    vec4 sc = uShadowViewProj * vec4(pos, 1.0);
    vec3 sn = sc.xyz / sc.w;
    if (abs(sn.x) >= 1.0 || abs(sn.y) >= 1.0) return false;
    vec2 uv = 0.5 + 0.5 * sn.xy * gFlip;
    // reverse-Z: larger = nearer the sun. 0 = nothing drawn there.
    return textureLod(ShadowDepth, uv, 0.0).r > sn.z + uParams.y;
}

const vec2 POISSON[12] = vec2[](
    vec2(-0.326, -0.406), vec2(-0.840, -0.074), vec2(-0.696, 0.457), vec2(-0.203, 0.621),
    vec2(0.962, -0.195), vec2(0.473, -0.480), vec2(0.519, 0.767), vec2(0.185, -0.893),
    vec2(0.507, 0.064), vec2(0.896, 0.412), vec2(-0.322, -0.933), vec2(-0.792, -0.598));

// fraction of the area around pos that is in shadow, sampled in the shadow map:
// mode 0 = 2x2 at half-pixel offsets (hard edge, steady), 1 = 3x3 one map pixel apart, 2 = 12-tap disc of radius r
float coverage(vec3 pos, int mode, float r)
{
    vec4 sc = uShadowViewProj * vec4(pos, 1.0);
    vec3 sn = sc.xyz / sc.w;
    if (abs(sn.x) >= 1.0 || abs(sn.y) >= 1.0) return 0.0;
    vec2 uv = 0.5 + 0.5 * sn.xy * gFlip;
    float ref = sn.z + uParams.y;
    float t = uScreen.w;
    float hits = 0.0;
    float n = 0.0;
    if (mode == 0) {
        for (int i = 0; i < 4; i++) {
            vec2 o = vec2((i & 1) == 0 ? -0.5 : 0.5, (i & 2) == 0 ? -0.5 : 0.5) * t;
            hits += textureLod(ShadowDepth, uv + o, 0.0).r > ref ? 1.0 : 0.0;
            n += 1.0;
        }
    } else if (mode == 1) {
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                hits += textureLod(ShadowDepth, uv + vec2(x, y) * t, 0.0).r > ref ? 1.0 : 0.0;
                n += 1.0;
            }
        }
    } else {
        // a wider disc softens more; the reference is pushed back a little so the wide taps do not self-shadow
        float softRef = ref + uParams.y * 2.0;
        for (int i = 0; i < 12; i++) {
            hits += textureLod(ShadowDepth, uv + POISSON[i] * r, 0.0).r > softRef ? 1.0 : 0.0;
            n += 1.0;
        }
    }
    return hits / n;
}

// terrain shade on a body: smooth filtering, and an offset off the surface that grows as the sun grazes it
float bodyTerrainCoverage(vec3 p, vec3 nrm, float ndl)
{
    if (!(uTerrainParams.y > 0.5 || uFarParams.y > 0.5)) return 0.0;
    float slope = 1.0 + 2.0 * (1.0 - ndl);
    float dist = length(p.xz);
    float nearW = uTerrainParams.y > 0.5 ? 1.0 - smoothstep(uMap2.y - 8.0, uMap2.y, dist) : 0.0;
    float tc = 0.0;
    if (nearW > 0.0) {
        vec3 q = p + nrm * uTerrainParams.z * slope;
        float a = terrainMapCoverageSmooth(TerrainDepth, uTerrainViewProj, q, uTerrainParams.x, uParams.y);
        if (uTerrainParams.w > 0.0)
            a = mix(a, terrainMapCoverageSmooth(TerrainDepth2, uTerrainViewProj2, q, uTerrainParams.x, uParams.y), uTerrainParams.w);
        tc += nearW * a;
    }
    float farFade = uFarParams.y > 0.5 ? 1.0 - smoothstep(uMap2.z - 16.0, uMap2.z, dist) : 0.0;
    if (farFade > 0.0) {
        vec3 q = p + nrm * uFarParams.z * slope;
        if (nearW < 1.0)
            tc += (1.0 - nearW) * farFade * terrainMapCoverageSmooth(FarDepth, uFarViewProj, q, uFarParams.x, uFarParams.w);
        if (nearW > 0.0)
            tc = max(tc, farFade * terrainMapCoverageSmooth(FarDepth, uFarViewProj, q, uFarParams.x, uFarParams.w * 160.0));
    }
    return tc;
}

float insetLookup(sampler2D map, mat4 viewProj, vec3 pos, float ref0)
{
    vec4 sc = viewProj * vec4(pos, 1.0);
    vec3 sn = sc.xyz / sc.w;
    if (abs(sn.x) >= 0.999 || abs(sn.y) >= 0.999) return 0.0;
    vec2 uv = 0.5 + 0.5 * sn.xy * gFlip;
    float ref = sn.z + ref0;
    float t = uInsetParams.y;
    float hits = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2((i & 1) == 0 ? -0.5 : 0.5, (i & 2) == 0 ? -0.5 : 0.5) * t;
        hits += textureLod(map, uv + o, 0.0).r > ref ? 1.0 : 0.0;
    }
    return hits * 0.25;
}

// players' shadows on a body (its own included), from the character maps that follow each player
float characterCoverage(vec3 p, vec3 nrm, float ndl)
{
    int n = int(uInsetParams.x + 0.5);
    if (n <= 0) return 0.0;
    // normal offset and depth bias scaled by how steeply the sun meets the surface (slope-scaled bias): a face the
    // sun only grazes needs more room before its own surface stops shadowing it
    float tanA = clamp(sqrt(max(0.0, 1.0 - ndl * ndl)) / max(ndl, 0.05), 0.0, 4.0);
    vec3 q = p + nrm * uInsetParams.w * (1.0 + tanA);
    float bias = (0.008 + 0.012 * tanA) * uInsetParams.z;
    float c = insetLookup(Inset0, uInsetViewProj[0], q, bias);
    if (n > 1) c = max(c, insetLookup(Inset1, uInsetViewProj[1], q, bias));
    if (n > 2) c = max(c, insetLookup(Inset2, uInsetViewProj[2], q, bias));
    if (n > 3) c = max(c, insetLookup(Inset3, uInsetViewProj[3], q, bias));
    return c;
}

// far entity map: 2x2 at half-pixel offsets, like the hard player style
float entityFarCoverage(vec3 pos)
{
    if (uEntParams.y < 0.5) return 0.0;
    return terrainMapCoverage(EntityFar, uEntViewProj, pos, uEntParams.x, uEntParams.w);
}

void main()
{
    // derivatives first (before any discard): one pixel step in clip space, and which way clip-space y runs on screen
    vec2 sx = dFdx(vNdc);
    vec2 sy = dFdy(vNdc);
    gFlip = vec2(sx.x < 0.0 ? -1.0 : 1.0, sy.y < 0.0 ? -1.0 : 1.0);

    ivec2 size = ivec2(uScreen.xy);
    ivec2 px = clamp(ivec2(gl_FragCoord.xy), ivec2(0), size - 1);
    float d = texelFetch(MainDepth, px, 0).r;
    if (d <= 0.0) discard; // sky (reverse-Z: cleared to 0)

    // players: their own skin-pixel centres and true normals (where the visible surface is the one in the data)
    vec4 pdata = texelFetch(PlayerData, px, 0);
    float pdepth = texelFetch(PlayerDepth, px, 0).r;
    int style = int(uScreen.z + 0.5);
    if (uMap2.w > 0.5 && pdata.w > 0.5 && abs(pdepth - d) <= max(1e-7, d * 1e-4)) { // (pass 0 has no player data)
        vec3 pn = unpackNormal(pdata.w);
        float ndl = dot(pn, uSun.xyz);
        if (ndl < 0.08) discard; // turned away from the sun: the model's own shading darkens it
        // players' shadows (own and each other's) from the character maps: locked to each body, so they hold still
        float cov = characterCoverage(pdata.xyz, pn, ndl);
        // shade from terrain and trees, smoothly filtered: a moving body glides through leaf shade
        if (uBody.x > 0.5 && cov < 1.0) {
            float tc = bodyTerrainCoverage(pdata.xyz, pn, ndl);
            if (tc > 0.0) cov = max(cov, tc * skyShadowFactor(pdata.xyz + pn * 0.5));
        }
        if (cov <= 0.0) discard;
        fragColor = vec4(1.0 - uParams.x * cov * (1.0 - uShadowTint.rgb), 1.0);
        return;
    }

    if (uMap2.w > 0.5 && uMap2.w < 1.5) discard; // players-only pass: the world was shaded earlier
    // lit-shadows-1: terrain drawn by the lit pipeline shaded itself (only its sunlight); leave it, and put its alpha
    // back to 1 (this pipeline writes the output's alpha)
    if (uBody.y > 0.5 && abs(texelFetch(MainColorCopy, px, 0).a - 254.0 / 255.0) < 0.5 / 255.0) {
        fragColor = vec4(1.0);
        return;
    }
    vec3 p = worldAt(px, vNdc);
    // surface direction from the neighbours, taking the closer one on each axis so edges between objects do not mix
    vec3 pr = worldAt(min(px + ivec2(1, 0), size - 1), vNdc + sx);
    vec3 pl = worldAt(max(px - ivec2(1, 0), ivec2(0)), vNdc - sx);
    vec3 pu = worldAt(min(px + ivec2(0, 1), size - 1), vNdc + sy);
    vec3 pd = worldAt(max(px - ivec2(0, 1), ivec2(0)), vNdc - sy);
    vec3 dx = dot(pr - p, pr - p) < dot(p - pl, p - pl) ? pr - p : p - pl;
    vec3 dy = dot(pu - p, pu - p) < dot(p - pd, p - pd) ? pu - p : p - pd;
    vec3 nrm = cross(dx, dy);
    if (dot(nrm, nrm) < 1e-20) discard;
    nrm = normalize(nrm);
    if (dot(nrm, p) > 0.0) nrm = -nrm; // face the camera (which sits at the origin)

    // the face's axis: block faces are axis-aligned, but a normal rebuilt from depth is noisy at grazing angles, so take
    // the nearest axis whenever it clearly leads, and use that clean axis for the offset too
    vec3 an = abs(nrm);
    float lead = max(an.x, max(an.y, an.z));
    vec3 axis = vec3(0.0);
    if (lead > 0.75) {
        axis = an.x >= an.y && an.x >= an.z ? vec3(1.0, 0.0, 0.0)
             : (an.y >= an.z ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0));
        nrm = axis * sign(dot(nrm, axis));
    }
    // surfaces turned away from the sun (or only grazed by it) get no sunlight to block: the model and block shading
    // already darken them, and a depth test that skims along them splits them into half-lit diagonals
    // (0.02 = about 1 degree: at sunset/sunrise and under a low moon the ground itself is only grazed, and a higher cut
    // dropped every shadow on flat ground below ~4.6 degrees)
    if (dot(nrm, uSun.xyz) < 0.02) discard;

    float cov;
    if (style >= 2) {
        // hard / soft: the true surface point, not locked to the texture grid
        cov = coverage(p + nrm * uParams.z, style == 2 ? 0 : 2, uParams.w);
    } else if (lead > 0.75) {
        // pixel styles: the centre of the texture pixel this point lies on, sampled across that pixel's area
        vec3 q = snapAxes(p + uCamFrac.xyz, not(bvec3(axis)), uCamFrac.w) - uCamFrac.xyz + nrm * uParams.z;
        vec3 tu = (axis.x > 0.5 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)) / uCamFrac.w;
        vec3 tv = (axis.z > 0.5 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0)) / uCamFrac.w;
        float hits = 0.0;
        float n = 0.0;
        if (style == 0) {
            // four points at a quarter pixel: shadowed when at least two are (one point flickers on caster edges)
            for (int i = 0; i < 4; i++) {
                vec3 o = (((i & 1) == 0 ? -0.25 : 0.25) * tu) + (((i & 2) == 0 ? -0.25 : 0.25) * tv);
                hits += inShadow(q + o) ? 1.0 : 0.0;
                n += 1.0;
            }
            cov = hits * 2.0 >= n ? 1.0 : 0.0;
        } else {
            // smooth pixel: 3x3 points across the pixel, darkness = how much of the pixel is covered
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    hits += inShadow(q + (float(x) * tu + float(y) * tv) / 3.0) ? 1.0 : 0.0;
                    n += 1.0;
                }
            }
            cov = hits / n;
        }
    } else {
        // not a block face (curved or turned surface): no grid to snap to
        cov = coverage(p + nrm * uParams.z, style == 0 ? 0 : 1, 0.0);
        if (style == 0) cov = cov >= 0.5 ? 1.0 : 0.0;
    }
    if (cov < 1.0) cov = max(cov, entityFarCoverage(p + nrm * uEntParams.z));
    // block shadows come from the terrain in the shadow map: none indoors / in caves, and faded before the map's edge
    if ((uTerrainParams.y > 0.5 || uFarParams.y > 0.5) && cov < 1.0) {
        // near map (sharp) up close, handing over to the far cascade (coarse) out to the shadow distance
        float dist = length(p.xz);
        float nearEnd = uMap2.y;
        float nearW = uTerrainParams.y > 0.5 ? 1.0 - smoothstep(nearEnd - 8.0, nearEnd, dist) : 0.0;
        float tc = 0.0;
        if (nearW > 0.0) tc += nearW * terrainCoverage(p + nrm * uTerrainParams.z);
        float farFade = uFarParams.y > 0.5 ? 1.0 - smoothstep(uMap2.z - 16.0, uMap2.z, dist) : 0.0;
        if (nearW < 1.0 && farFade > 0.0) {
            tc += (1.0 - nearW) * farFade * terrainMapCoverage(FarDepth, uFarViewProj, p + nrm * uFarParams.z,
                    uFarParams.x, uFarParams.w);
        }
        // big casters outside the near map (a mountain or ravine wall further than ~64 blocks, or too far towards the
        // sun) still shade the near area: use the far map there too, but only for casters at least ~24 blocks nearer
        // the sun than the surface, so small nearby things keep their sharp near-map shadows
        if (nearW > 0.0 && farFade > 0.0) {
            float distant = terrainMapCoverage(FarDepth, uFarViewProj, p + nrm * uFarParams.z, uFarParams.x,
                    uFarParams.w * 160.0);
            tc = max(tc, distant * farFade);
        }
        cov = max(cov, tc);
    }
    if (cov > 0.0) cov *= skyShadowFactor(p + nrm * 0.5); // the open block in front of the face
    if (cov <= 0.0) discard;
    fragColor = vec4(1.0 - uParams.x * cov * (1.0 - uShadowTint.rgb), 1.0);
}
