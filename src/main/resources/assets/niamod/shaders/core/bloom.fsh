#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec4 ray;
layout(location = 1) flat in vec4 depthAxis;
layout(location = 2) flat in vec4 lower;
layout(location = 3) flat in vec4 upper;
layout(location = 4) flat in vec4 light;
layout(location = 0) out vec4 fragColor;

void main() {
    float depth = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).r;
    if (depth <= 0.0) discard; // sky
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
    #endif

    vec4 point = ray * gl_FragCoord.w + depthAxis * depth;
    vec3 surface = point.xyz / point.w;
    float height = (surface.y - lower.y) / (upper.y - lower.y);
    if (height < 0.0 || height > 1.0) discard;

    vec2 offset = max(lower.xz - surface.xz, surface.xz - upper.xz);
    float d = length(max(offset, 0.0)) - min(max(offset.x, offset.y), 0.0);
    float radius = light.w;
    if (d >= radius) discard;

    float opacity = mix(lower.w, upper.w, height);
    float normalizedDistance = d / radius;
    float spill = 1.0 - normalizedDistance;
    float falloff = 0.65 * spill * spill + 0.35 * exp2(-100.0 * normalizedDistance * normalizedDistance);
    fragColor = vec4(light.rgb * (2.4 * opacity * falloff), 0.0);
}
