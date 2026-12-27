#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    vec4 u_Color;
    vec4 u_BackgroundColor;
    vec2 u_Resolution;
    vec2 u_Mouse;
    float u_Scale;
    float u_Time;
    float mixFactor;
    float u_Fixed;
    vec3 u_Forward;
    vec3 u_Up;
    vec3 u_Left;
    float u_Focal;
    float u_SkyMode;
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
