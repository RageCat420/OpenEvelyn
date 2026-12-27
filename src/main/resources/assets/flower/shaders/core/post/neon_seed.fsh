#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
};

uniform sampler2D DiffuseSampler;
in vec2 texCoord;
out vec4 fragColor;
void main() {
 vec2 pixel=1.0/vec2(textureSize(DiffuseSampler,0));
 float a=texture(DiffuseSampler,texCoord).a;
 float lo=a,hi=a;
 for(int x=-1;x<=1;++x) for(int y=-1;y<=1;++y){
  float s=texture(DiffuseSampler,texCoord+pixel*vec2(x,y)).a;
  lo=min(lo,s);hi=max(hi,s);
 }
 float edge=hi-lo;
 fragColor=vec4(edge,edge,a,1.0);
}
