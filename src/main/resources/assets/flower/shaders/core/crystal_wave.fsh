#version 330

layout(std140) uniform CrystalWave {
    vec4 Wave;
};
#define Time Wave.x
#define WaveScale Wave.y
#define WaveStrength Wave.z
#define Layer Wave.w

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec2 uv = texCoord * 2.0 - 1.0;
    float scale = max(WaveScale, 0.001);

    float diagonalA = sin((uv.x + uv.y) * scale * 2.4 + Time * 2.1 + Layer * 0.83);
    float diagonalB = sin((uv.x - uv.y) * scale * 1.9 - Time * 1.55 - Layer * 0.57);
    float ripple = sin(length(uv) * scale * 3.1 - Time * 2.8 + Layer * 0.71);
    float caustic = clamp(0.5 + 0.22 * diagonalA + 0.18 * diagonalB + 0.10 * ripple, 0.0, 1.0);
    caustic = caustic * caustic;

    float faceEdge = smoothstep(0.62, 1.0, max(abs(uv.x), abs(uv.y)));
    float energy = clamp(caustic * WaveStrength + faceEdge * 0.18, 0.0, 1.0);
    vec3 glassColor = mix(vertexColor.rgb, vec3(1.0), energy * 0.36);
    float glassAlpha = vertexColor.a * (0.62 + caustic * WaveStrength * 0.72 + faceEdge * 0.22);

    fragColor = vec4(glassColor, clamp(glassAlpha, 0.0, 1.0));
}
