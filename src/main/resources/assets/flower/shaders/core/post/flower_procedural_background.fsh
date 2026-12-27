#version 330 core
layout(std140) uniform FlowerPost {
    vec2 OutSize;
    float time;
    vec2 resolution;
};



   in  vec2 vUv;
   out vec4 fragColor;
   float hash21(vec2 p){vec3 p3=fract(vec3(p.xyx)*.1031);p3+=dot(p3,p3.yzx+33.33);return fract((p3.x+p3.y)*p3.z);}
   float vnoise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash21(i),hash21(i+vec2(1,0)),f.x),mix(hash21(i+vec2(0,1)),hash21(i+vec2(1,1)),f.x),f.y);}
   float fbm(vec2 p){float v=0.,a=.5;mat2 rot=mat2(cos(.5),sin(.5),-sin(.5),cos(.5));for(int i=0;i<6;i++){v+=a*vnoise(p);p=rot*p*2.1+vec2(1.7,9.2);a*=.5;}return v;}
   float warpFbm(vec2 p,float t){vec2 q=vec2(fbm(p+t*.04),fbm(p+vec2(5.2,1.3)+t*.03));vec2 r=vec2(fbm(p+4.*q+vec2(1.7,9.2)+t*.02),fbm(p+4.*q+vec2(8.3,2.8)+t*.02));return fbm(p+4.*r+t*.01);}
   void main(){
       vec2 uv=vUv,p=(vUv-.5)*vec2(resolution.x/resolution.y,1.)*2.2;
       float t=time,f=warpFbm(p*1.1,t);
       vec3 c0=vec3(.02,.04,.12),c1=vec3(.05,.02,.18),c2=vec3(.1,.28,.55),c3=vec3(.55,.12,.6),c4=vec3(.8,.9,1.);
       vec3 col;
       if(f<.2)col=mix(c0,c1,f/.2);else if(f<.5)col=mix(c1,c2,(f-.2)/.3);else if(f<.7)col=mix(c2,c3,(f-.5)/.2);else col=mix(c3,c4,(f-.7)/.3);
       col+=c4*pow(max(f-.8,0.),2.)*3.;
       vec2 g1=vec2(sin(t*.22)*.4,cos(t*.17)*.3),g2=vec2(cos(t*.19)*.5,sin(t*.25)*.25);
       col+=vec3(.08,.35,.9)*(.18/(dot(p-g1,p-g1)+.12));
       col+=vec3(.6,.1,.85)*(.12/(dot(p-g2,p-g2)+.1));
       col+=sin(uv.y*resolution.y*1.8+t*5.)*.008;
       col*=clamp(1.-dot(p*.55,p*.55),0.,1.)*.45+.55;
       col*=.82;
       fragColor=vec4(clamp(col,0.,1.),1.);
   }
