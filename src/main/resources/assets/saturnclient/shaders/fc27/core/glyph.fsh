#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

float linearDistance(vec2 uv) {
    ivec2 dimensions = textureSize(Sampler0, 0);
    vec2 position = uv * vec2(dimensions) - 0.5;
    ivec2 base = ivec2(floor(position));
    vec2 weight = fract(position);
    ivec2 end = dimensions - 1;
    float a = texelFetch(Sampler0, clamp(base, ivec2(0), end), 0).r;
    float b = texelFetch(Sampler0, clamp(base + ivec2(1, 0), ivec2(0), end), 0).r;
    float c = texelFetch(Sampler0, clamp(base + ivec2(0, 1), ivec2(0), end), 0).r;
    float d = texelFetch(Sampler0, clamp(base + ivec2(1, 1), ivec2(0), end), 0).r;
    return mix(mix(a, b, weight.x), mix(c, d, weight.x), weight.y);
}

void main() {
    float distance = linearDistance(texCoord0);
    vec2 texelsPerPixel = max(fwidth(texCoord0) * vec2(textureSize(Sampler0, 0)), vec2(0.0001));
    float screenRange = 8.0 * (1.0 / texelsPerPixel.x + 1.0 / texelsPerPixel.y);
    float bias = 0.5;
#ifdef HAIRLINE
    bias += 0.12 * clamp(6.0 - screenRange, 0.0, 1.0);
#endif
    float coverage = clamp((distance - 0.5) * screenRange + bias, 0.0, 1.0);
    vec4 tint = vertexColor * ColorModulator;
    fragColor = vec4(tint.rgb, tint.a * coverage);
}
