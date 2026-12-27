#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    bool u_Image;
    float u_OverlayAlpha;
    int u_Width;
    bool u_FastLines;
    int u_ShapeMode;
    float u_GlowMultiplier;
    float u_Time;
    vec4 u_FillColor;
    vec4 u_FillColor2;
    vec4 u_OutlineColor;
    vec4 u_OutlineColor2;
    int u_Dots;
    int u_DotsRadius;
    float u_DotsAlpha;
    float u_Step;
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
