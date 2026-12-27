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

// Entity style "Flowers" (pattern from OpenLalahack / EarthHack), on the Shader module's own mask and outline settings.
uniform sampler2D DiffuseSampler;












in vec2 v_TexCoord;
in vec2 v_OneTexel;
out vec4 color;

#define time u_StyleTime
#define resolution u_Resolution

#define NUM_LAYERS 4.0

float random2d(vec2 coord) {
    return fract(sin(dot(coord.xy, vec2(12.9898, 78.233))) * 43758.5453);
}

float flower(vec2 uv, float size, float a) {
    float c = 0.0;
    vec2 polar = vec2(atan(uv.x, uv.y), length(uv) - size);
    uv = vec2(polar.x / 6.2831 + time * 0.2, polar.y);
    float x = uv.x * a;
    float m = min(fract(x), 1.0 - fract(x));
    c += smoothstep(0.0, 0.1, m * 0.5 + 0.2 - uv.y);
    return c;
}

vec3 Flowerlayout(vec2 uv) {
    vec3 col = vec3(0.0);
    vec2 gv = fract(uv) - 0.5;
    vec2 id = floor(uv);

    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 offs = vec2(x, y);
            float n = random2d(id + offs);
            float size = fract(n * 325.2984);
            float a = 5.0 + floor(n * 4.0);
            float star = flower(gv - offs - (vec2(n, fract(n * 10.0)) - 0.5), smoothstep(0.2, 0.1, size) * 0.8, a);
            vec3 color = sin(vec3(0.6, 0.8, 0.2) * fract(n * 6132.6) * 16.2831) * 0.5 + 0.5;
            star *= sin(time * 3.0 + n * 6.2831) + 1.0;
            col += star * size * color;
        }
    }

    return col;
}

vec3 getColor() {
    vec2 uv = (gl_FragCoord.xy * 2.0 - resolution.xy) / resolution.y * u_StyleScale;
    vec3 col = vec3(0.0);

    for (float i = 0.0; i < 1.0; i += 1.0 / NUM_LAYERS) {
        float t = time * 0.02;
        float depth = fract(i + t);
        float fade = depth * smoothstep(1.0, 0.9, depth);
        float scale = mix(20.0, 0.5, depth);
        col += Flowerlayout(uv * scale + i * 664.4) * fade;
    }

    return col;
}

vec3 style(bool outline) { vec3 tint = outline ? u_OutlineColor.rgb : u_FillColor.rgb; return clamp(getColor() + tint * 0.28, 0.0, 1.0); }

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
