#version 330
#extension GL_ARB_separate_shader_objects : require
// Quasium ambient occlusion, pass 2: a depth-aware 4x4 blur of the half-resolution result, multiplied into the picture.

uniform sampler2D MainDepth;
uniform sampler2D AoHalf;

layout(std140) uniform AoUniforms {
    mat4 uInvViewProj;
    vec4 uScreen;
    vec4 uParams;
};

layout(location = 0) in vec2 vNdc;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 sx = dFdx(vNdc), sy = dFdy(vNdc);
    vec2 flip = vec2(sx.x < 0.0 ? -1.0 : 1.0, sy.y < 0.0 ? -1.0 : 1.0);
    ivec2 full = ivec2(uScreen.xy), half_ = ivec2(uScreen.zw);
    ivec2 px = ivec2(gl_FragCoord.xy);
    float d = texelFetch(MainDepth, clamp(px, ivec2(0), full - 1), 0).r;
    if (d <= 0.0) discard;
    vec2 ndc = ((vec2(px) + 0.5) / vec2(full) * 2.0 - 1.0) * flip;
    vec4 w = uInvViewProj * vec4(ndc, d, 1.0);
    float dist = length(w.xyz / w.w);
    if (dist > uParams.z) discard;
    ivec2 hp = px / 2;
    float sum = 0.0, wsum = 0.0;
    float tol = 0.04 * dist + 0.05;
    for (int y = -1; y <= 2; y++)
        for (int x = -1; x <= 2; x++) {
            vec2 s = texelFetch(AoHalf, clamp(hp + ivec2(x, y), ivec2(0), half_ - 1), 0).rg;
            float wt = exp(-abs(s.y - dist) / tol);
            sum += s.x * wt;
            wsum += wt;
        }
    float open = wsum > 1e-4 ? sum / wsum : 1.0;
    fragColor = vec4(vec3(mix(1.0, open, uParams.w)), 1.0);
}
