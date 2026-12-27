#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    float quality;
    float radius;
    float divider;
    float maxSample;
    float alpha2;
    vec3 rgb;
    vec3 rgb1;
    vec3 rgb2;
    vec3 rgb3;
    float step;
    vec2 resolution;
    float time;
};
out vec2 texCoord;
out vec2 oneTexel;
out vec2 v_TexCoord;
out vec2 v_OneTexel;
out vec2 vUv;
void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv; v_TexCoord = uv;
    vUv = uv;
    oneTexel = 1.0 / OutSize; v_OneTexel = oneTexel;
}
