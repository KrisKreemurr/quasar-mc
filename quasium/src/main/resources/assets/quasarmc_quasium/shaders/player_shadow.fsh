#version 330
// needed for "layout(location = 0)" as of MC 26.3
#extension GL_ARB_separate_shader_objects : require
// Quasium player shadows (see PlayerShadows.java). For each screen pixel: rebuild its world position from the main
// depth image, snap it to the centre of the texture pixel it lies on (crisp, pixel-stepped shadow edges that line up
// with block textures), then look it up in the players' shadow map seen from the sun.

uniform sampler2D MainDepth;
uniform sampler2D ShadowDepth;

layout(std140) uniform ShadowUniforms
{
    mat4 uInvViewProj;    // inverse(main projection * view rotation): clip space -> camera-relative world
    mat4 uShadowViewProj; // camera-relative world -> shadow-map clip space (orthographic, reverse-Z)
    vec4 uCamFrac;        // xyz = camera position minus its block corner, w = texture pixels per block (16 / 32)
    vec4 uParams;         // x = strength, y = depth bias, z = normal offset (blocks)
    vec4 uScreen;         // xy = screen size in pixels
};

layout(location = 0) in vec2 vNdc;

layout(location = 0) out vec4 fragColor;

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

void main()
{
    // derivatives first (before any discard): one pixel step in clip space, and which way clip-space y runs on screen
    vec2 sx = dFdx(vNdc);
    vec2 sy = dFdy(vNdc);
    vec2 flip = vec2(sx.x < 0.0 ? -1.0 : 1.0, sy.y < 0.0 ? -1.0 : 1.0);

    ivec2 size = ivec2(uScreen.xy);
    ivec2 px = clamp(ivec2(gl_FragCoord.xy), ivec2(0), size - 1);
    float d = texelFetch(MainDepth, px, 0).r;
    if (d <= 0.0) discard; // sky (reverse-Z: cleared to 0)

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

    // snap to the texture-pixel grid of the face. Block faces are axis-aligned, but a normal rebuilt from depth is
    // noisy at grazing angles, so take the nearest axis whenever it clearly leads (a strict test left unsnapped pixels
    // that showed as fine streaks along shadow edges), and use that clean axis for the offset too.
    vec3 an = abs(nrm);
    vec3 q = p + uCamFrac.xyz;
    float lead = max(an.x, max(an.y, an.z));
    if (lead > 0.75) {
        vec3 axis = an.x >= an.y && an.x >= an.z ? vec3(1.0, 0.0, 0.0)
                  : (an.y >= an.z ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0));
        q = snapAxes(q, not(bvec3(axis)), uCamFrac.w);
        nrm = axis * sign(dot(nrm, axis));
    }
    vec3 ps = q - uCamFrac.xyz + nrm * uParams.z;

    vec4 sc = uShadowViewProj * vec4(ps, 1.0);
    vec3 sn = sc.xyz / sc.w;
    if (abs(sn.x) >= 1.0 || abs(sn.y) >= 1.0) discard;
    vec2 uv = 0.5 + 0.5 * sn.xy * flip;
    float occluder = textureLod(ShadowDepth, uv, 0.0).r;
    // reverse-Z: larger = nearer the sun. 0 = nothing drawn there.
    if (occluder <= sn.z + uParams.y) discard;

    fragColor = vec4(0.0, 0.0, 0.0, uParams.x);
}
