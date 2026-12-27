#version 330
// Star field adapted from kisskiss6728/oyvey-ported-master, MIT; see bundled license.
in vec2 texCoord;
in vec4 vertexColor;
out vec4 fragColor;
layout(std140) uniform RiftStars { vec4 RiftData; };
vec4 hash43x(vec3 p) {
    uvec3 x = uvec3(ivec3(p));
    x = 1103515245U*((x.xyz >> 1U)^(x.yzx));
    uint h = 1103515245U*((x.x^x.z)^(x.y>>3U));
    uvec4 rz = uvec4(h, h*16807U, h*48271U, h*69621U);
    return vec4((rz >> 1) & uvec4(0x7fffffffU))/float(0x7fffffff);
}
vec3 FilteredStars(vec3 p, float pixelAngle) {
    vec3 col = vec3(0); float rad = .087*(RiftData.z); float dens = 0.15; float id = 0.; float z = 1.;
    for (float i = 0.; i < 5.; i++) {
        p *= mat3(0.86564, -0.28535, 0.41140, 0.50033, 0.46255, -0.73193, 0.01856, 0.83942, 0.54317);
        vec3 q = abs(p); vec3 p2 = p/max(q.x, max(q.y,q.z)); p2 *= rad;
        vec3 ip = floor(p2 + 1e-5); vec3 fp = fract(p2 + 1e-5);
        vec4 rand = hash43x(ip*283.1); vec3 q2 = abs(p2);
        vec3 pl = 1.0- step(max(q2.x, max(q2.y, q2.z)), q2);
        vec3 pp = fp - ((rand.xyz-0.5)*.6 + 0.5)*pl;
        float pr = length(ip) - rad;
        if (rand.w > (dens - dens*pr*0.035)) pp += 1e6;
        float starWidth = pow(fract(rand.w*172.1), 32.) + .25;
        float d = dot(pp, pp) / starWidth;
        float footprint = rad * pixelAngle / max(q.x, max(q.y, q.z));
        float variance = footprint * footprint / (12.0 * starWidth);
        float radius = 0.025 + variance;
        float energy = (radius * radius) / (0.025 * 0.025);
        float bri = dot(rand.xyz*(1.-pl),vec3(1));
        id = fract(rand.w*101.);
        col += bri*z*.00009*energy/pow(d + radius, 3.0)*(mix(vec3(1.0,0.45,0.1),vec3(0.75,0.85,1.), id)*0.6+0.4);
        rad = floor(rad*1.08); dens *= 1.45; z *= 0.6; p = p.yxz;
    }
    return col;
}

void main() {
    vec2 p = texCoord;
    // The actual mesh follows the Blender boundary. Wall UVs share this pipeline without a flat sprite mask.
    bool wall = p.x > 2.0;
    if (wall) p.x -= 4.0;
    float t = RiftData.x * .018;
    p = mat2(cos(t), -sin(t), sin(t), cos(t)) * p;
    vec3 direction = normalize(vec3(p * .8, 1.1));
    float pixelAngle = .5 * max(length(dFdx(direction)), length(dFdy(direction)));
    vec3 starlight = FilteredStars(direction, max(pixelAngle, .00001));
    vec3 tint = mix(vec3(.025, .018, .075), vec3(.075, .035, .15),
                    .5 + .5*sin(p.x*5.0+p.y*3.0+RiftData.x*.2));
    vec3 color = tint + starlight * RiftData.y;
    if (wall) color = color * .45 + vec3(.015, .025, .075);
    fragColor = vec4(color * vertexColor.rgb, vertexColor.a);
}
