#version 330

#moj_import <minecraft:globals.glsl>

// colour, surface (metal, roughness, shade) and normals of the knife
uniform sampler2D Sampler0;
uniform sampler2D SurfaceSampler;
uniform sampler2D NormalSampler;
#ifdef FLOW
uniform sampler2D MaskSampler;
uniform sampler2D PatternSampler;
#endif

in vec3 place;
in vec3 facing;
in vec2 texCoord0;
in vec4 amount;
in vec3 worldLight;

out vec4 fragColor;

const vec3 KEY = vec3(0.3487, 0.7970, 0.4931);
const vec3 FILL = vec3(-0.7474, 0.2874, 0.5990);

// The normal map turned into view space with the slopes of position and texture on the screen, so the model needs no tangents.
vec3 detailed(vec3 n) {
    vec3 px = dFdx(place);
    vec3 py = dFdy(place);
    vec2 tx = dFdx(texCoord0);
    vec2 ty = dFdy(texCoord0);
    vec3 across = cross(py, n);
    vec3 along = cross(n, px);
    vec3 t = across * tx.x + along * ty.x;
    vec3 b = across * tx.y + along * ty.y;
    float size = max(dot(t, t), dot(b, b));
    if (size < 1.0e-20) {
        return n;
    }
    vec3 m = texture(NormalSampler, texCoord0).xyz * 2.0 - 1.0;
    // the pack has its green channel pointing down
    return normalize((t * m.x - b * m.y) / sqrt(size) + n * max(m.z, 0.05));
}

// GGX highlight with the cheap visibility term
float highlight(vec3 n, vec3 v, vec3 l, float rough) {
    vec3 h = normalize(v + l);
    float a = rough * rough;
    float a2 = a * a;
    float nh = max(dot(n, h), 0.0);
    float lh = max(dot(l, h), 0.1);
    float d = nh * nh * (a2 - 1.0) + 1.0;
    return min(a2 / (d * d * lh * lh * (rough * 4.0 + 2.0)), 6.0) * max(dot(n, l), 0.0);
}

void main() {
    vec4 base = texture(Sampler0, texCoord0);
    if (base.a < CUTOUT) {
        discard;
    }
    vec3 surface = texture(SurfaceSampler, texCoord0).rgb;
    float metal = surface.r;
    float rough = clamp(surface.g, 0.12, 1.0);
    float shade = surface.b;
    float shine = amount.g * 2.0;
    vec3 v = normalize(-place);
    vec3 n = normalize(facing);
    n = dot(n, v) < 0.0 ? -n : n;
    n = detailed(n);

    float diffuse = 0.56 + 0.40 * max(dot(n, KEY), 0.0) + 0.12 * max(dot(n, FILL), 0.0);
    vec3 color = base.rgb * diffuse * mix(0.45, 1.0, shade) * (1.0 - 0.3 * metal * min(shine, 1.0));
    vec3 own = mix(vec3(0.06), min(base.rgb * 1.15 + 0.05, vec3(1.0)), metal);
    float lamps = highlight(n, v, KEY, rough) + 0.45 * highlight(n, v, FILL, rough);
    // a bright sky above a dark floor, the rougher the more even
    vec3 r = reflect(-v, n);
    float sky = mix(smoothstep(-0.25, 0.85, r.y), 0.35, rough * rough);
    float rim = pow(1.0 - clamp(dot(n, v), 0.0, 1.0), 5.0);
    vec3 mirrored = mix(own, vec3(1.0), rim * (1.0 - rough)) * sky * (1.0 - 0.75 * rough);
    color += (own * lamps * 0.5 + mirrored * 0.32) * shade * shine;
    // bright colours run out softly instead of turning white, and keep their tone
    float most = max(color.r, max(color.g, color.b));
    if (most > 0.7) {
        color *= (0.7 + 0.3 * (1.0 - exp((0.7 - most) / 0.3))) / most;
    }
    color *= mix(vec3(0.36), vec3(1.0), worldLight);

    float time = GameTime * 1200.0;
#ifdef FLOW
    vec4 mask = texture(MaskSampler, texCoord0);
    vec3 stream = texture(PatternSampler, texCoord0 * 1.8 - vec2(0.0, time * 0.3)).rgb;
    color += stream * clamp(mask.g + mask.b, 0.0, 1.0) * 0.75;
#endif
    if (amount.r > 0.0) {
        float way = texCoord0.x * 3.7 + texCoord0.y * 4.3;
        float wide = 0.5 + 0.5 * sin(way * 6.2832 - time * 2.6);
        float thin = 0.5 + 0.5 * sin((texCoord0.x * 2.9 - texCoord0.y * 5.1) * 6.2832 + time * 1.7);
        color += vec3(0.40, 0.14, 0.72) * (pow(wide, 7.0) * 0.6 + pow(thin, 14.0) * 0.3) * amount.r * 1.5;
    }
    fragColor = vec4(color, base.a);
}
