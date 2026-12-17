'use strict';
// NexaFish terrain: a smooth, baked ground layer (no tiles). Water has depth shading and foam,
// the shore blends into sand and grass, paths and the plaza have soft edges.
// The pixel work is pure (typed arrays) so it can be time-sliced across frames.
(function(){
function createTerrain(P){
 const W=P.W,H=P.H,S=P.S,LW=Math.ceil(W*S),LH=Math.ceil(H*S);
 const NT=new Float32Array(65536);{let s=90210;for(let i=0;i<65536;i++){s=(Math.imul(s,1664525)+1013904223)|0;NT[i]=((s>>>8)&0xffff)/65535;}}
 function vn(x,y){const xi=Math.floor(x),yi=Math.floor(y),xf=x-xi,yf=y-yi,u=xf*xf*(3-2*xf),v=yf*yf*(3-2*yf);
  const a=NT[((yi&255)<<8)|(xi&255)],b=NT[((yi&255)<<8)|((xi+1)&255)],c=NT[(((yi+1)&255)<<8)|(xi&255)],d=NT[(((yi+1)&255)<<8)|((xi+1)&255)];
  return a+(b-a)*u+(c-a)*v+(a-b-c+d)*u*v;}
 const sm=(a,b,x)=>{let t=(x-a)/(b-a);t=t<0?0:t>1?1:t;return t*t*(3-2*t);};
 const colA=new Float32Array(LW),rowB=new Float32Array(LH),rowC=new Float32Array(LH);
 for(let i=0;i<LW;i++)colA[i]=P.riverA(i/S);
 for(let j=0;j<LH;j++){rowB[j]=P.riverB(j/S);rowC[j]=P.riverC(j/S);}
 let water=new Uint8ClampedArray(LW*LH*4),land=new Uint8ClampedArray(LW*LH*4);
 const ponds=P.ponds,HWA=P.HWA,HWB=P.HWB,HWC=P.HWC,SX=P.spawn.x,SY=P.spawn.y;
 let row=0;
 function bake(budgetMs){
  const t0=Date.now();
  while(row<LH){
   const j=row,wy=j/S,bY=rowB[j],cY=rowC[j];
   for(let i=0;i<LW;i++){
    const wx=i/S,aX=colA[i];
    // signed distance: negative = water
    let d=Math.abs(wy-aX)-HWA;
    if(wy>aX){const db=Math.abs(wx-bY)-HWB;if(db<d)d=db;if(wy<2800){const dc=Math.abs(wx-cY)-HWC;if(dc<d)d=dc;}}
    for(let k=0;k<ponds.length;k++){const p=ponds[k],e=Math.sqrt(((wx-p[0])/p[2])**2+((wy-p[1])/p[3])**2),dp=(e-1)*Math.min(p[2],p[3]);if(dp<d)d=dp;}
    const bd=Math.min(wx-150,wy-150,W-150-wx,H-150-wy);if(bd<d)d=bd;
    const o=(j*LW+i)*4;
    const n1=vn(wx*.0055,wy*.0055),n2=vn(wx*.028,wy*.028),n3=vn(wx*.11,wy*.11);
    // ---------- water layer (also under the shore so the edge never shows a gap)
    {const dep=Math.min(1,Math.max(0,-d)/260+(n1-.5)*.12);
     let r,g,b;
     if(dep<.3){const t=dep/.3;r=92+(46-92)*t;g=204+(158-204)*t;b=214+(208-214)*t;}
     else{const t=Math.min(1,(dep-.3)/.7);r=46+(24-46)*t;g=158+(96-158)*t;b=208+(164-208)*t;}
     const sh=(n2-.5)*10+(n3-.5)*5;r+=sh*.6;g+=sh;b+=sh*.8;
     const fd=-d; // foam bands lapping at the shore
     if(fd>-2&&fd<26){const wave=.5+.5*Math.sin(fd*.42+n1*9);const f=sm(26,0,fd)*(.28+.5*wave);r+=(255-r)*f;g+=(255-g)*f;b+=(255-b)*f;}
     water[o]=r;water[o+1]=g;water[o+2]=b;water[o+3]=255;}
    // ---------- land layer
    if(d<-3){land[o+3]=0;continue;}
    let r,g,b;
    const gm=n1;r=112+(88-112)*gm;g=176+(150-176)*gm;b=86+(68-86)*gm;
    const gv=(n2-.5)*16+(n3-.5)*12;r+=gv*.7;g+=gv;b+=gv*.6;
    // sand band hugging the water
    const sw=sm(96+(n1-.5)*70,26+(n1-.5)*28,d);
    if(sw>0){const sv=(n2-.5)*14+(n3-.5)*8;let sr=232+sv,sg=214+sv,sb=160+sv*.8;
     if(d<16){const wet=1-sm(0,16,d);sr*=1-.14*wet;sg*=1-.13*wet;sb*=1-.1*wet;}
     r+=(sr-r)*sw;g+=(sg-g)*sw;b+=(sb-b)*sw;}
    // dirt paths
    let pd=1e9;
    if(wy>900&&wy<H-180)pd=Math.abs(wx-2400)-56;
    if(wx>260&&wx<W-260){const h=Math.abs(wy-1900)-56;if(h<pd)pd=h;}
    if(pd<30){const pw=sm(12,-12,pd+(n2-.5)*18);if(pw>0){const dv=(n2-.5)*18+(n3-.5)*14;
      r+=(176+dv-r)*pw;g+=(136+dv*.9-g)*pw;b+=(92+dv*.7-b)*pw;
      if(pd<-48&&n3>.7){r-=6;g-=6;b-=5;}}}
    // plaza stones
    const pe=(Math.sqrt(((wx-SX)/330)**2+((wy-SY)/250)**2)-1)*250;
    if(pe<30){const zw=sm(10,-10,pe+(n2-.5)*10);if(zw>0){
      const cx=Math.floor(wx/46),cy=Math.floor(wy/46),sv=((cx*7+cy*13)%5-2)*3+(n3-.5)*8;
      const gx=wx-cx*46,gy=wy-cy*46,grout=(gx<2.2||gy<2.2)?-16:0;
      r+=(188+sv+grout-r)*zw;g+=(181+sv+grout-g)*zw;b+=(166+sv+grout-b)*zw;}}
    land[o]=r;land[o+1]=g;land[o+2]=b;land[o+3]=255*sm(-2.6,2.6,d);
   }
   row++;
   if(budgetMs&&(row&7)===0&&Date.now()-t0>budgetMs)break;
  }
  return row>=LH;
 }
 return {LW,LH,S,get water(){return water;},get land(){return land;},release(){water=null;land=null;},bake,progress:()=>row/LH};
}
if(typeof window!=='undefined')window.createTerrain=createTerrain;
if(typeof module!=='undefined')module.exports=createTerrain;
})();
