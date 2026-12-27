#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    vec2 Direction;
    float radius;
    float softness;
};

uniform sampler2D DiffuseSampler;



in vec2 texCoord;
out vec4 fragColor;
void main(){
 vec4 center=texture(DiffuseSampler,texCoord);
 vec2 pixel=Direction/vec2(textureSize(DiffuseSampler,0));
 float sigma=max(0.5,radius*(0.65+softness*0.55));
 int support=int(ceil(3.0*sigma));
 float total=0.0,weightSum=0.0;
 // Consecutive texels prevent separated copies at large radii.
 for(int i=-24;i<=24;++i){
  if(abs(i)>support)continue;
  float weight=exp(-float(i*i)/(2.0*sigma*sigma));
  total+=texture(DiffuseSampler,texCoord+pixel*float(i)).r*weight;
  weightSum+=weight;
 }
 fragColor=vec4(total/max(weightSum,0.0001),center.gba);
}
