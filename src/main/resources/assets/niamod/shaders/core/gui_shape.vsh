#version 330

#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec2 localPos;
layout(location = 2) flat out vec2 rectSize;
layout(location = 3) flat out ivec2 packedData;

void main() {
    gl_Position = vec4(Position, 1.0);
    vertexColor = Color;
    localPos = UV0;
    rectSize = vec2(UV1);
    packedData = UV2;
}
