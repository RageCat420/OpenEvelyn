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

// Entity style "Fluid" (pattern from OpenLalahack / EarthHack), on the Shader module's own mask and outline settings.
uniform sampler2D DiffuseSampler;












in vec2 v_TexCoord;
in vec2 v_OneTexel;
out vec4 color;

#define time u_StyleTime
#define resolution u_Resolution

vec3 hash33(vec3 p) {
    float n = sin(dot(p, vec3(7, 157, 113)));
    return fract(vec3(2097152, 262144, 32768)*n)*2. - 1.;
}

float tetraNoise(in vec3 p) {
    vec3 i = floor(p + dot(p, vec3(0.333333)));
    p -= i - dot(i, vec3(0.166666));
    vec3 st = step(p.yzx, p);
    vec3 i1 = st, i2 = max(st, 1.0-st.zxy);
    i1 = min(i1, 1.0-i1.zxy);
    vec3 p1 = p - i1 + 0.166666, p2 = p - i2 + 0.333333, p3 = p - 0.5;
    vec4 v = max(0.5 - vec4(dot(p,p), dot(p1,p1), dot(p2,p2), dot(p3,p3)), 0.0);
    vec4 d = vec4(dot(p, hash33(i)), dot(p1, hash33(i + i1)), dot(p2, hash33(i + i2)), dot(p3, hash33(i + 1.)));
    return clamp(dot(d, v*v*v*8.)*1.732 + .5, 0., 1.); // Not sure if clamping is necessary. Might be overkill.
}

vec3 style(bool outline) {
    vec2 uv = gl_FragCoord.xy / resolution.y * 5.0 * u_StyleScale;
    float n = tetraNoise(vec3(uv * 0.5, time * 0.12)) * 1.2;
    n += tetraNoise(vec3(uv * 1.1 + 9.0, time * 0.17)) * 0.35;
    n = mix(n, dot(uv, vec2(-0.16, 0.24)), 0.35);
    float bands = n * 16.0;
    float line = abs(fract(bands) - 0.5) / max(fwidth(bands), 0.0001);
    float ink = 1.0 - clamp(line - 0.6, 0.0, 1.0);
    vec3 base = outline ? u_OutlineColor.rgb : u_FillColor.rgb;
    return mix(base * 0.30, mix(base, vec3(1.0), 0.35), ink);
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
