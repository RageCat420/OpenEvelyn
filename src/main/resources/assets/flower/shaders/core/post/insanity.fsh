#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    vec2 u_Resolution;
    vec3 u_Tint;
    vec3 u_Horizon;
    vec3 u_Cloud;
    float u_Intensity;
    float u_Desaturation;
    float u_Contrast;
    float u_Noise;
    float u_Vignette;
    float u_Distortion;
    float u_Pulse;
    float u_Time;
};


uniform sampler2D DiffuseSampler;













in vec2 texCoord;
out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

void main() {
    vec2 resolution = max(u_Resolution, vec2(1.0));
    vec2 centered = texCoord - 0.5;
    centered.x *= resolution.x / resolution.y;

    float time = u_Time * 0.18;
    float warpX = sin(texCoord.y * 23.0 + time) * u_Distortion * 0.0015;
    vec2 warp = vec2(warpX, 0.0);

    vec2 sampleUv = clamp(texCoord + warp, vec2(0.001), vec2(0.999));
    float split = u_Distortion * 0.0025;
    vec3 source;
    source.r = texture(DiffuseSampler, clamp(sampleUv + vec2(split, 0.0), 0.001, 0.999)).r;
    source.g = texture(DiffuseSampler, sampleUv).g;
    source.b = texture(DiffuseSampler, clamp(sampleUv - vec2(split, 0.0), 0.001, 0.999)).b;

    float luminance = dot(source, vec3(0.299, 0.587, 0.114));
    vec3 desaturated = mix(source, vec3(luminance), clamp(u_Desaturation, 0.0, 1.0));
    desaturated = (desaturated - 0.5) * max(u_Contrast, 0.01) + 0.5;

    float mids = smoothstep(0.08, 0.66, luminance);
    float highlights = smoothstep(0.58, 1.0, luminance);
    vec3 tone = mix(u_Cloud, u_Tint, mids);
    tone = mix(tone, u_Horizon, highlights);
    vec3 graded = desaturated * mix(vec3(0.62), tone * 1.55, 0.48);
    graded += tone * (0.025 + highlights * 0.08);
    graded *= 1.0 + sin(time * 1.7) * u_Pulse * 0.08;

    float edge = length(centered * vec2(0.86, 1.0));
    float vignette = 1.0 - smoothstep(0.28, 0.78, edge) * u_Vignette * 0.72;
    float grain = (hash21(gl_FragCoord.xy + floor(time * 60.0)) - 0.5) * u_Noise * 0.035;
    graded = max(graded * vignette + grain, vec3(0.0));

    vec3 finalColor = mix(source, graded, clamp(u_Intensity, 0.0, 1.0));
    fragColor = vec4(clamp(finalColor, 0.0, 1.0), 1.0);
}
