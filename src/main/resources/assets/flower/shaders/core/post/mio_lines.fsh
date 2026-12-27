#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    int u_Width;
    int u_ShapeMode;
    float u_GlowMultiplier;
    vec4 u_FillColor;
    vec4 u_OutlineColor;
    vec2 u_Resolution;
    float u_StyleTime;
    float u_StyleScale;
    vec3 u_Color2;
    vec3 u_Color3;
    int u_OutlineStyle;
};

// Entity style "Lines" (pattern from OpenLalahack / EarthHack), on the Shader module's own mask and outline settings.
uniform sampler2D DiffuseSampler;












in vec2 v_TexCoord;
in vec2 v_OneTexel;
out vec4 color;

#define time u_StyleTime
#define resolution u_Resolution

float random (in vec2 _st) {
    return fract(sin(dot(_st.xy, vec2(12.9898,78.233)))*43758.5453123);
}

float noise (in vec2 _st) {
    vec2 i = floor(_st);
    vec2 f = fract(_st);
    float a = random(i);
    float b = random(i + vec2(1.0, 0.0));
    float c = random(i + vec2(0.0, 1.0));
    float d = random(i + vec2(1.0, 1.0));
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(a, b, u.x) + (c - a)* u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float fbm( in vec2 _st) {
    float v = 0.0;
    float a = 0.5;
    vec2 shift = vec2(100.0);
    mat2 rot = mat2(cos(0.5), sin(0.5),
    -sin(0.5), cos(0.50));
    for (int i = 0; i < 5; ++i) {
        v += a * noise(_st);
        _st = rot * _st * 2.0 + shift;
        a *= 0.5;
    }
    return v;
}



vec3 style(bool outline) {
    vec2 st = gl_FragCoord.xy / resolution.y * 3.0 * u_StyleScale;
    vec2 q = vec2(fbm(st), fbm(st + vec2(1.0)));
    vec2 r = vec2(fbm(st + q + vec2(1.7, 9.2) + 0.15 * time), fbm(st + q + vec2(8.3, 2.8) + 0.126 * time));
    float f = fbm(st + r);
    vec3 c = mix(outline ? u_OutlineColor.rgb : u_FillColor.rgb, u_Color2, clamp(length(q), 0.0, 1.0));
    c = mix(c, u_Color3, clamp(r.x, 0.0, 1.0));
    return clamp((f * f * f + 0.6 * f * f + 0.5 * f) * c * 1.15, 0.0, 1.0);
}

// Distance (pixels) to the nearest texel that is / is not part of the mask, or -1.
float edgeDistance(bool inside) {
    float best = float(u_Width * u_Width) + 1.0;
    bool found = false;
    for (int x = -u_Width; x <= u_Width; x++) {
        for (int y = -u_Width; y <= u_Width; y++) {
            float d = float(x * x + y * y);
            if (d >= best) continue;
            bool hit = texture(DiffuseSampler, v_TexCoord + v_OneTexel * vec2(x, y)).a != 0.0;
            if (hit != inside) { best = d; found = true; }
        }
    }
    return found ? sqrt(best) : -1.0;
}

// 0 solid, 1 glow, 2 glow with a hard inner line, 3 like 2 but on both sides of the edge, over the fill
float edgeAlpha(float d) {
    if (u_OutlineStyle == 0) return u_OutlineColor.a;
    float glow = exp(-3.0 * d / float(max(u_Width, 1))) * 0.9 * u_OutlineColor.a * max(u_GlowMultiplier, 0.0);
    if (u_OutlineStyle >= 2 && d <= 1.5) return u_OutlineColor.a;
    return min(glow, 1.0);
}

void main() {
    bool inside = texture(DiffuseSampler, v_TexCoord).a != 0.0;
    color = vec4(0.0);
    if (inside) {
        if (u_OutlineStyle == 3 && u_ShapeMode != 1 && u_Width > 0) {
            float d = edgeDistance(true);
            if (d >= 0.0) {
                float e = edgeAlpha(d);
                float body = u_ShapeMode == 0 ? 0.0 : u_FillColor.a;
                float alpha = e + body * (1.0 - e);
                color = alpha <= 0.0 ? vec4(0.0) : vec4((style(true) * e + style(false) * body * (1.0 - e)) / alpha, alpha);
                return;
            }
        }
        if (u_ShapeMode == 0 || u_FillColor.a <= 0.0) discard;
        color = vec4(style(false), u_FillColor.a);
        return;
    }
    if (u_ShapeMode == 1 || u_Width <= 0) discard;
    float d = edgeDistance(false);
    if (d < 0.0) discard;
    color = vec4(style(true), edgeAlpha(d));
}
