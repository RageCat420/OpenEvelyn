#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    vec2 InSize;
    float BlendFactor;
};


uniform sampler2D DiffuseSampler;
uniform sampler2D PrevSampler;

in vec2 texCoord;
in vec2 oneTexel;



out vec4 fragColor;

void main() {
    vec4 CurrTexel = texture(DiffuseSampler, texCoord);
    vec4 PrevTexel = texture(PrevSampler, texCoord);

    fragColor = mix(CurrTexel, PrevTexel, BlendFactor);
    fragColor.w = 1.0;
}
