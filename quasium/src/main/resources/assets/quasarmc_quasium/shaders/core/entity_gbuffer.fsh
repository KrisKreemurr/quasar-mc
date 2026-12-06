#version 330
#extension GL_ARB_separate_shader_objects : require
// Quasium: vanilla 26.3 entity.fsh, writing player shadow data instead of a colour (see PlayerShadows.java):
//   xyz = camera-relative world position of the CENTRE of the skin pixel this fragment lies on
//   w   = the model's true surface normal, packed (two 8-bit components + sign of z)
// Everything vanilla computes is kept (and kept alive) so this variant binds exactly the uniforms the original does.

#ifdef GLINT
#include <minecraft:globals.glsl>
#endif
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:oit.glsl>

uniform sampler2D Sampler0;

#ifdef DISSOLVE
uniform sampler2D DissolveMaskSampler;
#endif

#ifdef GLINT
uniform sampler2D GlintSampler;
#endif

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
#ifdef PER_FACE_LIGHTING
layout(location = 2) in vec4 vertexPerFaceColorBack;
layout(location = 3) in vec4 vertexPerFaceColorFront;
#else
layout(location = 2) in vec4 vertexColor;
#endif

#ifndef EMISSIVE
layout(location = 4) in vec4 lightMapColor;
#endif

#ifndef NO_OVERLAY
layout(location = 5) in vec4 overlayColor;
#endif

layout(location = 6) in vec2 texCoord0;
layout(location = 8) in vec3 quasiumPos;
layout(location = 9) in vec3 quasiumNormal;
#ifdef GLINT
layout(location = 7) in vec2 texCoordGlint;
#endif

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

vec4 calculateFinalColor(vec4 color) {
    #ifndef NO_OVERLAY
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    #endif

    #ifndef EMISSIVE
    color *= lightMapColor;
    #endif

    #ifdef GLINT
    vec4 glintColor = GlintAlpha * texture(GlintSampler, texCoordGlint);
    // Matches BlendFuntion.GLINT
    color.rgb += glintColor.rgb * glintColor.rgb;
    #endif

    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    vec4 fogColor = vec4(FogColor.rgb * color.a, FogColor.a);
    #else
    vec4 fogColor = FogColor;
    #endif

    return apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, fogColor);
}

float quasiumPackNormal(vec3 n) {
    n = normalize(n);
    float x = floor(clamp(n.x * 0.5 + 0.5, 0.0, 1.0) * 255.0 + 0.5);
    float y = floor(clamp(n.y * 0.5 + 0.5, 0.0, 1.0) * 255.0 + 0.5);
    return x + y * 256.0 + (n.z < 0.0 ? 65536.0 : 0.0) + 1.0; // +1: 0 means "no data"
}

void main() {
    // derivatives first, while every fragment of the 2x2 quad is still running (they are undefined after a discard)
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 uvPx = texCoord0 * size;
    mat2 j = mat2(dFdx(uvPx), dFdy(uvPx));
    vec3 dpx = dFdx(quasiumPos);
    vec3 dpy = dFdy(quasiumPos);

    vec4 color = texture(Sampler0, texCoord0);

    #ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
    #endif

    #ifdef PER_FACE_LIGHTING
    vec4 faceVertexColor = gl_FrontFacing ? vertexPerFaceColorFront : vertexPerFaceColorBack;
    #else
    vec4 faceVertexColor = vertexColor;
    #endif

    #ifdef DISSOLVE
    if (faceVertexColor.a < texture(DissolveMaskSampler, texCoord0).a) {
        discard;
    }
    faceVertexColor.a = 1.0;
    #endif

    color *= faceVertexColor * ColorModulator;
    vec4 shaded = calculateFinalColor(color);
    // never true; keeps every vanilla uniform in use so this variant's bindings match the original pipeline
    if (shaded.a < -1.0) discard;

    // snap to the centre of the skin pixel: solve how the surface position moves per texture pixel (screen-space
    // derivatives), then step from this fragment to the pixel centre
    vec2 toCentre = floor(uvPx) + 0.5 - uvPx;
    vec3 pos = quasiumPos;
    float det = determinant(j);
    if (abs(det) > 1e-8) {
        vec2 ab = clamp(inverse(j) * toCentre, vec2(-3.0), vec2(3.0));
        pos += dpx * ab.x + dpy * ab.y;
    }
    vec3 n = quasiumNormal;
    if (dot(n, n) < 1e-8) n = normalize(cross(dpx, dpy));
    #ifndef OIT_ALPHA_ONLY
    fragColor = vec4(pos, quasiumPackNormal(n));
    #endif
}
