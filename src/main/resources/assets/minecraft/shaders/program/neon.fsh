#version 150
uniform sampler2D DiffuseSampler;
uniform vec3 color;
uniform float bodyAlpha;
uniform float glowAlpha;
in vec2 texCoord;
out vec4 fragColor;
void main(){
 vec4 mask=texture(DiffuseSampler,texCoord);
 float core=clamp(mask.g,0.0,1.0);
 float halo=1.0-exp(-mask.r*5.0);
 float edgeAlpha=clamp((core+halo*(1.0-core))*glowAlpha,0.0,1.0);
 float fillAlpha=mask.b*bodyAlpha;
 float alpha=edgeAlpha+fillAlpha*(1.0-edgeAlpha);
 vec3 rgb=mix(color,mix(color,vec3(1.0),0.35),core);
 fragColor=vec4(rgb,alpha);
}
