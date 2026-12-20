'use strict';
// NexaFish: Pulau Rumah (pixel art). Pulau unik tiap user, kebun 4x4, Toko Beni, joystick.
// Adegan digambar ke kanvas kecil (1 unit = U px layar) lalu diperbesar tanpa smoothing supaya terlihat pixel art.
(function(){
const $=id=>document.getElementById(id);
const U=2,WW=640,WH=480,CX=325,CY=236,AX=265,AY=185;
const NP=16,COLS=4,PS=24,PG=4,GX=402,GY=205;
const plotRect=i=>({x:GX+(i%COLS)*(PS+PG),y:GY+Math.floor(i/COLS)*(PS+PG),w:PS,h:PS});
const STALL={x:232,y:262},HOUSE={x:300,y:152},WELL={x:388,y:170},PLAZA={x:300,y:345,r:38};
const SOLID=[[270,134,60,18],[208,248,48,14],[377,160,22,12]];
let cv,c,lo,l,vw=0,vh=0,dpr=1,on=false,raf=0,last=0,tick=0,data=null,sheetPlot=-1,sync=0,camX=0,camY=0;
let D=null,gnd=null,objs=[],flakes=[];
const heroImg=new Image();heroImg.src='hero.png';
const hero={x:300,y:222,face:'down',walk:0,go:null,after:null,moving:false};
const jv={x:0,y:0};
const pops=[];
const api=(p,m,b)=>window.G.api(p,m,b);
const toast=m=>window.G.toast(m);
function fx(r){if(r&&r.fx){try{FX.syncFx(r.fx);}catch(e){}$('hGems').textContent=r.fx.gems||0;}}
function crop(id){return data&&data.crops.find(x=>x.id===id);}
function ripeAt(p){const k=crop(p.crop);return p.at+k.secs*1000*(p.watered?.75:1);}
function nowS(){return Date.now()+(data?data.now-data._t0:0);}
function prog(p){const t=nowS(),r=ripeAt(p);return Math.max(0,Math.min(1,(t-p.at)/(r-p.at)));}
function fmt(ms){const s=Math.max(0,Math.ceil(ms/1000)),h=Math.floor(s/3600),m=Math.floor(s/60)%60;return h>0?h+'j '+String(m).padStart(2,'0')+'m':m+':'+String(s%60).padStart(2,'0');}
function mk(seed){let a=seed|0;return()=>{a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}
const VAR={wortel:['#f08a24','#8e44ad','#f2c230'],stroberi:['#e03148','#f2f2f2','#c0392b'],tomat:['#e0392f','#f2c230','#e86aa0'],kentang:['#b98a52','#c0575a','#d9c27a'],bunga:['#f6c721','#ff8a3d','#f4f0ff'],jagung:['#f2cf3a','#9b59b6','#f5f0d0'],semangka:['#2f8a3e','#1f5f2c','#d6b82e'],anggur:['#7a3fb5','#3f8f3a','#b04a7a'],labu:['#e8731a','#f1ead8','#6aa84f'],nanas:['#f2c230','#e8731a','#c9d04a']};
// ---------- helpers gambar pixel ----------
const R=(x,y,w,h,col)=>{l.fillStyle=col;l.fillRect(Math.round(x),Math.round(y),Math.max(1,Math.round(w)),Math.max(1,Math.round(h)));};
function ci(x,y,r,col){l.fillStyle=col;for(let dy=-r;dy<=r;dy++){const w=Math.floor(Math.sqrt(r*r-dy*dy+.5));l.fillRect(Math.round(x-w),Math.round(y+dy),w*2+1,1);}}
function el(x,y,rx,ry,col){l.fillStyle=col;for(let dy=-ry;dy<=ry;dy++){const w=Math.floor(rx*Math.sqrt(1-dy*dy/(ry*ry)));l.fillRect(Math.round(x-w),Math.round(y+dy),w*2+1,1);}}
function sh(x,y,w){el(x,y,w,Math.max(2,w*.3),'rgba(20,40,60,.28)');}
const hs=(x,y,s)=>{let h=(x*374761393+y*668265263+s*2147483647)|0;h=(h^(h>>>13))*1274126177|0;return((h^(h>>>16))>>>0)/4294967296;};
// ---------- pulau unik ----------
function buildDeco(){let id='guest';try{id=String(window.G.bridge.uid()||'guest');}catch(e){}let h=2166136261;for(let i=0;i<id.length;i++){h^=id.charCodeAt(i);h=Math.imul(h,16777619);}
 const r=mk(h),pick=a=>a[Math.floor(r()*a.length)];
 const biome=pick(['salju','salju','rumput','gugur']);
 const d={seed:h&0xffff,biome,p1:r()*6.28,p2:r()*6.28,p3:r()*6.28,
  roof:pick([['#d9574a','#b13f33'],['#4f7fd6','#35589e'],['#7a55b8','#583c8a'],['#2f9b6b','#23744f'],['#e0a13a','#b87d22'],['#5b6275','#414859']]),
  wall:pick([['#c98d54','#a87040'],['#d9a066','#b98048'],['#b57a4a','#946038'],['#cfa072','#ad8057']]),
  awn:pick(['#d9523f','#3f7fd9','#2fa36b','#e0a030']),boat:pick(['#d9523f','#3f7fd9','#e0b030','#8a4fd0']),
  pond:r()<.5?[165,335]:[470,385],extra:pick(['bench','cairn','tent','sign']),trees:[],bushes:[],flow:[]};
 d.cv={};for(const k of Object.keys(VAR))d.cv[k]=pick(VAR[k]);
 const R0=[[250,96,100,66],[360,132,50,52],[185,198,88,78],[384,184,150,150],[255,305,92,90],[140,285,50,60],[d.pond[0]-52,d.pond[1]-30,104,60],[285,150,30,170]];
 const res=(x,y,m)=>R0.some(q=>x>q[0]-m&&x<q[0]+q[2]+m&&y>q[1]-m&&y<q[1]+q[3]+m);
 let tries=0;const n=10+Math.floor(r()*5);
 while(d.trees.length<n&&tries++<600){const x=Math.round(110+r()*430),y=Math.round(100+r()*270);if(!inside(x,y,.78,d)||res(x,y,6))continue;if(d.trees.some(t=>Math.hypot(t[0]-x,(t[1]-y)*1.3)<26))continue;
  d.trees.push([x,y,pick(biome==='salju'?['pine','pine','palm','round']:biome==='gugur'?['round','round','pine','palm']:['palm','round','palm','pine'])]);}
 tries=0;while(d.bushes.length<8&&tries++<300){const x=Math.round(100+r()*440),y=Math.round(110+r()*260);if(inside(x,y,.8,d)&&!res(x,y,2)&&!d.trees.some(t=>Math.hypot(t[0]-x,t[1]-y)<14))d.bushes.push([x,y]);}
 tries=0;while(d.flow.length<46&&tries++<500){const x=Math.round(100+r()*450),y=Math.round(100+r()*280);if(inside(x,y,.84,d)&&!res(x,y,0))d.flow.push([x,y,pick(['#ff7aa8','#ffd54a','#ffffff','#c77dff','#ff9a5a','#7ad3ff'])]);}
 D=d;}
function rad(th,d){return 1+.1*Math.sin(2*th+d.p1)+.07*Math.sin(3*th+d.p2)+.04*Math.sin(5*th+d.p3);}
function inside(x,y,k,d){d=d||D;const dx=(x-CX)/AX,dy=(y-CY)/AY;return Math.hypot(dx,dy)/rad(Math.atan2(dy,dx),d)<=k;}
function tval(x,y){const dx=(x-CX)/AX,dy=(y-CY)/AY;return Math.hypot(dx,dy)/rad(Math.atan2(dy,dx),D);}
// lapisan tanah statis (dibuat sekali per pulau)
function buildGround(){const g=document.createElement('canvas');g.width=WW;g.height=WH;const x=g.getContext('2d');const im=x.createImageData(WW,WH),px=im.data;const sn=D.biome==='salju',au=D.biome==='gugur';
 const cols=sn?{g:['#f4f9fc','#e6f0f7','#ffffff','#dbe8f2'],e:['#cfe2ee','#c3d8e8'],s:'#b5cfe2'}:au?{g:['#a9b94a','#9eae42','#b8c455','#c28a3a'],e:['#ead59a','#e0c98a'],s:'#d8bf86'}:{g:['#6fbe4f','#63b246','#7ac95a','#5aa840'],e:['#efdba4','#e6cf92'],s:'#dcc07f'};
 const hex=s=>[parseInt(s.slice(1,3),16),parseInt(s.slice(3,5),16),parseInt(s.slice(5,7),16)];
 const put=(i,c,a)=>{px[i]=c[0];px[i+1]=c[1];px[i+2]=c[2];px[i+3]=a;};
 const CG=cols.g.map(hex),CE=cols.e.map(hex),CS=hex(cols.s);
 for(let y=0;y<WH;y++)for(let xx=0;xx<WW;xx++){const t=tval(xx,y),i=(y*WW+xx)*4,n=hs(xx>>1,y>>1,D.seed);
  if(t<=.86){const k=n<.62?0:n<.82?1:n<.93?2:3;put(i,CG[k===3&&!au&&!sn?1:k],255);}
  else if(t<=.95)put(i,CE[n<.5?0:1],255);
  else if(t<=1.0)put(i,CS,255);
  else if(t<=1.09)put(i,hex('#79d3ee'),255);
  else if(t<=1.2)put(i,hex('#4fb6e6'),(t<1.15?200:120));}
 x.putImageData(im,0,0);l=x;
 // jalan tanah
 const pathCol=sn?'#d3bf98':'#c9a878',pathEdge=sn?'#bfa97c':'#b08f5c';
 const seg=(x0,y0,x1,y1,w)=>{const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0));for(let i=0;i<=n;i++){const px_=x0+(x1-x0)*i/n,py=y0+(y1-y0)*i/n;R(px_-w/2-1,py-w/2-1,w+2,w+2,pathEdge);}for(let i=0;i<=n;i++){const px_=x0+(x1-x0)*i/n,py=y0+(y1-y0)*i/n;R(px_-w/2,py-w/2,w,w,pathCol);}};
 seg(300,154,300,312,12);seg(250,252,300,252,10);seg(300,252,396,252,10);seg(300,252,300,260,10);
 if(D.pond[0]<300)seg(300,300,200,325,8);else seg(300,330,440,375,8);
 // plaza batu
 for(let yy=-PLAZA.r;yy<=PLAZA.r;yy++)for(let xx=-PLAZA.r;xx<=PLAZA.r;xx++){const d2=Math.hypot(xx,yy*1.15);if(d2>PLAZA.r)continue;const ry=(yy+PLAZA.r)>>2,rx=(xx+PLAZA.r+(ry&1)*3)%6;R(PLAZA.x+xx,PLAZA.y+yy,1,1,d2>PLAZA.r-2?'#8f8a7a':(rx===0||((yy+PLAZA.r)&3)===0?'#a39b88':((xx+yy)&7?'#cdc4af':'#c2b9a3')));}
 // dermaga kayu
 for(let yy=378;yy<446;yy+=2)R(291,yy,18,2,(yy>>1)&1?'#a9783f':'#b98649');R(289,378,2,68,'#7a4a24');R(309,378,2,68,'#7a4a24');
 for(let yy=382;yy<446;yy+=14){R(288,yy,4,4,'#5e3a1d');R(308,yy,4,4,'#5e3a1d');}
 // kolam
 const P=D.pond;el(P[0],P[1],40,21,sn?'#bfe3f2':'#6ec6ec');el(P[0],P[1],37,18,sn?'#8fd0ee':'#4cb3e0');for(let a=0;a<18;a++){const th=a/18*6.28;R(P[0]+Math.cos(th)*41,P[1]+Math.sin(th)*22,3,2,a%2?'#9aa3ad':'#b4bcc5');}
 // pagar kebun
 const fx0=GX-9,fy0=GY-9,fx1=GX+COLS*PS+(COLS-1)*PG+8,fy1=GY+COLS*PS+(COLS-1)*PG+8;
 for(let xx=fx0;xx<=fx1;xx+=2){R(xx,fy0+2,2,1,'#a9783f');R(xx,fy1,2,1,'#a9783f');}
 for(let yy=fy0;yy<=fy1;yy+=2){if(yy<248||yy>262)R(fx0,yy,1,2,'#a9783f');R(fx1,yy,1,2,'#a9783f');}
 for(let xx=fx0;xx<=fx1;xx+=9){R(xx,fy0-2,3,6,'#8a5a2b');R(xx,fy1-2,3,6,'#8a5a2b');if(sn){R(xx,fy0-3,3,2,'#fff');R(xx,fy1-3,3,2,'#fff');}}
 for(let yy=fy0;yy<=fy1;yy+=9){R(fx0,yy,3,6,'#8a5a2b');R(fx1,yy,3,6,'#8a5a2b');}
 // bunga / rumput kecil
 for(const f of D.flow){if(sn){R(f[0],f[1],2,1,'#d9c25a');R(f[0]+1,f[1]-1,1,1,'#d9c25a');}else{R(f[0],f[1],1,3,'#3a8a3a');R(f[0]-1,f[1]-2,3,2,f[2]);}}
 for(const b of D.bushes){const bc=sn?['#dfeaf3','#2f7f4a']:au?['#c2762a','#a8602a']:['#3e9a45','#2f8a3e'];ci(b[0],b[1],5,bc[1]);ci(b[0]-1,b[1]-2,4,bc[0]);if(sn)R(b[0]-4,b[1]-5,8,2,'#fff');}
 gnd=g;}
// ---------- sprite pixel ----------
function pine(x,y,s){sh(x,y,9);R(x-2,y-6,4,6,'#6b4423');const g=s==='salju'?'#2f7f4a':'#2f8a45',gd=s==='salju'?'#256a3d':'#25733a';for(let t=0;t<3;t++){const by=y-6-t*9,w=19-t*4;for(let r=0;r<10;r++){const ww=Math.round(w*(1-r/11));R(x-ww/2,by-r,ww,1,r%3===0?gd:g);}}
 if(s==='salju'){for(let t=0;t<3;t++){const by=y-6-t*9,w=19-t*4;R(x-w/2+2,by-3,w/2,2,'#fff');R(x-2,by-9-1,4,2,'#fff');R(x+w/2-4,by-1,3,2,'#fff');}}}
function palm(x,y,snow){sh(x,y,9);const sw=Math.sin(tick*1.3+x)*1.5;for(let i=0;i<22;i++){const o=Math.round(Math.sin(i/22*1.6)*3);R(x+o+(i>14?sw*.3:0),y-i,3,1,i%4===0?'#6b4423':'#8a5a2b');}
 const tx=x+3+sw*.4,ty=y-23;const fr=[[-1,-.4],[-1,.2],[1,-.4],[1,.2],[0,-1],[-.6,.5],[.6,.5]];for(const f of fr){for(let i=0;i<12;i++){const px_=tx+f[0]*i*1.1,py=ty+f[1]*i*.6+i*i*.025;R(px_,py,3,2,i%3?'#34a049':'#2a8a3d');}}
 R(tx-2,ty,4,3,'#6b4423');if(snow){R(tx-9,ty-1,5,2,'#fff');R(tx+4,ty-1,5,2,'#fff');R(tx-2,ty-3,4,2,'#fff');}}
function rtree(x,y,b){sh(x,y,11);R(x-2,y-9,4,9,'#6b4423');const cl=b==='gugur'?['#e0782a','#c05f1f','#f0a040']:b==='salju'?['#3f8f50','#2f7f4a','#4fa05e']:['#3fa84d','#2f8f3f','#58c264'];ci(x,y-17,10,cl[1]);ci(x-3,y-20,7,cl[0]);ci(x+4,y-14,6,cl[0]);R(x-5,y-22,3,2,cl[2]);if(b==='salju'){R(x-8,y-26,14,3,'#fff');R(x-3,y-28,8,2,'#fff');R(x+5,y-20,4,2,'#fff');}}
function house(x,y){sh(x,y+1,36);const w=60,wh=32;R(x-w/2,y-wh,w,wh,D.wall[0]);for(let i=0;i<wh;i+=4)R(x-w/2,y-wh+i+3,w,1,D.wall[1]);R(x-w/2,y-wh,2,wh,D.wall[1]);R(x+w/2-2,y-wh,2,wh,D.wall[1]);
 for(let r=0;r<19;r++){const ww=Math.round(80-r*3.7);R(x-ww/2,y-wh-r,ww,1,r%4===3?D.roof[1]:D.roof[0]);}
 R(x-40,y-wh+1,80,2,D.roof[1]);
 R(x+16,y-wh-18,8,14,'#9a5a4a');R(x+15,y-wh-19,10,3,'#7a4538');
 if(D.biome==='salju'){for(let r=14;r<19;r++){const ww=Math.round(80-r*3.7);R(x-ww/2,y-wh-r,ww,1,'#fff');}R(x-42,y-wh+1,84,3,'#e9f2f8');R(x+15,y-wh-21,10,3,'#fff');}
 R(x-6,y-18,12,18,'#7a4a24');R(x-6,y-18,12,2,'#5e3a1d');R(x+3,y-9,2,2,'#ffd54a');
 for(const dx of[-21,21]){R(x+dx-6,y-25,12,11,'#7a4a24');R(x+dx-5,y-24,10,9,'#a7dcf2');R(x+dx-1,y-24,2,9,'#7a4a24');R(x+dx-5,y-20,10,1,'#7a4a24');R(x+dx-7,y-14,14,2,'#a9783f');}
 R(x-12,y-1,24,3,'#b8a07a');
 const s=(tick*18)%50;for(let i=0;i<3;i++){const a=.55-((s+i*17)%50)/100;l.globalAlpha=Math.max(0,a);R(x+19+Math.sin(tick*2+i)*3,y-wh-21-((s+i*17)%50),4+i,4+i,'#e8e8e8');}l.globalAlpha=1;}
function well(x,y){sh(x,y,13);el(x,y-4,11,6,'#8d949e');R(x-11,y-4,22,5,'#9aa3ad');el(x,y-5,8,4,'#3f9ad8');R(x-11,y-22,2,18,'#7a4a24');R(x+9,y-22,2,18,'#7a4a24');R(x-13,y-26,26,5,D.roof[0]);R(x-13,y-22,26,1,D.roof[1]);if(D.biome==='salju')R(x-13,y-28,26,3,'#fff');}
function stall(x,y){sh(x,y,28);
 // Beni (NPC)
 R(x-4,y-21,8,8,'#f0c9a0');R(x-5,y-24,10,4,'#c0392b');R(x-6,y-21,12,1,'#8e2a20');R(x-3,y-18,1,1,'#222');R(x+2,y-18,1,1,'#222');R(x-6,y-13,12,6,'#3f7fd9');
 R(x-24,y-14,48,14,'#a9783f');R(x-24,y-14,48,2,'#c79556');for(let i=0;i<48;i+=8)R(x-24+i,y-12,1,12,'#8a5a2b');
 const fr=['#e03148','#f2a31b','#7ac95a','#9b59b6'];for(let i=0;i<4;i++){R(x-21+i*11,y-18,8,4,'#8a5a2b');for(let k=0;k<3;k++)R(x-20+i*11+k*2,y-20+(k&1),2,2,fr[i]);}
 R(x-26,y-30,2,30,'#7a4a24');R(x+24,y-30,2,30,'#7a4a24');
 for(let i=0;i<52;i+=6){R(x-26+i,y-38,6,9,(i/6)%2?'#fff4e0':D.awn);R(x-26+i,y-29,6,2,(i/6)%2?'#fff4e0':D.awn);}
 R(x-26,y-39,52,2,'#00000022');if(D.biome==='salju')R(x-27,y-41,54,3,'#fff');
 R(x-12,y-48,24,8,'#fff4dc');R(x-12,y-48,24,1,'#a67c3f');R(x-12,y-41,24,1,'#a67c3f');}
function lamp(x,y){sh(x,y,4);R(x-1,y-18,2,18,'#3a3f4a');R(x-3,y-23,6,5,'#ffe27a');R(x-4,y-24,8,1,'#3a3f4a');R(x-4,y-18,8,1,'#3a3f4a');l.globalAlpha=.18;ci(x,y-21,8,'#ffe27a');l.globalAlpha=1;if(D.biome==='salju')R(x-4,y-26,8,2,'#fff');}
function scare(x,y){sh(x,y,7);R(x-1,y-24,2,24,'#7a4a24');R(x-9,y-18,18,2,'#7a4a24');R(x-4,y-27,8,6,'#e8c98a');R(x-6,y-30,12,3,'#a9783f');R(x-3,y-34,6,4,'#a9783f');R(x-4,y-17,8,8,'#c0392b');R(x-9,y-19,2,4,'#e8c98a');R(x+7,y-19,2,4,'#e8c98a');}
function bench(x,y){sh(x,y,9);R(x-8,y-6,16,3,'#a9783f');R(x-8,y-10,16,2,'#c79556');R(x-7,y-4,2,4,'#7a4a24');R(x+5,y-4,2,4,'#7a4a24');if(D.biome==='salju')R(x-8,y-12,16,2,'#fff');}
function cairn(x,y){sh(x,y,8);el(x,y-3,8,4,'#8f97a3');el(x,y-9,6,3,'#a3abb6');el(x,y-14,4,3,'#b4bcc6');}
function tent(x,y){sh(x,y,14);for(let r=0;r<16;r++){const w=Math.round(30-r*1.9);R(x-w/2,y-r,w,1,r%4?'#d9573f':'#b8402b');}R(x-3,y-9,6,9,'#4a1d12');}
function sign(x,y){R(x-1,y-12,2,12,'#7a4a24');R(x-8,y-20,16,8,'#c79556');R(x-8,y-20,16,1,'#7a4a24');R(x-5,y-17,10,1,'#7a4a24');R(x-5,y-15,7,1,'#7a4a24');}
function boat(x,y){const b=Math.sin(tick*2)*1.5;R(x-14,y+b,28,6,D.boat);R(x-12,y+6+b,24,2,'#00000030');R(x-14,y+b,28,1,'#ffffff55');R(x,y-18+b,1,18,'#7a4a24');for(let i=0;i<12;i++)R(x+1,y-17+b+i,Math.max(1,10-i),1,'#fff4dc');}
function bubbleSparkle(){}
// tanaman pixel
function plant(id,stage,x,by,m){const col=D.cv[id]||'#f08a24',sc=Math.max(.8,Math.min(1.9,Math.pow(m||1,.55)));l.save();l.translate(Math.round(x),Math.round(by));l.scale(sc,sc);
 const G1='#3f9f3f',G2='#2f8a3e',w=Math.sin(tick*2+x)*.6;
 if(stage===0){R(-1,-4,2,4,G1);R(-3,-5,2,2,G2);R(1,-6,2,2,G2);}
 else if(stage===1){R(-1,-8,2,8,G1);R(-5,-8,4,2,G2);R(1,-10,4,2,G2);R(-4,-5,3,2,G1);R(1,-4,3,2,G1);}
 else if(stage===2){R(-1,-11,2,11,G1);ci(-4,-9,3,G2);ci(4,-10,3,G2);ci(0,-13,3,G1);R(-1,-14,2,2,col);}
 else{ripe(id,col,w);}
 l.restore();}
function ripe(id,col,w){const G1='#3f9f3f',G2='#2f8a3e';
 const bush=()=>{ci(-5,-6,4,G2);ci(5,-6,4,G2);ci(0,-9,5,G1);};
 if(id==='wortel'){R(-3,-9,2,6,G1);R(1,-10,2,7,G2);R(-1,-11,2,6,G1);R(-3,-3,6,3,col);R(-2,-1,4,2,col);}
 else if(id==='stroberi'){bush();for(const[a,b]of[[-6,-6],[4,-4],[0,-8],[7,-8]]){R(a,b,3,3,col);R(a+1,b-1,1,1,'#3f9f3f');}}
 else if(id==='tomat'){bush();for(const[a,b]of[[-7,-5],[3,-3],[-1,-9]]){ci(a+1,b,2,col);R(a+1,b-3,1,1,G2);}}
 else if(id==='kentang'){bush();for(const[a,b]of[[-6,-2],[0,-1],[5,-2]]){el(a+1,b,3,2,col);}}
 else if(id==='bunga'){R(-1,-18+w,2,18,G1);R(-5,-10,4,2,G2);R(1,-8,4,2,G2);ci(0,-20+w,6,col);ci(0,-20+w,3,'#6b3e1e');}
 else if(id==='jagung'){R(-1,-22,2,22,G1);R(-6,-15,5,2,G2);R(1,-11,6,2,G2);R(-6,-8,5,2,G1);R(1,-16,3,8,col);R(1,-17,3,2,'#f0e0a0');R(-4,-20,3,6,col);}
 else if(id==='semangka'){el(0,-5,8,5,col);for(let i=-6;i<=6;i+=3)R(i,-9,1,9,'#1d5a2a');R(-1,-11,2,2,G2);}
 else if(id==='anggur'){R(-1,-15,2,15,'#7a5a2b');ci(-5,-8,3,G2);ci(5,-10,3,G2);for(const[a,b]of[[-2,-6],[2,-6],[0,-3],[-2,-3],[2,-3],[0,0]])ci(a+3,b-2,2,col);}
 else if(id==='labu'){el(0,-5,7,5,col);R(-3,-9,1,9,'#00000022');R(3,-9,1,9,'#00000022');R(-1,-11,2,3,'#4a8a2a');R(1,-12,3,1,'#4a8a2a');}
 else if(id==='nanas'){el(0,-6,5,6,col);for(let i=-4;i<=4;i+=3)R(i,-11,1,10,'#00000020');for(let i=-9;i<0;i+=3)R(-5,i,10,1,'#00000020');for(let i=0;i<5;i++)R(-4+i*2,-15-(i%2)*2,2,5,'#3f9f3f');}
 else{bush();R(-2,-10,4,4,col);}}
// ---------- render ----------
function water(){const bg=l;bg.fillStyle='#2b8fd0';bg.fillRect(0,0,vw,vh);
 for(let gy=Math.floor(camY/14)-1;gy<=(camY+vh)/14+1;gy++)for(let gx=Math.floor(camX/22)-1;gx<=(camX+vw)/22+1;gx++){const p=hs(gx,gy,9)*6.28,a=Math.sin(tick*1.4+p);if(a>.55){const x=gx*22+hs(gx,gy,3)*16-camX,y=gy*14+hs(gx,gy,4)*8-camY;R(x,y,a>.85?5:3,1,'#6cc3ee');}}}
function drawPlots(){for(let i=0;i<NP;i++){const r=plotRect(i),p=data&&data.plots[i],wet=p&&p.watered;R(r.x,r.y,r.w,r.h,wet?'#5a3a22':'#7a5030');R(r.x,r.y,r.w,1,wet?'#6e472b':'#92613a');R(r.x,r.y+r.h-1,r.w,1,'#4a2d18');for(let k=4;k<r.h;k+=5)R(r.x+1,r.y+k,r.w-2,1,wet?'#4a2d18':'#664226');if(wet){R(r.x+2,r.y+2,2,2,'#7fd0ff');}}
 if(data)for(let i=0;i<NP;i++){const p=data.plots[i];if(!p)continue;const r=plotRect(i),q=prog(p),st=q>=1?3:q>.66?2:q>.28?1:0;plant(p.crop,st,r.x+r.w/2,r.y+r.h-3,p.sz&&p.sz.m);}}
function buildObjs(){objs=[];const add=(y,f)=>objs.push({y,f});
 add(HOUSE.y,()=>house(HOUSE.x,HOUSE.y));add(WELL.y,()=>well(WELL.x,WELL.y));add(STALL.y,()=>stall(STALL.x,STALL.y));
 add(300,()=>scare(535,306));
 for(const p of[[288,196],[312,196],[270,334],[330,334],[300,268]])add(p[1],()=>lamp(p[0],p[1]));
 for(const t of D.trees)add(t[1],()=>t[2]==='pine'?pine(t[0],t[1],D.biome):t[2]==='palm'?palm(t[0],t[1],D.biome==='salju'):rtree(t[0],t[1],D.biome));
 const ex=D.extra,ep=D.pond[0]<300?[205,300]:[440,350];
 if(ex==='bench')add(ep[1],()=>bench(ep[0],ep[1]));else if(ex==='cairn')add(ep[1],()=>cairn(ep[0],ep[1]));else if(ex==='tent')add(ep[1],()=>tent(ep[0],ep[1]));else add(ep[1],()=>sign(ep[0],ep[1]));
 add(430,()=>boat(332,436));objs.sort((a,b)=>a.y-b.y);}
function layer(front){const y0=hero.y;for(const o of objs){if(front?o.y>y0:o.y<=y0)o.f();}}
function resize(){if(!cv)return;const w=innerWidth,h=innerHeight;dpr=Math.min(devicePixelRatio||1,2);cv.width=Math.round(w*dpr);cv.height=Math.round(h*dpr);cv.style.width=w+'px';cv.style.height=h+'px';vw=Math.ceil(w/U);vh=Math.ceil(h/U);lo.width=vw;lo.height=vh;l=lo.getContext('2d');l.imageSmoothingEnabled=false;
 flakes=[];for(let i=0;i<70;i++)flakes.push([Math.random()*vw,Math.random()*vh,.2+Math.random()*.4,Math.random()*6]);}
function blit(){c.setTransform(1,0,0,1,0,0);c.imageSmoothingEnabled=false;c.drawImage(lo,0,0,vw,vh,0,0,vw*U*dpr,vh*U*dpr);}
function worldToScr(x,y){return[(x-Math.round(camX))*U,(y-Math.round(camY))*U];}
function txt(t,x,y,col,sz){c.font='900 '+(sz||12)+'px system-ui';c.textAlign='center';c.lineWidth=3.5;c.strokeStyle='rgba(10,25,45,.9)';c.lineJoin='round';c.strokeText(t,x,y);c.fillStyle=col||'#fff';c.fillText(t,x,y);}
function drawHero(){const M=window.META&&window.META.hero;if(!M||!heroImg.complete||!heroImg.naturalWidth)return;const mv=hero.moving;let key;
 if(hero.face==='up')key=mv?'runB'+(Math.floor(hero.walk*10)%8):'idle_up';else if(hero.face==='down')key=mv?'runF'+(Math.floor(hero.walk*10)%8):'idle_down';else key=mv?['walk1','walk2','walk3','walk4'][Math.floor(hero.walk*9)%4]:'idle_r';
 const r=M[key]||M.idle_down,hh=34*U,ww=hh*r[2]/r[3],[sx,sy]=worldToScr(hero.x,hero.y);
 c.save();c.fillStyle='rgba(15,35,55,.3)';c.beginPath();c.ellipse(sx,sy,9*U,3*U,0,0,7);c.fill();c.translate(sx,sy+2);if(hero.face==='left')c.scale(-1,1);c.imageSmoothingEnabled=true;c.drawImage(heroImg,r[0],r[1],r[2],r[3],-ww/2,-hh,ww,hh);c.restore();
 let nm='';try{nm=window.G.bridge.username()||'';}catch(e){}if(nm)txt(nm,sx,sy-hh-2,'#fff5d8',12);}
function overlay(){c.setTransform(dpr,0,0,dpr,0,0);
 if(data)for(let i=0;i<NP;i++){const p=data.plots[i];if(!p)continue;const r=plotRect(i),q=prog(p),[sx,sy]=worldToScr(r.x+r.w/2,r.y);if(q>=1)txt(p.sz&&p.sz.m!==1?p.sz.n+' x'+p.sz.m:'PANEN!',sx,sy+r.h*U-2,'#ffe066',10);else txt(fmt(ripeAt(p)-nowS()),sx,sy+r.h*U-2,'#fff',10);}
 let [bx,by]=worldToScr(STALL.x,STALL.y-52);txt('Toko Beni',bx,by,'#ffd88a',12);
 for(let i=pops.length-1;i>=0;i--){const p=pops[i];p.y-=.25;p.l-=.012;if(p.l<=0){pops.splice(i,1);continue;}c.globalAlpha=p.l;const[sx,sy]=worldToScr(p.x,p.y);txt(p.t,sx,sy,p.col,17);c.globalAlpha=1;}}
function frame(t){if(!on)return;const dt=Math.min(.05,(t-last)/1000||.016);last=t;tick+=dt;step(dt);
 const tx=hero.x-vw/2,ty=hero.y-vh/2-10;const cxm=vw>=WW?(WW-vw)/2:Math.max(0,Math.min(WW-vw,tx)),cym=vh>=WH?(WH-vh)/2:Math.max(0,Math.min(WH-vh,ty));camX+=(cxm-camX)*Math.min(1,dt*7);camY+=(cym-camY)*Math.min(1,dt*7);
 l.setTransform(1,0,0,1,0,0);water();l.setTransform(1,0,0,1,-Math.round(camX),-Math.round(camY));l.drawImage(gnd,0,0);drawPlots();layer(false);
 l.setTransform(1,0,0,1,0,0);blit();drawHero();
 l.clearRect(0,0,vw,vh);l.setTransform(1,0,0,1,-Math.round(camX),-Math.round(camY));layer(true);
 l.setTransform(1,0,0,1,0,0);if(D.biome==='salju'){for(const f of flakes){f[1]+=f[2];f[0]+=Math.sin(tick+f[3])*.15;if(f[1]>vh){f[1]=-2;f[0]=Math.random()*vw;}R(f[0],f[1],1,1,'#fff');}}
 blit();overlay();raf=requestAnimationFrame(frame);}
// ---------- gerak ----------
function allowed(x,y){if(!(inside(x,y,.93)||(x>290&&x<310&&y>=370&&y<446)))return false;for(const s of SOLID)if(x>s[0]&&x<s[0]+s[2]&&y>s[1]&&y<s[1]+s[3])return false;const P=D.pond,dx=(x-P[0])/42,dy=(y-P[1])/22;if(dx*dx+dy*dy<1)return false;return true;}
function move(dx,dy){const nx=hero.x+dx,ny=hero.y+dy;if(allowed(nx,ny)){hero.x=nx;hero.y=ny;return true;}if(allowed(nx,hero.y)){hero.x=nx;return true;}if(allowed(hero.x,ny)){hero.y=ny;return true;}return false;}
function step(dt){let vx=jv.x,vy=jv.y;const jm=Math.hypot(vx,vy);hero.moving=false;
 if(jm>.12){hero.go=null;const s=72*dt*Math.min(1,jm);move(vx/jm*s,vy/jm*s);hero.moving=true;if(Math.abs(vx)>Math.abs(vy))hero.face=vx>0?'right':'left';else hero.face=vy>0?'down':'up';}
 else if(hero.go){const dx=hero.go.x-hero.x,dy=hero.go.y-hero.y,d=Math.hypot(dx,dy);if(d<3){hero.go=null;const f=hero.after;hero.after=null;if(f)f();}else{const s=72*dt;if(!move(dx/d*s,dy/d*s)){hero.go=null;hero.after=null;}hero.moving=true;if(Math.abs(dx)>Math.abs(dy))hero.face=dx>0?'right':'left';else hero.face=dy>0?'down':'up';}}
 if(hero.moving)hero.walk+=dt;}
function walkTo(x,y,after){hero.go={x:Math.max(20,Math.min(WW-20,x)),y:Math.max(60,Math.min(WH-20,y))};hero.after=after||null;}
function plotAt(x,y){for(let i=0;i<NP;i++){const r=plotRect(i);if(x>=r.x&&x<=r.x+r.w&&y>=r.y&&y<=r.y+r.h)return i;}return -1;}
function tap(e){if($('homeSheet').style.display==='block')return;const x=e.clientX/U+Math.round(camX),y=e.clientY/U+Math.round(camY);const i=plotAt(x,y);
 if(i>=0){const r=plotRect(i);walkTo(r.x+r.w/2,r.y+r.h+6,()=>{hero.face='up';openPlot(i);});return;}
 if(x>STALL.x-30&&x<STALL.x+30&&y>STALL.y-52&&y<STALL.y+6){walkTo(STALL.x,STALL.y+14,()=>{hero.face='up';openBeni();});return;}
 walkTo(x,y);}
// ---------- sheet ----------
function closeSheet(){$('homeSheet').style.display='none';sheetPlot=-1;}
function sheet(h,html){$('homeSheet').innerHTML='<h3>'+h+'</h3>'+html;$('homeSheet').style.display='block';}
function pop(t,x,y,col){pops.push({t,x,y,l:1,col:col||'#ffe066'});}
function openPlot(i){sheetPlot=i;const p=data&&data.plots[i];
 if(!data){toast('Kebun belum dimuat');sheetPlot=-1;return;}
 if(!p){const rows=data.crops.map(k=>'<div class="hrow"><div><b>'+k.name+'</b><small>⏱ '+fmt(k.secs*1000)+' · panen 💎'+k.gem+' · EXP '+k.exp+'</small></div><button data-c="'+k.id+'">💎 '+k.seed+'</button></div>').join('');sheet('🌱 Tanam di petak '+(i+1),rows+'<button class="blue hclose">Batal</button>');
  document.querySelectorAll('#homeSheet [data-c]').forEach(b=>b.onclick=()=>plantIt(i,b.dataset.c));}
 else{const k=crop(p.crop),left=ripeAt(p)-nowS();
  if(left<=0){const mm=p.sz?p.sz.m:1;sheet('🌾 '+k.name+' siap!','<p>Ukuran: <b>'+(p.sz?p.sz.n:'Normal')+' x'+mm+'</b><br>Panen sekarang untuk 💎 '+Math.round(k.gem*mm)+'.</p><button id="hHar">Panen</button><button class="blue hclose">Tutup</button>');$('hHar').onclick=()=>harvest(i);}
  else sheet('🌿 '+k.name,'<p>Tumbuh '+Math.round(prog(p)*100)+'% · sisa '+fmt(left)+'</p>'+(p.watered?'<p>💧 Sudah disiram.</p>':'<button id="hWat">💧 Siram (waktu −25%)</button>')+'<button class="blue hclose">Tutup</button>');
  const w=$('hWat');if(w)w.onclick=()=>water_(i);}
 const cl=document.querySelector('#homeSheet .hclose');if(cl)cl.onclick=closeSheet;}
function openBeni(){if(!data){toast('Belum dimuat');return;}const b=data.beni||{items:[],magic:0};
 const rows=b.items.map(k=>'<div class="hrow"><div><b>'+k.name+'</b><small>'+k.desc+'</small></div><button data-b="'+k.id+'">💎 '+k.price+'</button></div>').join('');
 sheet('🛒 Toko Beni','<p style="margin:0 0 6px;font-size:13px">"Halo! Barang kebun terbaik ada di sini."'+(b.magic?'<br>🔮 Bibit Ajaib kamu: <b>'+b.magic+'</b>':'')+'</p>'+rows+'<button class="blue hclose">Tutup</button>');
 document.querySelectorAll('#homeSheet [data-b]').forEach(x=>x.onclick=()=>buyBeni(x.dataset.b));const cl=document.querySelector('#homeSheet .hclose');if(cl)cl.onclick=closeSheet;}
async function buyBeni(id){try{const r=await api('/garden/beni','POST',{id});keep(r);fx(r);closeSheet();toast('Berhasil dibeli!');pop(id==='pupuk'?'⚡':'🔮',STALL.x,STALL.y-50);}catch(e){toast(e.message);}}
async function plantIt(i,id){try{const r=await api('/garden/plant','POST',{plot:i,crop:id});keep(r);fx(r);closeSheet();const q=plotRect(i);pop('🌱',q.x+q.w/2,q.y);}catch(e){toast(e.message);}}
async function water_(i){try{const r=await api('/garden/water','POST',{plot:i});keep(r);closeSheet();const q=plotRect(i);pop('💧',q.x+q.w/2,q.y,'#7fd0ff');}catch(e){toast(e.message);}}
async function harvest(i){try{const r=await api('/garden/harvest','POST',i==null?{all:true}:{plot:i});keep(r);fx(r);closeSheet();toast('Panen '+r.harvested+' tanaman: +'+r.gems+' 💎');if(i!=null){const q=plotRect(i);pop('+'+r.gems+' 💎',q.x+q.w/2,q.y);}}catch(e){toast(e.message);}}
function keep(r){if(r&&r.plots){data.plots=r.plots;data.now=r.now;data._t0=Date.now();if(r.beni)data.beni=r.beni;}}
async function load(){try{const r=await api('/garden');data=r;data._t0=Date.now();fx(r);}catch(e){toast(e.message||'Kebun belum bisa dimuat');}}
function joy(){const j=$('homeJoy'),k=$('homeKnob');let id=-1;const RR=46;
 const mv=e=>{const r=j.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;let dx=e.clientX-cx,dy=e.clientY-cy;const d=Math.hypot(dx,dy);if(d>RR){dx=dx/d*RR;dy=dy/d*RR;}k.style.transform='translate('+dx+'px,'+dy+'px)';jv.x=dx/RR;jv.y=dy/RR;};
 j.addEventListener('pointerdown',e=>{id=e.pointerId;try{j.setPointerCapture(id);}catch(x){}mv(e);e.preventDefault();});j.addEventListener('pointermove',e=>{if(e.pointerId===id)mv(e);});
 const up=e=>{if(e.pointerId===id){id=-1;jv.x=jv.y=0;k.style.transform='translate(0,0)';}};j.addEventListener('pointerup',up);j.addEventListener('pointercancel',up);}
let inited=false;
async function open(){buildDeco();buildGround();buildObjs();
 if(!inited){inited=true;cv=$('homeCv');c=cv.getContext('2d');lo=document.createElement('canvas');cv.addEventListener('pointerdown',tap);addEventListener('resize',resize);$('homeBack').onclick=close;$('homeAll').onclick=()=>harvest(null);$('homeBeni').onclick=()=>{walkTo(STALL.x,STALL.y+14,()=>{hero.face='up';openBeni();});};joy();}
 try{window.G.screen('homeScr');}catch(e){}on=true;resize();hero.x=300;hero.y=222;hero.go=null;hero.face='down';jv.x=jv.y=0;closeSheet();camX=Math.max(0,hero.x-vw/2);camY=Math.max(0,hero.y-vh/2);
 cancelAnimationFrame(raf);last=performance.now();raf=requestAnimationFrame(frame);await load();clearInterval(sync);sync=setInterval(()=>{if(on)load();},60000);}
function close(){on=false;cancelAnimationFrame(raf);clearInterval(sync);closeSheet();jv.x=jv.y=0;try{window.G.screen('game');}catch(e){}}
window.HOME={open,close,biome:()=>D&&D.biome};
})();
