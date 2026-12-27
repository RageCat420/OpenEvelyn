#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

out vec3 place;
out vec3 facing;
out vec2 texCoord0;
out vec4 amount;
out vec3 worldLight;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    place = view.xyz;
    facing = mat3(ModelViewMat) * Normal;
    texCoord0 = UV0;
    amount = Color;
    worldLight = sample_lightmap(Sampler2, UV2).rgb;
}
