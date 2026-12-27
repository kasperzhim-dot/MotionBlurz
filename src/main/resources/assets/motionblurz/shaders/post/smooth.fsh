#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform BlurConfig {
    mat4 ToLast;      // this frame's clip space -> last frame's
    mat4 ToLastTurn;  // same, ignoring camera movement
    mat4 ToWorld;     // clip space -> camera-relative world
    vec4 BodyMin;     // w = 1 when your own body or mount is visible
    vec4 BodyMax;
    vec4 Motion;      // x turn, y movement, z speed rush, w max length
    vec4 Look;        // x samples, y softness, z sharp centre, w deadzone px (+1000: no dithering)
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

vec4 clipPos(vec2 uv) {
    float depth = textureLod(DepthSampler, uv, 0.0).r;
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
#endif
    return vec4(uv * 2.0 - 1.0, depth, 1.0);
}

bool isBody(vec4 clip) {
    if (BodyMin.w < 0.5) return false;
    vec4 world = ToWorld * clip;
    vec3 pos = world.xyz / world.w;
    return all(greaterThan(pos, BodyMin.xyz)) && all(lessThan(pos, BodyMax.xyz));
}

vec2 offsetFrom(mat4 toPrevious, vec4 here) {
    vec4 p = toPrevious * here;
    return p.w > 0.0 ? texCoord - (p.xy / p.w * 0.5 + 0.5) : vec2(0.0);
}

void main() {
    vec4 color = textureLod(InSampler, texCoord, 0.0);
    vec4 here = clipPos(texCoord);
    if (isBody(here)) {
        fragColor = color;
        return;
    }

    vec2 size = vec2(textureSize(InSampler, 0));
    vec2 full = offsetFrom(ToLast, here);
    vec2 turn = offsetFrom(ToLastTurn, here);
    vec2 smear = turn * Motion.x + (full - turn) * Motion.y;

    vec2 fromCenter = texCoord - 0.5;
    smear += fromCenter * dot(fromCenter, fromCenter) * Motion.z;
    smear *= min(1.0, Motion.w / max(length(smear), 1e-6));

    if (Look.z > 0.0) {
        float distance = length(fromCenter * vec2(size.x / size.y, 1.0));
        smear *= smoothstep(Look.z * 0.3, Look.z * 2.5, distance);
    }

    bool dither = Look.w < 1000.0;
    float deadzone = mod(Look.w, 1000.0);
    float pixels = length(smear * size);
    smear *= smoothstep(deadzone, deadzone + 3.0, pixels);
    pixels = length(smear * size);
    if (pixels < 0.5) {
        fragColor = color;
        return;
    }

    float samples = clamp(ceil(pixels / 2.0), 4.0, max(Look.x, 4.0));
    float jitter = dither ? fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) : 0.5;
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (float i = 0.0; i < samples; i += 1.0) {
        float t = (i + jitter) / samples - 0.5;
        vec2 uv = texCoord + smear * t;
        if (uv != clamp(uv, 0.0, 1.0) || (BodyMin.w > 0.5 && isBody(clipPos(uv)))) continue;
        float weight = 1.0 - Look.y * abs(t) * 1.8;
        sum += textureLod(InSampler, uv, 0.0).rgb * weight;
        total += weight;
    }
    fragColor = total > 0.0 ? vec4(sum / total, color.a) : color;
}
