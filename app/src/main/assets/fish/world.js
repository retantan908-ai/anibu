'use strict';

function bubble(c,x,y,b){const age=(Date.now()-b.at)/1000,life=b.emo?4.5:6.5;if(age>life)return;const a=age>life-.8?Math.max(0,(life-age)/.8):1;c.save();c.globalAlpha=a;c.textAlign='center';
 if(b.emo){const f=age<.25?.6+age*1.6:1;c.font=Math.round(38*f)+'px system-ui';c.fillText(b.text,x,y-6-Math.min(age,1)*8);c.restore();return;}
 c.font='bold 13px system-ui';const words=String(b.text).split(/\s+/),lines=[];let cur='';for(const w of words){if((cur+' '+w).trim().length>20&&cur){lines.push(cur);cur=w;}else cur=(cur+' '+w).trim();}if(cur)lines.push(cur);const L=lines.slice(0,3);if(lines.length>3)L[2]=L[2].slice(0,17)+'…';
 let w=0;for(const l of L)w=Math.max(w,c.measureText(l).width);w+=20;const h=L.length*16+12,bx=x-w/2,by=y-h-8;
 c.fillStyle='#ffffff';c.strokeStyle='#2b4a6b';c.lineWidth=2.5;c.beginPath();const r=10;c.moveTo(bx+r,by);c.arcTo(bx+w,by,bx+w,by+h,r);c.arcTo(bx+w,by+h,bx,by+h,r);c.arcTo(bx,by+h,bx,by,r);c.arcTo(bx,by,bx+w,by,r);c.closePath();c.fill();c.stroke();
 c.beginPath();c.moveTo(x-6,by+h-1);c.lineTo(x,by+h+8);c.lineTo(x+6,by+h-1);c.fillStyle='#fff';c.fill();c.fillStyle='#17344e';L.forEach((l,i)=>c.fillText(l,x,by+17+i*16));c.restore();}
