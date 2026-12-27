#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D HistorySampler;

layout(std140) uniform TrailConfig {
    vec4 Keep; // x: share of the previous output to keep
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 color = textureLod(InSampler, texCoord, 0.0);
    vec3 old = textureLod(HistorySampler, texCoord, 0.0).rgb - color.rgb;
    // always fade by at least one colour step, so 8-bit rounding can't leave ghosts behind
    vec3 faded = sign(old) * min(abs(old) * Keep.x, max(abs(old) - 1.0 / 255.0, 0.0));
    fragColor = vec4(color.rgb + faded, color.a);
}
