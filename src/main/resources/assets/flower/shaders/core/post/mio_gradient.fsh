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
// Adapted from OpenMio c711c61f69151fe7d8efc0fc1349075347885a61 (GPL-3.0).


in vec2 v_TexCoord;
in vec2 v_OneTexel;

uniform sampler2D DiffuseSampler;

uniform sampler2D u_Overlay;















out vec4 color;

bool decorator(vec4 color) {
    if (u_Dots == 0) return false;
    if (color.a == 0) return false;
    if (u_Dots == 1)
    return int(gl_FragCoord.x) - (u_DotsRadius * int(gl_FragCoord.x / u_DotsRadius)) == 0
        && int(gl_FragCoord.y) - (u_DotsRadius * int(gl_FragCoord.y / u_DotsRadius)) == 0;
    return int(gl_FragCoord.x) % u_DotsRadius == 0 || int(gl_FragCoord.y) % u_DotsRadius == 0;
}

vec4 gradient(vec4 rgb, vec4 rgb2, float step, float time) {
    vec2 frag = vec2(gl_FragCoord.xy);
    float distance = sqrt(frag.x * frag.x + frag.y * frag.y);

    distance = distance / step;

    distance = ((sin(distance + time) + 1.0) / 2.0);

    float distanceInv = 1. - distance;
    float r = rgb.r * distance + rgb2.r * distanceInv;
    float g = rgb.g * distance + rgb2.g * distanceInv;
    float b = rgb.b * distance + rgb2.b * distanceInv;
    float a = rgb.a * distance + rgb2.a * distanceInv;
    return vec4(r, g, b, a);
}

void main() {
    color = vec4(0.0);
    vec4 center = texture(DiffuseSampler, v_TexCoord);
    vec4 overlay = texture(u_Overlay, v_TexCoord * vec2(1.0, -1.0));

    if (center.a != 0.0) {
        if (u_ShapeMode == 0 || (u_Image && overlay.a == 0.0)) discard;
        vec4 fill = gradient(u_FillColor, u_FillColor2, u_Step * 300., u_Time);
        if (decorator(fill)) {
            center = vec4(fill.rgb, u_DotsAlpha);
        } else if (u_Image) {
            center.rgb = mix(overlay.rgb, fill.rgb, fill.a);
            center.a = u_OverlayAlpha;
        } else {
            center = fill;
        }
    }
    else {
        if (u_ShapeMode == 1 || u_Width == 0.0) discard;

        float dist = u_Width * u_Width + 1.0;

        if (u_FastLines && u_Width > 2) {
            bool present = false;

            for (int x = -u_Width; x <= u_Width; x += u_Width) {
                for (int y = -u_Width; y <= u_Width; y += u_Width) {
                    vec4 offset = texture(DiffuseSampler, v_TexCoord + v_OneTexel * vec2(x, y));
                    if (offset.a != 0.0) {
                        present = true;
                        break;
                    }
                }
            }

            if (!present) discard;
        }


        for (int x = -u_Width; x <= u_Width; x++) {
            for (int y = -u_Width; y <= u_Width; y++) {
                vec4 offset = texture(DiffuseSampler, v_TexCoord + v_OneTexel * vec2(x, y));

                if (offset.a != 0) {
                    dist = min(x * x + y * y - 1.0, dist);
                    center = offset;
                }
            }
        }

        float minDist = u_Width * u_Width;

        if (dist > minDist)
            center.a = 0.0;
        else {
            vec4 outline = gradient(u_OutlineColor, u_OutlineColor2, u_Step * 300., u_Time);
            center.rgb = outline.rgb;
            center.a = min((1.0 - (dist / minDist)) * u_GlowMultiplier, 1.0) * outline.a;
            if (dist <= 1.5 && u_GlowMultiplier > 0)
                center.a = 0.8;
        }
    }

    color = center;
}
