'use strict';
// NexaFish: Pulau Rumah. A private island with a house and a garden beside it. Plants grow in real time (server-side clock).
(function(){
const $=id=>document.getElementById(id);
const LW=720,LH=1040; // logical size, scaled to fit
const GX=392,GY=372,PS=76,PG=10; // garden grid origin, plot size, gap
const plotRect=i=>({x:GX+(i%3)*(PS+PG),y:GY+Math.floor(i/3)*(PS+PG),w:PS,h:PS});
const heroImg=new Image();heroImg.src='hero.png';
let cv,c,sc=1,offX=0,offY=0,on=false,raf=0,tick=0,data=null,sheetPlot=-1,sync=0;
const hero={x:300,y:640,tx:300,ty:640,face:'down',walk:0,go:null};
const clouds=[{x:80,y:120,s:1},{x:480,y:220,s:1.3},{x:260,y:880,s:.9}];
const pops=[];
const CROPCOL={wortel:'#f08a24',tomat:'#e0392f',bunga:'#f6c721',jagung:'#f2cf3a',semangka:'#3f9e4a',labu:'#e8731a'};
const api=(p,m,b)=>window.G.api(p,m,b);
const toast=m=>window.G.toast(m);
function fx(r){if(r&&r.fx){try{FX.syncFx(r.fx);}catch(e){}$('hGems').textContent=r.fx.gems||0;}}
function crop(id){return data&&data.crops.find(x=>x.id===id);}
function ripeAt(p){const k=crop(p.crop);return p.at+k.secs*1000*(p.watered?.75:1);}
function nowS(){return Date.now()+(data?data.now-data._t0:0);}
function prog(p){const t=nowS(),r=ripeAt(p);return Math.max(0,Math.min(1,(t-p.at)/(r-p.at)));}
function fmt(ms){const s=Math.max(0,Math.ceil(ms/1000)),h=Math.floor(s/3600),m=Math.floor(s/60)%60;return h>0?h+'j '+String(m).padStart(2,'0')+'m':m+':'+String(s%60).padStart(2,'0');}
// each user gets a different island, generated from the account id
let deco=null;
function mk(seed){let a=seed|0;return()=>{a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}
function buildDeco(){let id='guest';try{id=String(window.G.bridge.uid()||'guest');}catch(e){}let h=2166136261;for(let i=0;i<id.length;i++){h^=id.charCodeAt(i);h=Math.imul(h,16777619);}const r=mk(h),pick=a=>a[Math.floor(r()*a.length)];
 const d={roof:pick([['#e0614d','#b8402f','#8f2e22'],['#4f7fd6','#35589e','#263f75'],['#6b4aa8','#503782','#3a2761'],['#2f9b6b','#23744f','#195538'],['#e0a13a','#b87d22','#8a5a14'],['#444b5e','#323847','#232734']]),
  wall:pick([['#fff0d2','#e8cd9b'],['#f3f6fa','#cfd8e3'],['#ffe3e3','#eab5b5'],['#e6f5d8','#b8d79b']]),
  grass:pick([['#86cf5e','#62b546'],['#7ccf72','#55a85a'],['#9bd35a','#73b043'],['#6fcf9a','#43a876']]),
  sand:pick(['#f0dfa6','#f5e6bd','#ecd29a','#f2e2c4']),rx:318+Math.round(r()*24),ry:400+Math.round(r()*30),pondX:r()<.5?500:170,pondY:850+Math.round(r()*50),
  boat:pick(['#d9523f','#3f7fd9','#e0b030','#8a4fd0']),palms:[],bushes:[],flowers:[],extra:pick(['well','cairn','tent','none']),extraX:0};
 const spots=[[110,420],[620,360],[150,760],[590,800],[90,560],[640,560],[190,300],[560,250],[120,880],[640,700],[330,200],[430,150]];
 for(let i=spots.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[spots[i],spots[j]]=[spots[j],spots[i]];}
 const np=3+Math.floor(r()*4);for(let i=0;i<np;i++)d.palms.push([spots[i][0]+Math.round((r()-.5)*30),spots[i][1]+Math.round((r()-.5)*30),.85+r()*.3]);
 const nb=2+Math.floor(r()*4);for(let i=0;i<nb;i++)d.bushes.push([spots[np+i][0],spots[np+i][1]+30,.9+r()*.4,pick(['#3e9a45','#46a84c','#2f8a3e','#5aa83e'])]);
 const cols=['#ff7aa8','#ffd54a','#fff','#c77dff','#ff9a5a','#7ad3ff'],nf=6+Math.floor(r()*8);
 for(let i=0;i<nf;i++){let x,y,t=0;do{x=70+r()*580;y=230+r()*640;t++;}while(t<20&&((x>160&&x<340&&y>360&&y<570)||(x>370&&x<650&&y>340&&y<650)||(x>270&&x<340&&y>600)));d.flowers.push([Math.round(x),Math.round(y),pick(cols)]);}
 deco=d;}
async function load(){try{const r=await api('/garden');data=r;data._t0=Date.now();fx(r);}catch(e){toast(e.message||'Kebun belum bisa dimuat');}}
function resize(){if(!cv)return;const w=innerWidth,h=innerHeight,dpr=Math.min(devicePixelRatio||1,2);cv.width=w*dpr;cv.height=h*dpr;cv.style.width=w+'px';cv.style.height=h+'px';sc=Math.min(w/LW,h/LH);offX=(w-LW*sc)/2;offY=(h-LH*sc)/2;c.setTransform(dpr,0,0,dpr,0,0);}
function rr(x,y,w,h,r){c.beginPath();c.moveTo(x+r,y);c.arcTo(x+w,y,x+w,y+h,r);c.arcTo(x+w,y+h,x,y+h,r);c.arcTo(x,y+h,x,y,r);c.arcTo(x,y,x+w,y,r);c.closePath();}
function palm(x,y,s){c.save();c.translate(x,y);c.fillStyle='#00000026';c.beginPath();c.ellipse(0,2,26*s,8*s,0,0,7);c.fill();c.strokeStyle='#8a5a2b';c.lineWidth=10*s;c.lineCap='round';const sw=Math.sin(tick*1.3+x)*4*s;c.beginPath();c.moveTo(0,0);c.quadraticCurveTo(10*s,-50*s,sw,-96*s);c.stroke();
 c.fillStyle='#2f9b45';for(let i=0;i<6;i++){const a=i/6*6.283+Math.sin(tick+i)*.05;c.save();c.translate(sw,-96*s);c.rotate(a);c.beginPath();c.ellipse(34*s,0,38*s,9*s,0,0,7);c.fill();c.restore();}
 c.fillStyle='#6b4423';c.beginPath();c.arc(sw-5*s,-92*s,6*s,0,7);c.arc(sw+6*s,-90*s,6*s,0,7);c.fill();c.restore();}
function bush(x,y,s,col){c.fillStyle='#00000022';c.beginPath();c.ellipse(x,y+4,22*s,7*s,0,0,7);c.fill();c.fillStyle=col||'#3e9a45';c.beginPath();c.arc(x-12*s,y-8*s,15*s,0,7);c.arc(x+10*s,y-10*s,17*s,0,7);c.arc(x,y-20*s,14*s,0,7);c.fill();}
function flower(x,y,col){c.strokeStyle='#3a8a3a';c.lineWidth=2;c.beginPath();c.moveTo(x,y);c.lineTo(x,y-12);c.stroke();c.fillStyle=col;for(let i=0;i<5;i++){c.beginPath();c.arc(x+Math.cos(i*1.256)*4,y-14+Math.sin(i*1.256)*4,3,0,7);c.fill();}c.fillStyle='#fff3a0';c.beginPath();c.arc(x,y-14,2.5,0,7);c.fill();}
function house(x,y,D){ // base-center bottom
 c.fillStyle='#00000030';c.beginPath();c.ellipse(x,y+6,130,22,0,0,7);c.fill();
 const w=200,h=120;let g=c.createLinearGradient(0,y-h,0,y);g.addColorStop(0,D.wall[0]);g.addColorStop(1,D.wall[1]);c.fillStyle=g;rr(x-w/2,y-h,w,h,8);c.fill();c.strokeStyle='#b68d57';c.lineWidth=3;c.stroke();
 c.strokeStyle='#d9bd88';c.lineWidth=1.5;for(let i=1;i<6;i++){c.beginPath();c.moveTo(x-w/2+4,y-h+i*20);c.lineTo(x+w/2-4,y-h+i*20);c.stroke();}
 g=c.createLinearGradient(0,y-h-86,0,y-h);g.addColorStop(0,D.roof[0]);g.addColorStop(1,D.roof[1]);c.fillStyle=g;c.beginPath();c.moveTo(x-w/2-20,y-h+4);c.lineTo(x,y-h-88);c.lineTo(x+w/2+20,y-h+4);c.closePath();c.fill();c.strokeStyle=D.roof[2];c.lineWidth=3;c.stroke();
 c.fillStyle='#ffffff30';for(let i=0;i<5;i++){c.beginPath();c.moveTo(x-w/2-10+i*10,y-h+2-i*3);c.lineTo(x+w/2+10-i*10,y-h+2-i*3);c.lineWidth=2;c.strokeStyle='#ffffff30';c.stroke();}
 c.fillStyle='#8a5a2b';rr(x+50,y-h-70,22,44,3);c.fill();c.fillStyle='#d9d9d9';const sm=(tick*20)%60;for(let i=0;i<3;i++){c.globalAlpha=.5-((sm+i*20)%60)/120;c.beginPath();c.arc(x+61+Math.sin(tick*2+i)*6,y-h-76-((sm+i*20)%60),7+i*2,0,7);c.fill();}c.globalAlpha=1;
 c.fillStyle='#7a4a24';rr(x-22,y-64,44,64,6);c.fill();c.fillStyle='#ffd54a';c.beginPath();c.arc(x+12,y-32,3.5,0,7);c.fill();
 for(const dx of[-70,70]){c.fillStyle='#a7dcf2';rr(x+dx-22,y-88,44,40,5);c.fill();c.strokeStyle='#7a4a24';c.lineWidth=4;c.stroke();c.beginPath();c.moveTo(x+dx,y-88);c.lineTo(x+dx,y-48);c.moveTo(x+dx-22,y-68);c.lineTo(x+dx+22,y-68);c.stroke();c.fillStyle='#e45b5b';c.fillRect(x+dx-22,y-46,44,8);}
 c.fillStyle='#c2976a';rr(x-34,y-4,68,8,3);c.fill();}
function fence(){c.strokeStyle='#a9783f';c.fillStyle='#c79556';c.lineWidth=3;const x0=GX-16,y0=GY-16,x1=GX+3*PS+2*PG+16,y1=GY+3*PS+2*PG+16;
 c.beginPath();c.moveTo(x0,y0+8);c.lineTo(x1,y0+8);c.moveTo(x0,y1-8);c.lineTo(x1,y1-8);c.moveTo(x0+8,y0);c.lineTo(x0+8,y1);c.moveTo(x1-8,y0);c.lineTo(x1-8,y1);c.stroke();
 for(let x=x0;x<=x1;x+=44){for(const y of[y0,y1-10]){rr(x,y,10,16,3);c.fill();c.stroke();}}for(let y=y0+44;y<y1-20;y+=44){for(const x of[x0,x1-10]){rr(x,y,10,16,3);c.fill();c.stroke();}}}
function soil(r,wet){let g=c.createLinearGradient(0,r.y,0,r.y+r.h);g.addColorStop(0,wet?'#6b4328':'#8a5a35');g.addColorStop(1,wet?'#573419':'#744826');c.fillStyle=g;rr(r.x,r.y,r.w,r.h,12);c.fill();c.strokeStyle=wet?'#3f2610':'#5e3a1d';c.lineWidth=2;c.stroke();c.strokeStyle='#00000026';c.lineWidth=2;for(let i=1;i<4;i++){c.beginPath();c.moveTo(r.x+8,r.y+i*r.h/4);c.lineTo(r.x+r.w-8,r.y+i*r.h/4);c.stroke();}}
function plant(id,stage,p,cx,cy,sw){ // cx,cy = bottom centre of the plant
 const col=CROPCOL[id]||'#e44';c.save();c.translate(cx,cy);
 if(stage===0){c.fillStyle='#5e3a1d';c.beginPath();c.ellipse(0,-6,15,8,0,0,7);c.fill();c.fillStyle='#d6b36a';c.beginPath();c.arc(-3,-9,2,0,7);c.arc(4,-8,2,0,7);c.fill();c.restore();return;}
 const k=stage===1?.45:stage===2?.78:1;c.rotate(Math.sin(tick*1.6+sw)*.03);c.scale(k,k);
 c.strokeStyle='#3b8a3a';c.lineWidth=5;c.lineCap='round';c.beginPath();c.moveTo(0,0);c.lineTo(0,-34);c.stroke();
 c.fillStyle='#4eb04e';for(const s of[-1,1]){c.beginPath();c.ellipse(s*14,-20,16,7,s*-.5,0,7);c.fill();}
 if(id==='wortel'){c.fillStyle='#46a847';for(let i=-1;i<=1;i++){c.beginPath();c.ellipse(i*8,-40,5,16,i*.35,0,7);c.fill();}}
 if(id==='jagung'){c.strokeStyle='#3b8a3a';c.lineWidth=6;c.beginPath();c.moveTo(0,-34);c.lineTo(0,-58);c.stroke();c.fillStyle='#4eb04e';for(const s of[-1,1]){c.beginPath();c.ellipse(s*18,-44,20,6,s*-.7,0,7);c.fill();}}
 if(id==='bunga'||id==='jagung'||stage===3)c.strokeStyle='#3b8a3a';
 if(stage===3){
  if(id==='wortel'){c.fillStyle='#f08a24';c.beginPath();c.moveTo(-10,-10);c.lineTo(0,10);c.lineTo(10,-10);c.closePath();c.fill();}
  else if(id==='tomat'){c.fillStyle='#e0392f';for(const[x,y]of[[-14,-20],[13,-26],[0,-40]]){c.beginPath();c.arc(x,y,9,0,7);c.fill();c.fillStyle='#fff6';c.beginPath();c.arc(x-3,y-3,2.5,0,7);c.fill();c.fillStyle='#e0392f';}}
  else if(id==='bunga'){c.fillStyle='#f6c721';for(let i=0;i<10;i++){c.save();c.translate(0,-50);c.rotate(i*.628);c.beginPath();c.ellipse(15,0,12,5,0,0,7);c.fill();c.restore();}c.fillStyle='#7a4a1d';c.beginPath();c.arc(0,-50,10,0,7);c.fill();}
  else if(id==='jagung'){c.fillStyle='#f2cf3a';for(const x of[-10,10]){rr(x-5,-50,10,26,5);c.fill();}c.strokeStyle='#d9b52a';c.lineWidth=1;for(const x of[-10,10])for(let y=-46;y<-26;y+=6){c.beginPath();c.moveTo(x-4,y);c.lineTo(x+4,y);c.stroke();}}
  else if(id==='semangka'){c.fillStyle='#2f8a3e';c.beginPath();c.ellipse(0,-14,26,19,0,0,7);c.fill();c.strokeStyle='#8fd36a';c.lineWidth=3;for(let i=-2;i<=2;i++){c.beginPath();c.ellipse(i*8,-14,5,17,0,0,7);c.stroke();}}
  else if(id==='labu'){c.fillStyle='#e8731a';for(const x of[-9,0,9]){c.beginPath();c.ellipse(x,-14,x===0?13:10,17,0,0,7);c.fill();}c.fillStyle='#4a7a2a';rr(-3,-36,6,8,2);c.fill();}
 }
 c.restore();}
function drawHero(){const M=window.META&&window.META.hero;if(!M||!heroImg.complete)return;const moving=!!hero.go;let key=hero.face==='up'?'idle_up':hero.face==='down'?'idle_down':'idle_r';if(moving&&(hero.face==='left'||hero.face==='right'))key=['walk1','walk2','walk3','walk4'][Math.floor(hero.walk*8)%4];else if(moving&&hero.face==='down')key=['walk1','walk2','walk3','walk4'][Math.floor(hero.walk*8)%4];
 const r=M[key]||M.idle_down,h=96,w=h*r[2]/r[3];c.fillStyle='#00000030';c.beginPath();c.ellipse(hero.x,hero.y,22,7,0,0,7);c.fill();c.save();c.translate(hero.x,hero.y);if(hero.face==='left')c.scale(-1,1);c.drawImage(heroImg,r[0],r[1],r[2],r[3],-w/2,-h,w,h);c.restore();}
function scene(){
 // sea
 let g=c.createLinearGradient(0,0,0,LH);g.addColorStop(0,'#55c0ee');g.addColorStop(1,'#1d86c4');c.fillStyle=g;c.fillRect(-offX/sc,-offY/sc,innerWidth/sc,innerHeight/sc);
 c.strokeStyle='#ffffff40';c.lineWidth=3;for(let i=0;i<14;i++){const x=(i*173+tick*14)%(LW+200)-100,y=60+i*74;c.beginPath();c.moveTo(x,y);c.quadraticCurveTo(x+25,y-8,x+50,y);c.stroke();}
 // island
 if(!deco)buildDeco();const cx=LW/2,cy=560,D=deco;c.fillStyle='#ffffff55';c.beginPath();c.ellipse(cx,cy,372+Math.sin(tick*1.4)*5,462+Math.sin(tick*1.4)*5,0,0,7);c.fill();
 c.fillStyle=D.sand;c.beginPath();c.ellipse(cx,cy,350,440,0,0,7);c.fill();
 g=c.createRadialGradient(cx,cy-40,60,cx,cy,380);g.addColorStop(0,D.grass[0]);g.addColorStop(1,D.grass[1]);c.fillStyle=g;c.beginPath();c.ellipse(cx,cy,D.rx,D.ry,0,0,7);c.fill();
 c.fillStyle='#ffffff12';for(let i=0;i<40;i++){const a=i*2.4,r=40+(i*37%280);c.fillRect(cx+Math.cos(a)*r*.9,cy+Math.sin(a)*r*1.25,3,8);}
 // path from house to garden and pier
 c.fillStyle='#d9bd88';c.beginPath();c.ellipse(300,606,70,20,0,0,7);c.fill();rr(285,610,36,300,18);c.fill();rr(300,596,100,34,16);c.fill();
 // pier
 c.fillStyle='#a9783f';rr(268,900,90,150,6);c.fill();c.strokeStyle='#7a4a24';c.lineWidth=2;for(let y=906;y<1040;y+=16){c.beginPath();c.moveTo(268,y);c.lineTo(358,y);c.stroke();}
 const bob=Math.sin(tick*2)*4;c.fillStyle=D.boat;c.beginPath();c.moveTo(380,990+bob);c.lineTo(450,990+bob);c.lineTo(432,1020+bob);c.lineTo(396,1020+bob);c.closePath();c.fill();c.fillStyle='#fff3d9';c.fillRect(408,950+bob,4,40);c.beginPath();c.moveTo(412,952+bob);c.lineTo(440,978+bob);c.lineTo(412,978+bob);c.fill();
 // decor
 D.palms.forEach(p=>palm(p[0],p[1],p[2]));D.bushes.forEach(b=>bush(b[0],b[1],b[2],b[3]));D.flowers.forEach(f=>flower(f[0],f[1],f[2]));
 const px=D.pondX,py=D.pondY;c.fillStyle='#4cb5e8';c.beginPath();c.ellipse(px,py,64,34,0,0,7);c.fill();c.strokeStyle='#ffffff80';c.lineWidth=3;c.beginPath();c.ellipse(px,py,64+Math.sin(tick*3)*2,34,0,0,7);c.stroke();c.fillStyle='#4ca84c';c.beginPath();c.ellipse(px-20,py+4,12,6,0,0,7);c.fill();
 if(D.extra==='well'){c.fillStyle='#00000026';c.beginPath();c.ellipse(130,690,30,9,0,0,7);c.fill();c.fillStyle='#9aa3ad';rr(108,650,44,38,8);c.fill();c.fillStyle='#4aa8dc';c.beginPath();c.ellipse(130,652,18,7,0,0,7);c.fill();c.strokeStyle='#7a4a24';c.lineWidth=4;c.beginPath();c.moveTo(112,650);c.lineTo(112,616);c.lineTo(148,616);c.lineTo(148,650);c.stroke();}
 if(D.extra==='cairn'){c.fillStyle='#8f97a3';for(const[x,y,w]of[[580,640,34],[582,622,24],[584,608,15]]){c.beginPath();c.ellipse(x,y,w,w*.55,0,0,7);c.fill();}}
 if(D.extra==='tent'){c.fillStyle='#d9573f';c.beginPath();c.moveTo(100,700);c.lineTo(140,640);c.lineTo(180,700);c.closePath();c.fill();c.fillStyle='#7a2a1e';c.beginPath();c.moveTo(130,700);c.lineTo(140,670);c.lineTo(150,700);c.closePath();c.fill();}
 house(245,520,D);
 c.fillStyle='#fff';c.font='bold 22px system-ui';c.textAlign='center';
 // garden
 const gx0=GX-16,gy0=GY-16,gw=3*PS+2*PG+32;c.fillStyle='#6fbb4f';rr(gx0-8,gy0-8,gw+16,gw+16,22);c.fill();fence();
 for(let i=0;i<9;i++){const r=plotRect(i),p=data&&data.plots[i];soil(r,p&&p.watered);}
 // plants + labels (drawn after soil so they sit on top)
 if(data)for(let i=0;i<9;i++){const r=plotRect(i),p=data.plots[i];if(!p)continue;const q=prog(p),st=q>=1?3:q>.66?2:q>.28?1:0;plant(p.crop,st,q,r.x+r.w/2,r.y+r.h-12,i);
  c.textAlign='center';c.font='bold 13px system-ui';c.lineWidth=3;if(st===3){const b=Math.abs(Math.sin(tick*4))*5;c.strokeStyle='#000a';c.fillStyle='#ffe066';c.strokeText('PANEN!',r.x+r.w/2,r.y+12-b);c.fillText('PANEN!',r.x+r.w/2,r.y+12-b);}
  else{const t=fmt(ripeAt(p)-nowS());c.strokeStyle='#000a';c.fillStyle='#fff';c.strokeText(t,r.x+r.w/2,r.y+r.h-2);c.fillText(t,r.x+r.w/2,r.y+r.h-2);}
  if(p.watered&&st<3){c.fillStyle='#7fd0ff';c.beginPath();c.arc(r.x+10,r.y+10,5,0,7);c.fill();}}
 else for(let i=0;i<9;i++){}
 // clouds
 for(const cl of clouds){cl.x=(cl.x+.12*cl.s)%(LW+260);const x=cl.x-130;c.fillStyle='#ffffffb0';c.beginPath();c.arc(x,cl.y,26*cl.s,0,7);c.arc(x+30*cl.s,cl.y-10*cl.s,32*cl.s,0,7);c.arc(x+64*cl.s,cl.y,24*cl.s,0,7);c.fill();}
 drawHero();
 for(let i=pops.length-1;i>=0;i--){const p=pops[i];p.y-=.6;p.l-=.012;if(p.l<=0){pops.splice(i,1);continue;}c.globalAlpha=p.l;c.font='bold 20px system-ui';c.textAlign='center';c.lineWidth=4;c.strokeStyle='#000a';c.fillStyle=p.col||'#ffe066';c.strokeText(p.t,p.x,p.y);c.fillText(p.t,p.x,p.y);c.globalAlpha=1;}
}
function step(){tick+=.016;if(hero.go){const dx=hero.tx-hero.x,dy=hero.ty-hero.y,d=Math.hypot(dx,dy);if(d<5){hero.go=null;const f=hero.after;hero.after=null;if(f)f();}else{const s=4.2;hero.x+=dx/d*s;hero.y+=dy/d*s;hero.walk+=.016;if(Math.abs(dx)>Math.abs(dy))hero.face=dx>0?'right':'left';else hero.face=dy>0?'down':'up';}}}
function frame(){if(!on)return;step();c.save();c.translate(offX,offY);c.scale(sc,sc);scene();c.restore();raf=requestAnimationFrame(frame);}
function walkTo(x,y,after){hero.tx=Math.max(120,Math.min(LW-120,x));hero.ty=Math.max(200,Math.min(LH-60,y));hero.go=true;hero.after=after||null;}
function plotAt(x,y){for(let i=0;i<9;i++){const r=plotRect(i);if(x>=r.x&&x<=r.x+r.w&&y>=r.y&&y<=r.y+r.h)return i;}return -1;}
function pop(t,x,y,col){pops.push({t,x,y,l:1,col});}
function tap(e){if(sheetPlot>=0||$('homeSheet').style.display==='block')return;const t=e.touches?e.touches[0]:e;const x=(t.clientX-offX)/sc,y=(t.clientY-offY)/sc;const i=plotAt(x,y);
 if(i>=0){const r=plotRect(i);walkTo(r.x+r.w/2,r.y+r.h+46,()=>{hero.face='up';openPlot(i);});}else walkTo(x,y);}
function closeSheet(){$('homeSheet').style.display='none';sheetPlot=-1;}
function sheet(h,html){$('homeSheet').innerHTML='<h3>'+h+'</h3>'+html;$('homeSheet').style.display='block';}
function openPlot(i){sheetPlot=i;const p=data&&data.plots[i];
 if(!data){toast('Kebun belum dimuat');sheetPlot=-1;return;}
 if(!p){const rows=data.crops.map(k=>'<div class="hrow"><div><b>'+k.name+'</b><small>⏱ '+fmt(k.secs*1000)+' · panen 💎'+k.gem+' · EXP '+k.exp+'</small></div><button data-c="'+k.id+'">💎 '+k.seed+'</button></div>').join('');sheet('🌱 Tanam di petak '+(i+1),rows+'<button class="blue hclose">Batal</button>');
  document.querySelectorAll('#homeSheet [data-c]').forEach(b=>b.onclick=()=>plantIt(i,b.dataset.c));}
 else{const k=crop(p.crop),left=ripeAt(p)-nowS();
  if(left<=0){sheet('🌾 '+k.name+' siap!','<p>Panen sekarang untuk 💎 '+k.gem+'.</p><button id="hHar">Panen</button><button class="blue hclose">Tutup</button>');$('hHar').onclick=()=>harvest(i);}
  else sheet('🌿 '+k.name,'<p>Tumbuh '+Math.round(prog(p)*100)+'% · sisa '+fmt(left)+'</p>'+(p.watered?'<p>💧 Sudah disiram.</p>':'<button id="hWat">💧 Siram (waktu −25%)</button>')+'<button class="blue hclose">Tutup</button>');
  const w=$('hWat');if(w)w.onclick=()=>water(i);}
 const cl=document.querySelector('#homeSheet .hclose');if(cl)cl.onclick=closeSheet;}
async function plantIt(i,id){try{const r=await api('/garden/plant','POST',{plot:i,crop:id});keep(r);fx(r);closeSheet();const r2=plotRect(i);pop('🌱',r2.x+r2.w/2,r2.y,'#fff');}catch(e){toast(e.message);}}
async function water(i){try{const r=await api('/garden/water','POST',{plot:i});keep(r);closeSheet();const q=plotRect(i);pop('💧',q.x+q.w/2,q.y,'#7fd0ff');}catch(e){toast(e.message);}}
async function harvest(i){try{const r=await api('/garden/harvest','POST',i==null?{all:true}:{plot:i});keep(r);fx(r);closeSheet();toast('Panen '+r.harvested+' tanaman: +'+r.gems+' 💎');if(i!=null){const q=plotRect(i);pop('+'+r.gems+' 💎',q.x+q.w/2,q.y,'#ffe066');}else for(let k=0;k<9;k++)if(true){}}catch(e){toast(e.message);}}
function keep(r){if(r&&r.plots){data.plots=r.plots;data.now=r.now;data._t0=Date.now();}}
async function open(){deco=null;if(!cv){cv=$('homeCv');c=cv.getContext('2d');cv.addEventListener('pointerdown',tap);addEventListener('resize',resize);$('homeBack').onclick=close;$('homeAll').onclick=()=>harvest(null);}
 try{window.G.screen('homeScr');}catch(e){}on=true;resize();hero.x=300;hero.y=640;hero.go=null;hero.face='down';closeSheet();cancelAnimationFrame(raf);raf=requestAnimationFrame(frame);await load();clearInterval(sync);sync=setInterval(()=>{if(on)load();},60000);}
function close(){on=false;cancelAnimationFrame(raf);clearInterval(sync);closeSheet();try{window.G.screen('game');}catch(e){}}
window.HOME={open,close};
})();
