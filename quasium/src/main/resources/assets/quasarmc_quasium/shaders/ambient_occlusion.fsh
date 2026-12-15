#version 330
#extension GL_ARB_separate_shader_objects : require
// Quasium ambient occlusion, pass 1 (see AmbientOcclusion.java): at half resolution, for each pixel look along 4
// screen directions for nearby surfaces rising above its tangent plane (horizon-based AO, GTAO-style) within a fixed
// world radius. Out: r = how open the pixel is (1 = fully open), g = its distance from the camera (for the blur).

uniform sampler2D MainDepth;

layout(std140) uniform AoUniforms {
    mat4 uInvViewProj; // clip -> camera-relative world
    vec4 uScreen;      // xy = full size, zw = half size
    vec4 uParams;      // x = radius (blocks), y = focal length (pixels), z = fade distance (blocks), w = strength
};

layout(location = 0) in vec2 vNdc;
layout(location = 0) out vec4 fragColor;

vec2 gFlip;
ivec2 gFull;

vec3 posAt(ivec2 p, out bool sky) {
    p = clamp(p, ivec2(0), gFull - 1);
    float d = texelFetch(MainDepth, p, 0).r;
    sky = d <= 0.0; // reverse-Z: cleared to 0
    vec2 ndc = ((vec2(p) + 0.5) / vec2(gFull) * 2.0 - 1.0) * gFlip;
    vec4 w = uInvViewProj * vec4(ndc, d, 1.0);
    return w.xyz / w.w;
}

void main() {
    vec2 sx = dFdx(vNdc), sy = dFdy(vNdc);
    gFlip = vec2(sx.x < 0.0 ? -1.0 : 1.0, sy.y < 0.0 ? -1.0 : 1.0);
    gFull = ivec2(uScreen.xy);
    ivec2 hp = ivec2(gl_FragCoord.xy);
    ivec2 px = hp * 2;
    bool sky;
    vec3 c = posAt(px, sky);
    if (sky) { fragColor = vec4(1.0, 1e6, 0.0, 1.0); return; }
    float dist = length(c);
    float R = uParams.x;
    if (dist > uParams.z) { fragColor = vec4(1.0, dist, 0.0, 1.0); return; }

    // face direction from the nearer neighbour on each axis (no smearing across silhouettes)
    bool s1, s2, s3, s4;
    vec3 r = posAt(px + ivec2(1, 0), s1), l = posAt(px - ivec2(1, 0), s2);
    vec3 u = posAt(px + ivec2(0, 1), s3), dn = posAt(px - ivec2(0, 1), s4);
    vec3 dx = (s1 || (!s2 && length(c - l) < length(r - c))) ? c - l : r - c;
    vec3 dy = (s3 || (!s4 && length(c - dn) < length(u - c))) ? c - dn : u - c;
    vec3 n = normalize(cross(dx, dy));
    if (dot(n, c) > 0.0) n = -n; // towards the camera (at the origin)

    float radiusPx = min(R * uParams.y / dist, 96.0);
    if (radiusPx < 2.0) { fragColor = vec4(1.0, dist, 0.0, 1.0); return; }

    // per-pixel rotation and step offset (interleaved gradient noise; the blur pass averages it out)
    float noise = fract(52.9829189 * fract(dot(vec2(hp), vec2(0.06711056, 0.00583715))));
    float noise2 = fract(noise * 7.13 + 0.37);
    const int DIRS = 4;
    const int STEPS = 5;
    float occ = 0.0;
    for (int i = 0; i < DIRS; i++) {
        float a = (float(i) + noise) * (6.2831853 / float(DIRS));
        vec2 dir = vec2(cos(a), sin(a));
        float maxH = 0.0;
        for (int s = 0; s < STEPS; s++) {
            float t = (float(s) + noise2) / float(STEPS);
            t = t * t * radiusPx + 1.0; // denser near the pixel (contact creases)
            ivec2 sp = px + ivec2(round(dir * t));
            if (any(lessThan(sp, ivec2(0))) || any(greaterThanEqual(sp, gFull))) break;
            bool sSky;
            vec3 q = posAt(sp, sSky);
            if (sSky) continue;
            vec3 v = q - c;
            float len = length(v);
            if (len < 1e-4) continue;
            float h = dot(v, n) / len;                    // sine of the horizon above the tangent plane
            float fall = clamp(2.0 - 2.0 * len / R, 0.0, 1.0); // full within R/2, none past R
            maxH = max(maxH, h * fall);
        }
        occ += clamp((maxH - 0.08) / 0.92, 0.0, 1.0); // small angle bias: flat or gently curved = open
    }
    float open = 1.0 - occ / float(DIRS);
    open = mix(open, 1.0, smoothstep(uParams.z * 0.6, uParams.z, dist));
    fragColor = vec4(open, dist, 0.0, 1.0);
}
