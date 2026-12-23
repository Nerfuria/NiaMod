#version 330

#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec2 localUv;
layout(location = 2) flat out vec2 windowSize;
layout(location = 3) flat out vec2 sourceOrigin;
layout(location = 4) flat out vec3 packedPortal;

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    vertexColor = Color;
    localUv = UV0;
    windowSize = vec2(UV1);
    sourceOrigin = vec2(UV2);
    packedPortal = Normal;
}
