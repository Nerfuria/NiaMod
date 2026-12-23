#version 330

#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 localPos;
layout(location = 2) flat in vec2 rectSize;
layout(location = 3) flat in ivec2 packedData;

layout(location = 0) out vec4 fragColor;

float roundedBoxSdf(vec2 point, vec2 halfSize, float radius) {
    vec2 delta = abs(point) - halfSize + radius;
    return length(max(delta, 0.0)) + min(max(delta.x, delta.y), 0.0) - radius;
}

void main() {
    float radius = min(float(packedData.x), min(rectSize.x, rectSize.y) * 0.5);
    vec2 point = localPos - rectSize * 0.5;
    float distanceToEdge = roundedBoxSdf(point, rectSize * 0.5, radius);
    float aa = max(fwidth(distanceToEdge) * 1.5, 0.75);
    float alpha = 1.0 - smoothstep(0.0, aa, distanceToEdge);
    if (alpha <= 0.001) {
        discard;
    }

    fragColor = vec4(vertexColor.rgb, vertexColor.a * alpha);
}
