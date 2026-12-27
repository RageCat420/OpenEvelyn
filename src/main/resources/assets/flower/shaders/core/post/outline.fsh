#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    vec2 resolution;
    vec3 color;
    float mixFactor;
    float minAlpha;
    float quality;
    float radius;
    float divider;
    float maxSample;
};


#ifdef GL_ES
precision mediump float;
#endif
#define NUM_OCTAVES 16

uniform sampler2D DiffuseSampler;
in vec2 texCoord;


out vec4 fragColor;








float glowShader() {
    vec2 texelSize = vec2(1.0 / resolution.x * (radius * quality), 1.0 / resolution.y * (radius * quality));
    float alpha = 0;

    for (float x = -radius; x < radius; x++) {
        for (float y = -radius; y < radius; y++) {
            vec4 currentColor = texture(DiffuseSampler, texCoord + vec2(texelSize.x * x, texelSize.y * y));

            if (currentColor.a != 0)
            alpha += divider > 0 ? max(0.0, (maxSample - distance(vec2(x, y), vec2(0))) / divider) : 1;
            alpha *= minAlpha;
        }
    }

    return alpha;
}

void main() {
    vec4 centerCol = texture(DiffuseSampler, texCoord);
    float alpha = 0;

    if (centerCol.a != 0) {
        fragColor = vec4(color, mixFactor);
    } else {
        alpha = glowShader();
        fragColor = vec4(color, alpha);
    }
}
