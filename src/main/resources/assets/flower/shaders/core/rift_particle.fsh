#version 330
in vec2 texCoord;
in vec4 vertexColor;
out vec4 fragColor;
void main() {
    if (texCoord.x > 2.0) {
        fragColor = vertexColor; // Solid 3D rim tubes / faceted shard geometry.
        return;
    }
    float d = length(texCoord);
    // Analytic white core and blue halo, evaluated at screen resolution; no sprite atlas.
    float core = 1.0 - smoothstep(.06, .17, d);
    float glow = exp(-d * d * 7.0) * (1.0 - smoothstep(.65, 1.0, d));
    float alpha = max(core, glow * .65) * vertexColor.a;
    if (alpha < .002) discard;
    fragColor = vec4(mix(vertexColor.rgb, vec3(.92, .96, 1.0), core * .85), alpha);
}
