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
