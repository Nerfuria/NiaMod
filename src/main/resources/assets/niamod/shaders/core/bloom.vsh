#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec4 MinCorner;
layout(location = 1) in vec4 MaxCorner;
layout(location = 2) in vec4 LightColorRadius;

layout(location = 0) out vec4 ray;
layout(location = 1) flat out vec4 depthAxis;
layout(location = 2) flat out vec4 lower;
layout(location = 3) flat out vec4 upper;
layout(location = 4) flat out vec4 light;

const int CORNERS[36] = int[36](
    0, 1, 3, 0, 3, 2,  4, 6, 7, 4, 7, 5,
    0, 2, 6, 0, 6, 4,  1, 5, 7, 1, 7, 3,
    0, 4, 5, 0, 5, 1,  2, 3, 7, 2, 7, 6
);

void main() {
    int corner = CORNERS[gl_VertexIndex];
    vec3 side = vec3(corner & 1, (corner >> 1) & 1, (corner >> 2) & 1);
    vec3 padding = vec3(LightColorRadius.w, 0.0, LightColorRadius.w);
    vec3 position = mix(MinCorner.xyz - padding, MaxCorner.xyz + padding, side);

    mat4 viewProjection = ProjMat * ModelViewMat;
    vec4 clip = viewProjection * vec4(position, 1.0);
    gl_Position = vec4(clip.xy, 0.5 * clip.w, clip.w);
    mat4 unproject = inverse(viewProjection);
    ray = unproject * vec4(clip.xy, 0.0, clip.w);
    depthAxis = unproject[2];
    lower = MinCorner;
    upper = MaxCorner;
    light = LightColorRadius;
}