// NexaFish world: tile map, rivers/ponds, bridges, objects and animals drawn from world.png (the supplied sprite sheet).
(function(){
const R={"board":[34,21,194,207],"shop":[271,14,182,218],"cave":[486,14,295,230],"dock":[803,44,222,203],"bridge":[1035,35,252,214],"portal":[1311,32,210,204],"sign":[30,276,132,137],"lamp":[219,280,48,133],"banner":[560,273,79,140],"ropefence":[312,305,216,93],"chest":[710,304,115,102],"crate":[872,325,95,73],"barrel":[1012,308,94,105],"tub":[1150,335,92,78],"lanternpost":[1286,292,87,121],"rocks":[1425,325,91,73],"oak":[24,427,203,210],"pine":[258,427,141,201],"pine2":[435,428,141,200],"round":[604,451,154,174],"apple":[788,478,132,146],"bush":[948,505,106,101],"flower":[1080,531,66,70],"grass":[1173,520,78,77],"pebbles":[1277,540,79,57],"bigrock":[1379,496,144,112],"pond":[11,665,272,139],"sand":[330,677,84,102],"grassT":[465,680,95,95],"shore":[596,663,139,136],"dirt":[775,677,59,108],"plank":[892,678,55,100],"stone":[1002,678,91,99],"ropepost":[1130,674,108,105],"fence":[1268,676,126,103],"pawsign":[1424,663,91,119],"portalglow":[23,821,192,169],"duck":[253,863,92,94],"chicken":[402,857,95,97],"flower2":[534,875,71,76],"tuna":[634,880,103,62],"crab":[766,873,107,77],"snail":[905,876,85,69],"turtle":[1020,874,103,73],"clown":[1146,881,94,59],"cattail":[1275,820,93,154],"banner2":[1416,804,100,173]};
const T=64,W=4800,H=3840,GW=W/T,GH=H/T,SPAWN={x:2400,y:1960};
const img=new Image();img.src='world.png';
const atlasP=new Image();atlasP.src='sprites.png';
function rng(seed){return function(){seed|=0;seed=seed+0x6D2B79F5|0;let t=Math.imul(seed^seed>>>15,1|seed);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}
const riverA=x=>1500+Math.sin(x*.0019)*140+Math.sin(x*.0053)*50,HWA=125;
const riverB=y=>3350+Math.sin(y*.0021)*120+Math.sin(y*.006)*40,HWB=105;
const riverC=y=>1300+Math.sin(y*.003)*70,HWC=85;
const ponds=[[1850,2420,230,150],[1250,3000,330,200],[800,720,260,170],[4000,3150,300,190],[2500,3350,250,150],[3950,820,230,150]];
const bridges=[
 {x:2400-90,y:riverA(2400)-HWA-34,w:180,h:2*HWA+68,v:true},
 {x:riverB(1900)-HWB-34,y:1900-80,w:2*HWB+68,h:160,v:false},
 {x:riverC(1900)-HWC-34,y:1900-80,w:2*HWC+68,h:160,v:false}];
const inRect=(b,x,y)=>x>=b.x&&x<=b.x+b.w&&y>=b.y&&y<=b.y+b.h;
function waterRaw(x,y){
 if(x<150||y<150||x>W-150||y>H-150)return true;
 const a=riverA(x);
 if(Math.abs(y-a)<HWA)return true;
 if(y>a&&Math.abs(x-riverB(y))<HWB)return true;
 if(y>a&&y<2800&&Math.abs(x-riverC(y))<HWC)return true;
 for(const p of ponds){const dx=(x-p[0])/p[2],dy=(y-p[1])/p[3];if(dx*dx+dy*dy<1)return true;}
 return false;}
function isWater(x,y){if(!waterRaw(x,y))return false;for(const b of bridges)if(inRect(b,x,y))return false;return true;}
// ---- tile grid: 0 grass, 1 water, 2 plaza stone, 3 dirt path, 4 sand, 5 bridge planks
const grid=new Uint8Array(GW*GH);
const onPath=(x,y)=>(Math.abs(x-2400)<56&&y>900&&y<H-180)||(Math.abs(y-1900)<56&&x>260&&x<W-260);
const inPlaza=(x,y)=>{const dx=(x-SPAWN.x)/330,dy=(y-SPAWN.y)/250;return dx*dx+dy*dy<1;};
for(let ty=0;ty<GH;ty++)for(let tx=0;tx<GW;tx++){
 const x=tx*T+T/2,y=ty*T+T/2;let t=0;
 let br=false;for(const b of bridges)if(inRect(b,x,y))br=true;
 if(br)t=5;else if(waterRaw(x,y))t=1;else if(inPlaza(x,y))t=2;else if(onPath(x,y))t=3;
 grid[ty*GW+tx]=t;}
const tt=(tx,ty)=>(tx<0||ty<0||tx>=GW||ty>=GH)?1:grid[ty*GW+tx];
for(let ty=0;ty<GH;ty++)for(let tx=0;tx<GW;tx++){ // beach next to water
 if(grid[ty*GW+tx]!==0)continue;
 let near=false;for(let dy=-1;dy<=1;dy++)for(let dx=-1;dx<=1;dx++)if(tt(tx+dx,ty+dy)===1)near=true;
 if(near)grid[ty*GW+tx]=4;}
// ---- objects
const KIND={oak:{h:150},pine:{h:165,c:1},pine2:{h:165,c:1},round:{h:135},apple:{h:135},bush:{h:42},flower:{h:34},flower2:{h:34},grass:{h:34},rocks:{h:44,c:1},pebbles:{h:28},bigrock:{h:80,c:1},cattail:{h:70},
 shop:{h:175,rect:[-62,-26,124,30]},board:{h:130,rect:[-52,-22,104,26]},cave:{h:230,rect:[-120,-60,240,64]},portal:{h:170,rect:[-60,-30,120,34]},sign:{h:72,c:1},lamp:{h:96,c:1},banner:{h:96,c:1},banner2:{h:96,c:1},
 chest:{h:56,c:1},crate:{h:50,c:1},barrel:{h:60,c:1},tub:{h:48,c:1},lanternpost:{h:100,c:1},ropepost:{h:80}};
const objs=[],solids=[];
function put(kind,x,y,extra){const r=R[kind],k=KIND[kind],o=Object.assign({kind,x,y,h:k.h,w:k.h*r[2]/r[3]},extra||{});objs.push(o);
 if(k.rect)solids.push({t:'r',x:x+k.rect[0],y:y+k.rect[1],w:k.rect[2],h:k.rect[3]});
 else if(k.c)solids.push({t:'c',x,y:y-4,r:kind.startsWith('pine')?15:(kind==='rocks'||kind==='bigrock')?o.w*.3:11});
 else if(kind==='oak'||kind==='round'||kind==='apple')solids.push({t:'c',x,y:y-4,r:15});
 return o;}
put('shop',2830,1790);put('board',1990,1800);put('sign',2490,2170);put('sign',2300,1560);
[[2110,1700],[2690,1700],[2110,2130],[2690,2130]].forEach(p=>put('lamp',p[0],p[1]));
put('chest',2930,1880);put('barrel',2990,1850);put('crate',3030,1895);put('tub',1930,1880);
put('banner',2260,1700);put('banner2',2540,1700);
put('cave',1950,880);put('portal',3000,760);put('lanternpost',2330,1250);put('lanternpost',2470,1250);
const free=(x,y)=>{const tx=Math.floor(x/T),ty=Math.floor(y/T);if(tt(tx,ty)!==0)return false;
 for(let dy=-1;dy<=1;dy++)for(let dx=-1;dx<=1;dx++)if(tt(tx+dx,ty+dy)!==0)return false;
 if(inPlaza(x,y)||Math.abs(x-2400)<110||Math.abs(y-1900)<110)return false;
 for(const o of objs)if(o.kind==='shop'||o.kind==='cave'||o.kind==='portal'||o.kind==='board'){if(Math.abs(o.x-x)<130&&Math.abs(o.y-y)<110)return false;}
 return true;};
const rnd=rng(20241214);
const trees=['oak','pine','pine2','round','apple','pine','oak'];
for(let i=0;i<5200&&objs.length<700;i++){
 const x=200+rnd()*(W-400),y=200+rnd()*(H-400);
 if(!free(x,y))continue;
 const n=Math.sin(x*.0043)+Math.sin(y*.0051)+Math.sin((x+y)*.0027);
 const r=rnd();
 if(r<.30&&n>-.5)put(trees[Math.floor(rnd()*trees.length)],x,y);
 else if(r<.42)put('bush',x,y);
 else if(r<.56)put(rnd()<.5?'flower':'flower2',x,y);
 else if(r<.72)put('grass',x,y);
 else if(r<.78)put(rnd()<.5?'rocks':'pebbles',x,y);
 else if(r<.80)put('bigrock',x,y);}
for(let ty=0;ty<GH;ty++)for(let tx=0;tx<GW;tx++){ // reeds on the beach
 if(grid[ty*GW+tx]!==4||rnd()>.07)continue;let w=false;
 for(let dy=-1;dy<=1;dy++)for(let dx=-1;dx<=1;dx++)if(tt(tx+dx,ty+dy)===1)w=true;
 if(w)put('cattail',tx*T+T/2+(rnd()-.5)*30,ty*T+T*.8);}
// spatial hash for collisions
const CELL=256,hash=new Map();
solids.forEach(s=>{const x0=s.t==='c'?s.x-s.r:s.x,x1=s.t==='c'?s.x+s.r:s.x+s.w,y0=s.t==='c'?s.y-s.r:s.y,y1=s.t==='c'?s.y+s.r:s.y+s.h;
 for(let cy=Math.floor(y0/CELL);cy<=Math.floor(y1/CELL);cy++)for(let cx=Math.floor(x0/CELL);cx<=Math.floor(x1/CELL);cx++){const k=cx+','+cy;(hash.get(k)||hash.set(k,[]).get(k)).push(s);}});
function hitSolid(x,y,pr){const list=hash.get(Math.floor(x/CELL)+','+Math.floor(y/CELL));if(!list)return false;
 for(const s of list){if(s.t==='c'){const dx=x-s.x,dy=y-s.y;if(dx*dx+dy*dy<(s.r+pr)*(s.r+pr))return true;}
 else{const cx=Math.max(s.x,Math.min(x,s.x+s.w)),cy=Math.max(s.y,Math.min(y,s.y+s.h));const dx=x-cx,dy=y-cy;if(dx*dx+dy*dy<pr*pr)return true;}}return false;}
function blocked(x,y){if(x<170||y<170||x>W-170||y>H-170)return true;
 if(isWater(x-12,y)||isWater(x+12,y)||isWater(x,y-8)||isWater(x,y+8))return true;
 return hitSolid(x,y,12);}
function tryMove(x,y,dx,dy){let nx=x+dx,ny=y;if(blocked(nx,ny))nx=x;ny=y+dy;if(blocked(nx,ny))ny=y;return{x:nx,y:ny};}
function waterAhead(x,y,facing){const d={up:[0,-1],down:[0,1],left:[-1,0],right:[1,0]}[facing]||[0,1];
 for(let s=40;s<=210;s+=10){const px=x+d[0]*s,py=y+d[1]*s;if(isWater(px,py))return{x:px,y:py};}return null;}
// ---- animals
const animals=[];
(function(){const r=rng(77);
 for(let i=0;i<14;i++){const p=ponds[i%ponds.length];animals.push({k:'duck',x:p[0]+(r()-.5)*p[2],y:p[1]+(r()-.5)*p[3],tx:0,ty:0,t:0,f:1});}
 for(let i=0;i<8;i++){const x=2400+(r()-.5)*1100,y=2300+(r()-.5)*400;animals.push({k:'duck',x:riverA(x)+(r()-.5)*120,y:0,tx:0,ty:0,t:0,f:1,river:1,rx:x});}
 for(let i=0;i<10;i++)animals.push({k:'chicken',x:2400+(r()-.5)*900,y:2250+(r()-.5)*500,tx:0,ty:0,t:0,f:1});})();
animals.forEach(a=>{if(a.river){a.x=a.rx;a.y=riverA(a.x)+(Math.random()-.5)*160;}});
function stepAnimals(dt){for(const a of animals){a.t-=dt;
 if(a.t<=0){a.t=2+Math.random()*4;const ang=Math.random()*6.283,d=40+Math.random()*110;a.tx=a.x+Math.cos(ang)*d;a.ty=a.y+Math.sin(ang)*d;
  const ok=a.k==='duck'?isWater(a.tx,a.ty):(!isWater(a.tx,a.ty)&&!blocked(a.tx,a.ty));if(!ok){a.tx=a.x;a.ty=a.y;}}
 const dx=a.tx-a.x,dy=a.ty-a.y,l=Math.hypot(dx,dy);if(l>3){const sp=(a.k==='duck'?22:30)*dt,nx=a.x+dx/l*sp,ny=a.y+dy/l*sp;const ok=a.k==='duck'?isWater(nx,ny):!blocked(nx,ny);if(ok){a.x=nx;a.y=ny;if(Math.abs(dx)>2)a.f=dx<0?-1:1;}else a.t=0;}}}
// ---- baked terrain (smooth water/shore/grass, no tiles)
const TR=createTerrain({W,H,S:.4,riverA,riverB,riverC,HWA,HWB,HWC,ponds,spawn:SPAWN});
let trDone=false,wCv=null,lCv=null,shim=null;
function finishTerrain(){
 const mk=a=>{const cv=document.createElement('canvas');cv.width=TR.LW;cv.height=TR.LH;cv.getContext('2d').putImageData(new ImageData(a,TR.LW,TR.LH),0,0);return cv;};
 wCv=mk(TR.water);lCv=mk(TR.land);TR.release();
 const cv=document.createElement('canvas');cv.width=cv.height=256;const g=cv.getContext('2d'),id=g.createImageData(256,256),k=6.2832/256;
 for(let y=0;y<256;y++)for(let x=0;x<256;x++){const a=Math.sin(x*k*3+Math.sin(y*k*2)*1.6)*Math.sin(y*k*3+Math.sin(x*k*2)*1.6),v=Math.max(0,(a-.5)/.5),o=(y*256+x)*4;id.data[o]=255;id.data[o+1]=255;id.data[o+2]=255;id.data[o+3]=v*190;}
 g.putImageData(id,0,0);shim=cv;trDone=true;}
function drawTerrain(c,x0,y0,VW,VH,tick){
 const S=TR.S;let sx=x0*S,sy=y0*S,sw=VW*S,sh=VH*S,dx=x0,dy=y0,dw=VW,dh=VH;
 if(sx<0){const cut=-sx;sx=0;sw-=cut;dx+=cut/S;dw-=cut/S;}if(sy<0){const cut=-sy;sy=0;sh-=cut;dy+=cut/S;dh-=cut/S;}
 if(sx+sw>TR.LW){const cut=sx+sw-TR.LW;sw-=cut;dw-=cut/S;}if(sy+sh>TR.LH){const cut=sy+sh-TR.LH;sh-=cut;dh-=cut/S;}
 if(sw<=0||sh<=0)return;
 c.drawImage(wCv,sx,sy,sw,sh,dx,dy,dw,dh);
 c.save();c.beginPath();c.rect(dx,dy,dw,dh);c.clip();c.globalCompositeOperation='screen';
 const pat=c.createPattern(shim,'repeat');c.fillStyle=pat;
 const layer=(sc,ox,oy,al)=>{c.save();c.globalAlpha=al;c.translate(ox,oy);c.scale(sc,sc);c.fillRect((dx-ox)/sc,(dy-oy)/sc,dw/sc,dh/sc);c.restore();};
 layer(1.6,tick*22,tick*11,.34);layer(2.4,-tick*15,tick*19,.22);
 c.restore();
 c.drawImage(lCv,sx,sy,sw,sh,dx,dy,dw,dh);}
// ---- rendering
const sprite=(c,k,x,y,w,h,flip)=>{const r=R[k];if(flip){c.save();c.translate(x,0);c.scale(-1,1);c.drawImage(img,r[0],r[1],r[2],r[3],-w/2,y-h,w,h);c.restore();}else c.drawImage(img,r[0],r[1],r[2],r[3],x-w/2,y-h,w,h);};
const lastPos=new Map();
function render(c,VW,VH,cam,tick,o){
 if(!img.complete||!img.naturalWidth){c.fillStyle='#78ad5c';c.fillRect(0,0,VW,VH);return;}
 stepAnimals(.016);
 const x0=Math.round(cam.x-VW/2),y0=Math.round(cam.y-VH/2);
 c.fillStyle='#2d86c4';c.fillRect(0,0,VW,VH);
 c.save();c.translate(-x0,-y0);c.imageSmoothingEnabled=true;c.imageSmoothingQuality='high';
 if(!trDone&&TR.bake(9))finishTerrain();
 if(trDone)drawTerrain(c,x0,y0,VW,VH,tick);else{c.fillStyle='#6aa84f';c.fillRect(x0,y0,VW,VH);}
 // wooden bridges (only the planks are tiles) with a soft shadow on the water
 for(const b of bridges){if(b.x+b.w<x0||b.x>x0+VW||b.y+b.h<y0||b.y>y0+VH)continue;c.fillStyle='rgba(0,40,70,.22)';c.fillRect(b.x+8,b.y+12,b.w,b.h);}
 const tx0=Math.max(0,Math.floor(x0/T)),ty0=Math.max(0,Math.floor(y0/T)),tx1=Math.min(GW-1,Math.floor((x0+VW)/T)),ty1=Math.min(GH-1,Math.floor((y0+VH)/T));
 for(let ty=ty0;ty<=ty1;ty++)for(let tx=tx0;tx<=tx1;tx++){
  if(grid[ty*GW+tx]!==5)continue;const r=R.plank;c.drawImage(img,r[0],r[1],r[2],r[3],tx*T,ty*T,T+1,T+1);}
 // bridge rails
 for(const b of bridges){if(b.x+b.w<x0||b.x>x0+VW||b.y+b.h<y0||b.y>y0+VH)continue;
  const pts=b.v?[[b.x+6,b.y+10],[b.x+b.w-6,b.y+10],[b.x+6,b.y+b.h-6],[b.x+b.w-6,b.y+b.h-6]]:[[b.x+10,b.y+4],[b.x+b.w-10,b.y+4],[b.x+10,b.y+b.h+4],[b.x+b.w-10,b.y+b.h+4]];
  pts.forEach(p=>sprite(c,'ropepost',p[0],p[1]+20,34,40));}
 // y-sorted drawables
 const list=[];const m=140;
 for(const ob of objs)if(ob.x>x0-m&&ob.x<x0+VW+m&&ob.y>y0-40&&ob.y<y0+VH+ob.h+m)list.push({y:ob.y,f:()=>{sprite(c,ob.kind,ob.x,ob.y,ob.w,ob.h);}});
 for(const a of animals)if(a.x>x0-60&&a.x<x0+VW+60&&a.y>y0-60&&a.y<y0+VH+60)list.push({y:a.y,f:()=>{const bob=a.k==='duck'?Math.sin(tick*3+a.x)*1.5:0;
  if(a.k==='duck'){c.fillStyle='rgba(255,255,255,.35)';c.beginPath();c.ellipse(a.x,a.y,20,7,0,0,6.3);c.fill();}
  sprite(c,a.k,a.x,a.y+bob,a.k==='duck'?40:38,a.k==='duck'?40:38,a.f>0);}});
 const heroImg=o.player.hero,HM=(window.META||{}).hero||{},SC=(window.META&&window.META.sc)||.62;
 const frameOf=(face,moving,pose)=>{if(pose==='hold'||pose==='cheer')return 'up'+(moving||pose==='cheer'?Math.floor(tick*8)%8:0);if(['cast','rod','sit','sleep'].includes(pose))return pose;if(face==='up')return moving?'runB'+(Math.floor(tick*12)%8):'idle_up';if(face==='down')return moving?'runF'+(Math.floor(tick*12)%8):'idle_down';return moving?['walk1','walk2','walk3','walk4'][Math.floor(tick*9)%4]:'idle_r';};
 const person=(px,py,name,face,moving,isMe,pose,q,uid)=>({y:py,f:()=>{
  const k=frameOf(face,moving,pose),r=HM[k];
  c.fillStyle='rgba(0,0,0,.28)';c.beginPath();c.ellipse(px,py+2,(r?r[2]*SC*.36:20),7,0,0,6.3);c.fill();
  const bob=moving&&(face==='up'||face==='down')?Math.abs(Math.sin(tick*11))*-4:0;
  if(heroImg&&heroImg.complete&&heroImg.naturalWidth&&r){c.save();c.translate(px,py+3+bob);if(face==='left')c.scale(-1,1);c.drawImage(heroImg,r[0],r[1],r[2],r[3],-r[2]*SC/2,-r[3]*SC,r[2]*SC,r[3]*SC);c.restore();}
  if(pose==='rod'&&o.player.rodDraw)o.player.rodDraw(c,px,py,face==='left',isMe?o.player.rod:(q&&q.rod));
  if(q&&q.held&&o.player.heldDraw)o.player.heldDraw(c,px,py,tick,q.held);
  const top=(r?r[3]*SC:110)+14;
  c.font='bold 12px system-ui';c.textAlign='center';c.lineWidth=4;c.strokeStyle='#17344e';c.strokeText(name,px,py-top);c.fillStyle=isMe?'#fff5d8':'#dff3ff';c.fillText(name,px,py-top);
  const bb=o.bubbles&&o.bubbles[String(uid)];if(bb)bubble(c,px,py-top-18,bb);}});
 const _sm=World._sm||(World._sm=new Map());
 for(const q of (o.others||[])){const px=q.x*W,py=q.y*H;
  let sm=_sm.get(q.uid);if(!sm){sm={x:px,y:py,face:q.face||'down'};_sm.set(q.uid,sm);}
  const dx=px-sm.x,dy=py-sm.y,dist=Math.hypot(dx,dy);if(dist>600){sm.x=px;sm.y=py;}else{sm.x+=dx*.14;sm.y+=dy*.14;}
  const moving=dist>2.5;if(moving)sm.face=Math.abs(dx)>Math.abs(dy)?(dx<0?'left':'right'):(dy<0?'up':'down');else if(q.face)sm.face=q.face;
  if(sm.x<x0-120||sm.x>x0+VW+120||sm.y<y0-160||sm.y>y0+VH+120)continue;
  const pz=q.pose||'';list.push(person(sm.x,sm.y,q.name||'Pemancing',sm.face,moving&&!pz,false,pz,q,q.uid));}
 const me=o.player;list.push(person(me.x,me.y,me.name,me.facing,me.moving,true,me.pose,null,me.uid));
 list.sort((a,b)=>a.y-b.y);list.forEach(d=>d.f());
 for(const q of (o.others||[])){if(q.pose==='rod'&&q.bob){const sm=_sm.get(q.uid);if(!sm)continue;const tp=me.rodTip?me.rodTip(sm.x,sm.y,sm.face==='left'):{x:sm.x,y:sm.y-70},bb=Math.sin(tick*2.4+q.x*9)*1.5;
  c.strokeStyle='#f3e7bb';c.lineWidth=1.5;c.beginPath();c.moveTo(tp.x,tp.y);c.quadraticCurveTo((tp.x+q.bob.x)/2,Math.min(tp.y,q.bob.y)-40,q.bob.x,q.bob.y+bb);c.stroke();
  c.fillStyle='#fff';c.beginPath();c.arc(q.bob.x,q.bob.y+bb-2,4,0,6.3);c.fill();c.fillStyle='#ff4a5e';c.beginPath();c.arc(q.bob.x,q.bob.y+bb-3,4,Math.PI,6.3);c.fill();}}
 // fishing line + bobber (drawn above everything)
 if(me.cast&&me.bobber){const hx=me.bobber.x,hy=me.bobber.y,bob=me.bite?Math.sin(tick*30)*3:Math.sin(tick*2.4)*1.5;
  c.strokeStyle='#f3e7bb';c.lineWidth=1.5;c.beginPath();{const tp=me.rodTip?me.rodTip(me.x,me.y,me.facing==='left'):{x:me.x,y:me.y-70};c.moveTo(tp.x,tp.y);}c.quadraticCurveTo((me.x+hx)/2,Math.min(me.y,hy)-50,hx,hy+bob);c.stroke();
  c.strokeStyle='rgba(255,255,255,.7)';c.lineWidth=2;c.beginPath();c.ellipse(hx,hy+4,12+(tick*20%10),5+(tick*10%5),0,0,6.3);c.stroke();
  c.fillStyle='#fff';c.beginPath();c.arc(hx,hy+bob-2,5,0,6.3);c.fill();c.fillStyle='#ff4a5e';c.beginPath();c.arc(hx,hy+bob-4,5,Math.PI,6.3);c.fill();}
 if(me.held&&me.heldDraw)me.heldDraw(c,me.x,me.y,tick);
 c.restore();
 // evening tint is not used; keep colours bright
}
window.World={W,H,T,SPAWN,render,tryMove,waterAhead,isWater,blocked,shop:{x:2830,y:1830},px:n=>({x:n.x*W,y:n.y*H})};
})();
