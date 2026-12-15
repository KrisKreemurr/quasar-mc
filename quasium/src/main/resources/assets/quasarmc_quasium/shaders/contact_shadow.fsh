#version 330
#extension GL_ARB_separate_shader_objects : require
// Quasium contact shadows (lit-shadows-3): a short march towards the sun through the depth image, for the fine shade the
// shadow maps miss where things touch or nearly touch (a part resting on a thigh, the fold under a buttock, fingers on a
// hip): the maps need a little push-off and bias to avoid acne, and that is exactly enough to step past a thin contact
// shadow. Only near the camera, only on surfaces facing the sun. Multiplies the picture like the shadow pass.

uniform sampler2D MainDepth;

layout(std140) uniform ContactUniforms
{
    mat4 uInvViewProj; // clip -> camera-relative world
    mat4 uViewProj;    // camera-relative world -> clip
    vec4 uSun;         // xyz towards the sun, w = strength
    vec4 uTint;        // rgb = share of each channel kept in shade
    vec4 uScreen;      // xy screen size, z = max distance (blocks), w = ray length (blocks)
    vec4 uCount;       // x = boxes in use
    vec4 uBoxMin[8];   // nearby players' boxes (camera-relative, grown a little): only pixels inside one are marched,
    vec4 uBoxMax[8];   // so terrain (shaded by the maps already) isn't darkened twice
};

layout(location = 0) in vec2 vNdc;
layout(location = 0) out vec4 fragColor;

vec3 worldAt(ivec2 px)
{
    vec2 ndc = (vec2(px) + 0.5) / uScreen.xy * 2.0 - 1.0;
    float d = texelFetch(MainDepth, px, 0).r;
    vec4 p = uInvViewProj * vec4(ndc, d, 1.0);
    return p.xyz / p.w;
}

void main()
{
    ivec2 size = ivec2(uScreen.xy);
    ivec2 px = clamp(ivec2(gl_FragCoord.xy), ivec2(0), size - 1);
    float d = texelFetch(MainDepth, px, 0).r;
    if (d <= 0.0) discard; // sky
    vec3 p = worldAt(px);
    float dist = length(p);
    if (dist > uScreen.z) discard;
    bool inBox = false;
    int boxes = int(uCount.x + 0.5);
    for (int b = 0; b < 8; b++) {
        if (b >= boxes) break;
        if (all(greaterThanEqual(p, uBoxMin[b].xyz)) && all(lessThanEqual(p, uBoxMax[b].xyz))) { inBox = true; break; }
    }
    if (!inBox) discard;

    // surface direction from the neighbours, the closer one on each axis (edges between objects don't mix)
    vec3 pr = worldAt(min(px + ivec2(1, 0), size - 1));
    vec3 pl = worldAt(max(px - ivec2(1, 0), ivec2(0)));
    vec3 pu = worldAt(min(px + ivec2(0, 1), size - 1));
    vec3 pd = worldAt(max(px - ivec2(0, 1), ivec2(0)));
    vec3 dx = dot(pr - p, pr - p) < dot(p - pl, p - pl) ? pr - p : p - pl;
    vec3 dy = dot(pu - p, pu - p) < dot(p - pd, p - pd) ? pu - p : p - pd;
    vec3 nrm = cross(dx, dy);
    if (dot(nrm, nrm) < 1e-20) discard;
    nrm = normalize(nrm);
    if (dot(nrm, p) > 0.0) nrm = -nrm;
    if (dot(nrm, uSun.xyz) < 0.05) discard; // turned away: shaded already

    // per-pixel jitter (interleaved gradient noise) so the steps don't band
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    const int STEPS = 12;
    float stepLen = uScreen.w / float(STEPS);
    // thicker objects block more; thin ones (a few pixels of depth) only up to this much behind their surface
    float thickness = 0.25;
    vec3 start = p + nrm * 0.015; // just off the surface
    float occl = 0.0;
    for (int i = 0; i < STEPS; i++) {
        vec3 q = start + uSun.xyz * (stepLen * (float(i) + jitter));
        vec4 c = uViewProj * vec4(q, 1.0);
        if (c.w <= 0.0) break;
        vec2 ndc = c.xy / c.w;
        if (any(greaterThan(abs(ndc), vec2(1.0)))) break;
        ivec2 sp = clamp(ivec2((ndc * 0.5 + 0.5) * uScreen.xy), ivec2(0), size - 1);
        float sd = texelFetch(MainDepth, sp, 0).r;
        if (sd <= 0.0) continue;
        vec3 s = worldAt(sp);
        float behind = length(q) - length(s); // > 0: the picture has a surface in front of the ray point
        if (behind > 0.01 && behind < thickness) {
            // fade with distance along the ray, so contact shade is darkest right at the contact
            // a bit lighter than full shade: where the character maps already caught it, the two stack
            occl = 0.75 * (1.0 - float(i) / float(STEPS) * 0.5);
            break;
        }
    }
    // fade out towards the far limit
    occl *= 1.0 - smoothstep(uScreen.z * 0.7, uScreen.z, dist);
    if (occl <= 0.0) discard;
    fragColor = vec4(1.0 - uSun.w * occl * (1.0 - uTint.rgb), 1.0);
}
