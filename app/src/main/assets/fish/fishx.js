// NexaFish: ikan (sprite, rarity, berat), rod, toko, hotbar, pertarungan tarik
window.FX=(()=>{
'use strict';
const $=id=>document.getElementById(id), G=()=>window.G, M=window.META||{hero:{},fish:{},rods:{}};
const TIERS=['Common','Uncommon','Epic','Legendary','Mythic','Secret','Divine'];
const COL={Common:'#9fb4c8',Uncommon:'#4fd47a',Rare:'#4fd47a',Epic:'#b36cff',Legendary:'#ffb02e',Mythic:'#ff5a5a',Secret:'#d070ff',Divine:'#55d9ff'};
const LET={Common:'c',Uncommon:'u',Rare:'u',Epic:'e',Legendary:'l',Mythic:'m',Secret:'s',Divine:'d'};
const SP=[['c0','Ikan Tongkol',0],['c1','Ikan Bendera',0],['c2','Ikan Lele Laut',0],['c3','Ikan Kembung',0],['c4','Udang Merah',0],['u0','Ikan Badut',1],['u1','Ikan Mas Emas',1],['u2','Koi Merah',1],['u3','Ikan Malaikat',1],['u4','Ikan Buntal',1],['e0','Hiu Putih',2],['e1','Marlin Biru',2],['e2','Ubur-ubur Kristal',2],['l0','Naga Laut Emas',3],['l1','Koi Api',3],['l2','Gurita Raksasa',3],['m0','Naga Magma',4],['m1','Naga Kristal',4],['s0','Leviathan Bayangan',5],['d0','Paus Surgawi',6]];
const RODS=[{id:'wood',name:'Kayu',price:0,power:1,luck:0,speed:0},{id:'carbon',name:'Carbon',price:500,power:1.3,luck:.15,speed:.1},{id:'gold',name:'Emas',price:1500,power:1.7,luck:.4,speed:.2},{id:'void',name:'Void',price:6000,power:2.3,luck:.9,speed:.35},{id:'god',name:'Dewa',price:15000,power:3.2,luck:2,speed:.5}];
const RODKEY={wood:'r0',carbon:'r1',gold:'r2',void:'r3',god:'r4'};
const BASE=[.55,.8,1.15,1.6,2.2,3,4.2].map(x=>x*1.35);
const img=(src)=>{const i=new Image();i.src=src;return i;};
const hero=img('hero.png'),fishImg=img('fish.png'),rodImg=img('rods.png');
const hash=s=>{let h=0;for(let i=0;i<s.length;i++)h=(h*31+s.charCodeAt(i))>>>0;return h;};
const cnt={c:5,u:5,e:3,l:3,m:2,s:1,d:1};
const keyOf=f=>{if(f.spr&&M.fish[f.spr])return f.spr;const l=LET[f.rarity]||'c';return l+(hash(f.name||'x')%cnt[l]);};
const kgOf=f=>f.kg!=null?Number(f.kg):(Number(f.weight)||0)/1000;
const gemOf=f=>Math.max(1,Number(f.gem)||Math.round((Number(f.coins)||10)/4));
const colOf=f=>COL[f.rarity]||COL.Common;
function fmtKg(kg){if(kg<1)return Math.max(1,Math.round(kg*1000))+' g';if(kg<1000)return (kg<10?kg.toFixed(1):Math.round(kg))+' kg';const t=kg/1000;return (t<10?t.toFixed(2):t.toFixed(1)).replace('.',',')+' ton';}
const num=n=>Math.floor(n).toLocaleString('id-ID');
function sprite(c,atlas,meta,key,cx,cy,w){const r=meta[key];if(!r||!atlas.complete||!atlas.naturalWidth)return 0;const h=w*r[3]/r[2];c.drawImage(atlas,r[0],r[1],r[2],r[3],cx-w/2,cy-h/2,w,h);return h;}
const fishW=kg=>{const sc=(M.sc||.62),hp=((M.hero&&M.hero.up0)||[0,0,100,130])[3]*sc,ppm=hp/1.7,L=.4*Math.pow(Math.max(kg,.05),.36);return Math.max(14,Math.min(2600,L*ppm));};
const fishWold=kg=>{const t=Math.max(0,Math.min(1,(Math.log10(Math.max(kg,.05))+1.3)/6.7));return 38+270*Math.pow(t,1.5);};
function drawIcon(cv,kind,key){const c=cv.getContext('2d');c.clearRect(0,0,cv.width,cv.height);const r=(kind==='rod'?M.rods:M.fish)[key];if(!r)return;const s=Math.min((cv.width-4)/r[2],(cv.height-4)/r[3]);const atlas=kind==='rod'?rodImg:fishImg;const go=()=>c.drawImage(atlas,r[0],r[1],r[2],r[3],(cv.width-r[2]*s)/2,(cv.height-r[3]*s)/2,r[2]*s,r[3]*s);if(atlas.complete&&atlas.naturalWidth)go();else atlas.addEventListener('load',go,{once:true});}
function icon(kind,key,w,h,extra){const cv=document.createElement('canvas');cv.width=w;cv.height=h;if(extra)cv.className=extra;drawIcon(cv,kind,key);return cv;}
const st=()=>G().state;
const rodNow=()=>RODS.find(r=>r.id===st().rod)||RODS[0];
const poseT={p:'',until:0};
function setPose(p,ms){poseT.p=p;poseT.until=Date.now()+ms;}
function touch(){st().lastAct=Date.now();}
function pose(){const s=st();if(poseT.until>Date.now())return poseT.p;if(s.cast)return 'rod';if(s.heldFish)return 'hold';const idle=Date.now()-(s.lastAct||0);if(idle>45000)return 'sleep';if(idle>20000)return 'sit';return '';}
function heldDraw(c,x,y,tick,ff){const f=ff||st().heldFish;if(!f)return;const sc=M.sc||.62,up=(M.hero.up0||[0,0,100,130]),top=y-up[3]*sc+10,w=fishW(kgOf(f)),h=w*(M.fish[keyOf(f)]||[0,0,1,.6])[3]/(M.fish[keyOf(f)]||[0,0,1,.6])[2];sprite(c,fishImg,M.fish,keyOf(f),x,top-h/2+Math.sin(tick*3)*2,w);
  c.font='bold 12px system-ui';c.textAlign='center';c.lineWidth=4;c.strokeStyle='#17344e';const t=f.name+' · '+fmtKg(kgOf(f));c.strokeText(t,x,y+20);c.fillStyle=colOf(f);c.fillText(t,x,y+20);}

const HAND=[70,78];
function rodGeom(px,py,flip){const sc=M.sc||.62,rr=M.hero.rod||[0,0,148,131],sx=flip?-1:1;return {sc,sx,hx:px+sx*(-rr[2]/2+HAND[0])*sc,hy:py+3-(rr[3]-HAND[1])*sc};}
function rodDraw(c,px,py,flip,rodId){const r=M.rods[RODKEY[rodId]||'r0'];if(!r||!rodImg.complete||!rodImg.naturalWidth)return;const g=rodGeom(px,py,flip),h=108*g.sc,w=h*r[2]/r[3];c.save();c.translate(g.hx,g.hy);c.rotate(g.sx*0.6);c.drawImage(rodImg,r[0],r[1],r[2],r[3],-w/2,-h,w,h);c.restore();}
function rodTip(px,py,flip){const g=rodGeom(px,py,flip),h=108*g.sc,a=g.sx*0.6;return {x:g.hx+Math.sin(a)*h,y:g.hy-Math.cos(a)*h};}
function presence(){const s=st(),p=pose(),held=s.heldFish&&(p==='hold'||p==='cheer')?{spr:keyOf(s.heldFish),kg:kgOf(s.heldFish),name:s.heldFish.name,rarity:s.heldFish.rarity}:null;
 return {face:s.facing,pose:p,rod:s.rod||'wood',held,bob:s.cast&&s.bobber?{x:s.bobber.x,y:s.bobber.y}:null,mv:!!(s.move&&(s.move.x||s.move.y))};}
function syncFx(fx){if(!fx)return;const s=st();s.gems=fx.gems||0;s.rod=fx.rod||'wood';s.rods=fx.rods||['wood'];s.rate=fx.rate||2;s.staff=!!fx.staff;s.admin=!!fx.admin;s.sa=!!fx.sa;s.luckPct=fx.luckPct||0;s.buyRate=fx.buyRate||5;s.sellMult=fx.sellMult||100;if(fx.luckGlobal||fx.luckMine){const g=fx.luckGlobal||{},m=fx.luckMine||{};s.luckG={pct:g.pct||0,until:g.until||0};s.luckM={pct:m.pct||0,until:m.until||0};}const pb=$('fxPanelBtn');if(pb)pb.style.display=s.staff?'block':'none';G().save();}
function found(){try{return JSON.parse(localStorage.getItem('anibu_fish_found')||'[]');}catch(e){return [];}}
function markFound(f){const a=found(),k=keyOf(f);if(!a.includes(k)){a.push(k);try{localStorage.setItem('anibu_fish_found',JSON.stringify(a));}catch(e){}}}

// ---------- hotbar ----------
function hotbar(){const bar=$('hotbar');if(!bar)return;const s=st();bar.innerHTML='';const owned=[s.rod||'wood'];
 const items=owned.map(id=>({t:'rod',id})).concat(s.fish.slice(-7).reverse().map(f=>({t:'fish',f}))).slice(0,7);
 items.forEach(it=>{const slot=document.createElement('div');slot.className='slot';const em=document.createElement('em');
  if(it.t==='rod'){const r=RODS.find(x=>x.id===it.id)||RODS[0];slot.appendChild(icon('rod',RODKEY[r.id],42,46));em.textContent=r.name;if((s.rod||'wood')===r.id&&!s.heldFish)slot.classList.add('active');slot.onclick=()=>{touch();s.heldFish=null;equip(r.id);};}
  else{slot.appendChild(icon('fish',keyOf(it.f),46,36));em.textContent=fmtKg(kgOf(it.f));em.style.color=colOf(it.f);if(s.heldFish&&s.heldFish.id===it.f.id)slot.classList.add('active');slot.onclick=()=>{touch();s.heldFish=(s.heldFish&&s.heldFish.id===it.f.id)?null:it.f;hotbar();};}
  slot.appendChild(em);bar.appendChild(slot);});
 for(let i=items.length;i<7;i++){const e=document.createElement('div');e.className='slot empty';bar.appendChild(e);}}
async function equip(id){const s=st();if(s.rod===id){s.heldFish=null;hotbar();return;}try{const r=await G().api('/fish/equip','POST',{rod:id});syncFx(r.fx);G().toast('Rod '+(RODS.find(x=>x.id===id)||{}).name+' dipakai');}catch(e){G().toast(e.message);}hotbar();}

// ---------- memancing ----------
const taps=[],casts=[];let blockedUntil=0;
const avg=a=>a.reduce((x,y)=>x+y,0)/a.length;
function ivs(l){const r=[];for(let i=1;i<l.length;i++)r.push(l[i].t-l[i-1].t);return r;}
function stat(l){const r=ivs(l),m=avg(r),sd=Math.sqrt(avg(r.map(x=>(x-m)*(x-m))));const same=l.every(p=>Math.abs(p.x-l[0].x)<1.5&&Math.abs(p.y-l[0].y)<1.5);return {m,cv:sd/(m||1),same};}
const afk={x:-999,y:-999,start:0,last:0};
function noteTap(e){const t=Date.now(),x=(e&&e.clientX)||0,y=(e&&e.clientY)||0;
 if(!afk.start||t-afk.last>90000||Math.hypot(x-afk.x,y-afk.y)>10){afk.x=x;afk.y=y;afk.start=t;}afk.last=t;
 return t-afk.start>=600000;}
async function autoFlag(){const s=st();resetCastUi();taps.length=0;casts.length=0;blockedUntil=Date.now()+300000;try{const r=await G().api('/fish/flag','POST',{});blockedUntil=Date.now()+r.minutes*60000;G().toast('AFK terdeteksi (10 menit klik di tempat yang sama). Memancing dibekukan '+r.minutes+' menit.');}catch(e){G().toast('AFK terdeteksi (10 menit klik di tempat yang sama).');}}

let timers={bite:0,fight:0};
function resetCastUi(){const s=st();clearTimeout(timers.bite);clearInterval(timers.fight);s.cast=false;s.biting=false;s.fight=null;s.busy=false;$('meter').style.display='none';$('fishingStatus').style.display='none';$('castLabel').textContent='LEMPAR';$('cast').classList.remove('hold');$('hint').textContent='Joystick untuk bergerak · tekan LEMPAR untuk memancing';}
let charge={on:0,t0:0,raf:0};
function pw(){const t=(Date.now()-charge.t0)/1300;return Math.min(1,t);}
function chargeStart(e){const s=st();if(Date.now()<blockedUntil){G().toast('Memancing dibekukan sementara (auto-click).');return;}if(s.busy||s.cast||charge.on)return;if(noteTap(e)){autoFlag();return;}touch();charge.on=1;charge.t0=Date.now();let bar=$('chargeBar');if(!bar){bar=document.createElement('div');bar.id='chargeBar';bar.innerHTML='<i></i><b>Lepas untuk melempar</b>';document.body.appendChild(bar);}bar.style.display='block';
 const tick=()=>{if(!charge.on)return;bar.firstChild.style.width=(pw()*100)+'%';charge.raf=requestAnimationFrame(tick);};tick();}
function chargeEnd(){if(!charge.on)return;charge.on=0;cancelAnimationFrame(charge.raf);const bar=$('chargeBar');if(bar)bar.style.display='none';cast(pw());}
function waterAt(x,y,face,dist){const d={up:[0,-1],down:[0,1],left:[-1,0],right:[1,0]}[face]||[0,1];for(const off of [0,20,-20,40,-40,70,-70,110]){const s=dist+off;if(s<30)continue;const px=x+d[0]*s,py=y+d[1]*s;if(World.isWater(px,py))return {x:px,y:py};}return null;}
function cast(power){const s=st();if(s.busy||s.cast)return;touch();s.heldFish=null;const W=World.W,H=World.H,dist=70+(power==null?.3:power)*340,pt=waterAt(s.player.x*W,s.player.y*H,s.facing,dist);
 if(!pt){G().toast('Tidak ada air di jarak itu. Tahan tombol lebih lama atau sebentar, lalu lepas.');return;}
 s.bobber=pt;s.cast=true;s.biting=false;setPose('cast',650);$('castLabel').textContent='MENUNGGU';$('hint').textContent='Kail sudah dilempar · tunggu getaran pelampung';$('fishingStatus').style.display='block';$('fishingStatus').textContent='Pelampung mengambang...';
 const delay=(7000+Math.random()*9000)/(1+rodNow().speed*.6)/Math.max(1,s.luck||1);timers.bite=setTimeout(bite,delay);hotbar();}
async function bite(){const s=st();if(!s.cast)return;let f;try{const r=await G().api('/fish/bite','POST',{room:s.room});f=r.fish;syncFx(r.fx);}catch(e){resetCastUi();G().toast(e.message||'Gagal memancing');return;}
 if(!s.cast)return;s.fight=f;s.biting=true;s.pull=30;const col=colOf(f);$('meter').style.display='block';$('meterTitle').textContent='🐟 IKAN '+f.rarity.toUpperCase()+' MENYAMBAR!';$('meterTitle').style.color=col;$('meterFill').style.background=col;$('meterFill').style.width='30%';
 $('meterText').textContent='⚖ '+fmtKg(kgOf(f))+' · tap TARIK berkali-kali!';$('castLabel').textContent='TARIK!';$('cast').classList.add('hold');$('fishingStatus').textContent='Ada ikan di kail!';
 const strength=BASE[f.tier]*(0.85+0.3*(f.fr||0)),power=0.45+Math.random()*0.35,t0=Date.now(),limit=14000+f.tier*2500;
 clearInterval(timers.fight);timers.fight=setInterval(()=>{if(!s.biting){clearInterval(timers.fight);return;}
  s.pull-=(power+Math.random()*0.3)*strength*(1+s.pull/90)*(1+Math.min(1.2,(Date.now()-t0)/25000));
  if(s.pull<=0){s.pull=0;escape();return;}
  $('meterFill').style.width=s.pull+'%';},70);}
function tug(e){const s=st();if(!s.biting)return;if(noteTap(e)){autoFlag();return;}touch();s.pull=Math.min(100,s.pull+Math.max(4,8-s.pull/25)*rodNow().power);$('meterFill').style.width=s.pull+'%';if(s.pull>=100){clearInterval(timers.fight);s.biting=false;reel();}}
function escape(){const s=st();clearInterval(timers.fight);if(!s.biting)return;resetCastUi();setPose('sit',1500);G().toast('Ikan lepas! Tap lebih cepat atau pakai rod lebih kuat.');}
async function reel(){const s=st();$('meter').style.display='none';$('fishingStatus').style.display='none';$('castLabel').textContent='LEMPAR';$('cast').classList.remove('hold');
 s.cast=false;s.busy=true;try{const r=await G().api('/fish/catch','POST',{room:s.room});const f=r.fish;s.fish.push(f);markFound(f);G().syncUser(r.user);syncFx(r.fx);s.heldFish=f;setPose('cheer',4200);clearTimeout(timers.held);timers.held=setTimeout(()=>{if(s.heldFish&&s.heldFish.id===f.id&&!s.userHold){s.heldFish=null;hotbar();}},4600);
  G().toast('Dapat '+f.name+'!');$('missionText').textContent='Ikan berhasil ditangkap ✓';}catch(e){G().toast(e.message||'Gagal menyimpan tangkapan');}
 G().save();setTimeout(()=>{s.busy=false;},600);$('hint').textContent='Joystick untuk bergerak · tekan LEMPAR untuk memancing';}

// ---------- modal toko ----------
const css=document.createElement('style');css.textContent=`
#shopModal{position:fixed;inset:0;background:rgba(5,20,40,.62);display:none;align-items:center;justify-content:center;z-index:60;padding:10px}
#shopModal .win{width:min(980px,100%);max-height:96vh;display:flex;flex-direction:column;border-radius:20px;overflow:hidden;border:4px solid #1a4f9c;background:#fbf0d6;box-shadow:0 10px 30px #0008}
#shopModal .bar,#shopModal .tabs{flex:none}#shopModal .bar{min-height:48px;display:flex;align-items:center;gap:8px;background:linear-gradient(#2a7de1,#1459b8);padding:8px 10px;color:#fff;font-weight:800}
#shopModal .bar .ttl{font-size:18px;flex:1}#shopModal .pill{background:#0b3c86;border-radius:14px;padding:4px 10px;font-size:13px;white-space:nowrap}
#shopModal .x{flex:none;line-height:1;background:#e23b3b;border:2px solid #fff;color:#fff;border-radius:10px;width:34px;height:34px;font-size:18px;font-weight:900;cursor:pointer}
#shopModal .tabs{display:flex;gap:6px;padding:8px 10px 0;background:#f3dfae}#shopModal .tab{padding:7px 14px;border-radius:12px 12px 0 0;background:#d9bf82;color:#5a4320;font-weight:800;font-size:13px;border:0;cursor:pointer}#shopModal .tab.on{background:#fbf0d6}
#shopModal .body{padding:10px;overflow:auto;color:#4a3820;flex:1}
#shopModal .row{display:flex;align-items:center;gap:10px;background:#fff9e8;border:2px solid #e0c98e;border-radius:14px;padding:6px 10px;margin-bottom:6px;cursor:pointer}
#shopModal .row.sel{border-color:#2a7de1;background:#e4f1ff}#shopModal .row b{font-size:14px}#shopModal .row small{display:block;font-size:12px;font-weight:700}
#shopModal .gem{font-weight:900;color:#1a6fd0;white-space:nowrap}
#shopModal .btn{border:0;border-radius:14px;padding:10px 16px;font-weight:900;font-size:15px;cursor:pointer;background:linear-gradient(#ffd84d,#f0a91a);color:#4a2c05;box-shadow:0 3px 0 #a56a0d}
#shopModal .btn.alt{background:linear-gradient(#e9e2cf,#cfc3a3);color:#5a4320;box-shadow:0 3px 0 #a79a75}#shopModal .btn:disabled{opacity:.5}
#shopModal .foot{display:flex;gap:8px;flex-wrap:wrap;margin-top:8px;align-items:center}
#shopModal .rods{display:flex;gap:8px;overflow:auto;padding-bottom:6px}#shopModal .rc{flex:0 0 118px;background:#fff9e8;border:3px solid #e0c98e;border-radius:14px;text-align:center;padding:6px;cursor:pointer}#shopModal .rc.sel{border-color:#2a7de1;background:#e4f1ff}
#shopModal .rc b{display:block;font-size:14px}#shopModal .stat{display:flex;align-items:center;gap:8px;margin:6px 0;font-size:13px;font-weight:700}#shopModal .stat i{display:block;height:10px;border-radius:6px;background:#2a7de1}#shopModal .stat span{flex:1;background:#e5d9bb;border-radius:6px;height:10px}
#shopModal .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(130px,1fr));gap:8px}#shopModal .cell{background:#fff9e8;border:2px solid #e0c98e;border-radius:12px;text-align:center;padding:6px;font-size:12px;font-weight:800}
#shopModal input{width:120px;padding:8px;border-radius:10px;border:2px solid #d9bf82;font-size:15px;font-weight:800;-webkit-user-select:text;user-select:text}

#wheelBtn{display:none!important}#chargeBar{position:fixed;right:34px;bottom:250px;width:170px;height:22px;border:3px solid #fff;border-radius:12px;background:#0b3c86aa;display:none;z-index:30;overflow:hidden}#chargeBar i{display:block;height:100%;width:0;background:linear-gradient(90deg,#4fd47a,#ffd84d,#ff5a5a)}#chargeBar b{position:absolute;inset:0;text-align:center;font:800 11px/16px system-ui;color:#fff;text-shadow:0 1px 2px #000}
.meter{top:74px!important;transform:translateX(-50%)!important;width:min(360px,62vw)!important;padding:8px 12px!important}.meter #meterText{font-size:12px}.centerToast{top:auto!important;bottom:150px;transform:translateX(-50%)!important;padding:8px 16px!important;font-size:13px}
`;document.head.appendChild(css);
const host=document.createElement('div');host.id='shopModal';host.innerHTML='<div class="win"><div class="bar"><span class="ttl" id="shopTtl"></span><span class="pill">💎 <span id="shopGems">0</span></span><span class="pill">🪙 <span id="shopCoins">0</span></span><button class="x" id="shopX">✕</button></div><div class="tabs" id="shopTabs"></div><div class="body" id="shopBody"></div></div>';document.body.appendChild(host);
$('shopX').onclick=()=>host.style.display='none';host.addEventListener('pointerdown',e=>{if(e.target===host)host.style.display='none';});
let tab='jual',sel=new Set(),rodSel='carbon',tabs=[];
function head(){const s=st();$('shopGems').textContent=num(s.gems||0);$('shopCoins').textContent=num(s.coins||0);}
function open(t,list){tab=t;tabs=list||[['jual','🐟 Jual Ikan'],['rod','🎣 Toko Rod'],['tukar','💱 Tukar 💎']];if(!list&&st().staff)tabs=tabs.concat([['panel','⚙ NexaFish']]);host.style.display='flex';draw();}
function draw(){head();$('shopTtl').textContent=({jual:'Toko Ikan',rod:'Toko Rod',tukar:'Tukar Diamond',tas:'Tas Ikan',idx:'Indeks Ikan',panel:'Panel NexaFish'})[tab];
 const tb=$('shopTabs');tb.innerHTML='';tabs.forEach(([id,label])=>{const b=document.createElement('button');b.className='tab'+(id===tab?' on':'');b.textContent=label;b.onclick=()=>{tab=id;draw();};tb.appendChild(b);});
 const body=$('shopBody');body.innerHTML='';({jual:viewSell,rod:viewRod,tukar:viewExchange,tas:viewBag,idx:viewIndex,panel:viewPanel})[tab](body);}
function sorted(){return st().fish.slice().sort((a,b)=>(b.tier||0)-(a.tier||0)||kgOf(b)-kgOf(a));}
function fishRow(f,right){const row=document.createElement('div');row.className='row';row.appendChild(icon('fish',keyOf(f),64,44));const d=document.createElement('div');d.style.flex='1';d.innerHTML='<b></b><small></small>';d.firstChild.textContent=f.name;d.lastChild.textContent=(f.rarity||'')+' · '+fmtKg(kgOf(f));d.lastChild.style.color=colOf(f);row.appendChild(d);if(right)row.appendChild(right);return row;}
function viewSell(body){const s=st(),list=sorted();for(const id of [...sel])if(!list.some(f=>String(f.id)===id))sel.delete(id);
 if(!list.length){body.innerHTML='<p style="text-align:center;padding:30px;font-weight:700">Belum ada ikan. Lempar kail dulu di sungai!</p>';return;}
 const sum=()=>list.filter(f=>sel.has(String(f.id))).reduce((n,f)=>n+gemOf(f),0);
 list.forEach(f=>{const g=document.createElement('span');g.className='gem';g.textContent='💎 '+num(gemOf(f));const row=fishRow(f,g);if(sel.has(String(f.id)))row.classList.add('sel');row.onclick=()=>{const k=String(f.id);sel.has(k)?sel.delete(k):sel.add(k);row.classList.toggle('sel');upd();};body.appendChild(row);});
 const foot=document.createElement('div');foot.className='foot';foot.style.position='sticky';foot.style.bottom='0';foot.style.background='#fbf0d6';foot.style.paddingTop='6px';
 const all=document.createElement('button');all.className='btn alt';all.textContent='Pilih semua';all.onclick=()=>{list.forEach(f=>sel.add(String(f.id)));draw();};
 const none=document.createElement('button');none.className='btn alt';none.textContent='Batal pilih';none.onclick=()=>{sel.clear();draw();};
 const go=document.createElement('button');go.className='btn';
 const upd=()=>{go.textContent='Jual ('+sel.size+') +'+num(sum())+' 💎';go.disabled=!sel.size;};upd();
 go.onclick=async()=>{go.disabled=true;try{const r=await G().api('/fish/sell','POST',{ids:[...sel]});s.fish=r.fish||[];sel.clear();G().syncUser(r.user);syncFx(r.fx);G().toast('Terjual '+r.sold+' ikan · +'+num(r.gems)+' 💎');}catch(e){G().toast(e.message);}hotbar();draw();};
 foot.append(all,none,go);body.appendChild(foot);}
function statBar(label,v,max,txt){return '<div class="stat"><div style="width:84px">'+label+'</div><span><i style="width:'+Math.min(100,v/max*100)+'%"></i></span><div style="width:54px;text-align:right">'+txt+'</div></div>';}
function viewRod(body){const s=st();const wrap=document.createElement('div');const strip=document.createElement('div');strip.className='rods';
 RODS.forEach(r=>{const c=document.createElement('div');c.className='rc'+(r.id===rodSel?' sel':'');c.appendChild(icon('rod',RODKEY[r.id],86,110));const own=(s.rods||['wood']).includes(r.id);c.insertAdjacentHTML('beforeend','<b>'+r.name+'</b><small style="font-weight:800;color:#1a6fd0">'+(own?(s.rod===r.id?'Dipakai':'Dimiliki'):'💎 '+num(r.price))+'</small>');c.onclick=()=>{rodSel=r.id;draw();};strip.appendChild(c);});
 wrap.appendChild(strip);const r=RODS.find(x=>x.id===rodSel)||RODS[1],own=(s.rods||['wood']).includes(r.id);
 const d=document.createElement('div');d.style.marginTop='8px';d.innerHTML='<div style="font-size:17px;font-weight:900">'+r.name+' Rod</div>'+statBar('Kekuatan tarik',r.power,3.2,'×'+r.power)+statBar('Luck ikan langka',r.luck,2,'+'+Math.round(r.luck*100)+'%')+statBar('Gigitan cepat',r.speed,.5,'+'+Math.round(r.speed*100)+'%');
 const b=document.createElement('button');b.className='btn';b.style.width='100%';b.style.marginTop='8px';
 if(own){b.textContent=s.rod===r.id?'Sedang dipakai':'Pakai rod ini';b.disabled=s.rod===r.id;b.onclick=()=>{equip(r.id).then(draw);};}
 else{b.textContent='Beli 💎 '+num(r.price);b.onclick=async()=>{b.disabled=true;try{const x=await G().api('/fish/shop/buy','POST',{rod:r.id});syncFx(x.fx);G().toast('Rod '+r.name+' dibeli dan dipakai!');}catch(e){G().toast(e.message);}hotbar();draw();};}
 d.appendChild(b);wrap.appendChild(d);body.appendChild(wrap);}
function viewExchange(body){const s=st(),rate=s.rate||2,g=s.gems||0;
 body.innerHTML='<p style="font-weight:800;font-size:15px">Tukar diamond jadi koin Nexa.<br><small>1 💎 = '+rate+' 🪙 · minimal 10 💎</small></p>';
 const inp=document.createElement('input');inp.type='number';inp.min='10';inp.value=String(Math.min(g,100));const out=document.createElement('div');out.style.cssText='font-weight:900;font-size:16px;margin:8px 0';const chips=document.createElement('div');chips.className='foot';
 const upd=()=>{const n=Math.floor(Number(inp.value)||0);out.textContent='= '+num(n*rate)+' 🪙';};
 [10,100,1000,'Semua'].forEach(v=>{const c=document.createElement('button');c.className='btn alt';c.textContent=v;c.onclick=()=>{inp.value=v==='Semua'?g:v;upd();};chips.appendChild(c);});
 const go=document.createElement('button');go.className='btn';go.textContent='Tukar';go.onclick=async()=>{const n=Math.floor(Number(inp.value)||0);go.disabled=true;try{const r=await G().api('/fish/exchange','POST',{gems:n});G().syncUser(r.user);syncFx(r.fx);G().toast('+'+num(r.coins)+' koin');}catch(e){G().toast(e.message);}draw();};
 inp.oninput=upd;upd();body.append(chips,inp,out,go);
 const br=s.buyRate||5,hd=document.createElement('p');hd.style.cssText='font-weight:800;font-size:15px;margin-top:18px';hd.innerHTML='Beli diamond pakai koin.<br><small>1 💎 = '+br+' 🪙</small>';
 const bi=document.createElement('input');bi.type='number';bi.min='1';bi.value='10';const bo=document.createElement('div');bo.style.cssText='font-weight:900;font-size:16px;margin:8px 0';const bu=()=>{bo.textContent='Biaya '+num(Math.ceil((Number(bi.value)||0)*br))+' 🪙';};bi.oninput=bu;bu();
 const bg=document.createElement('button');bg.className='btn';bg.textContent='Beli';bg.onclick=async()=>{const n=Math.floor(Number(bi.value)||0);bg.disabled=true;try{const r=await G().api('/fish/exchange','POST',{dir:'buy',gems:n});G().syncUser(r.user);syncFx(r.fx);G().toast('+'+num(r.gems)+' 💎');}catch(e){G().toast(e.message);}draw();};
 body.append(hd,bi,bo,bg);}
function viewBag(body){const list=sorted();if(!list.length){body.innerHTML='<p style="text-align:center;padding:30px;font-weight:700">Tas kosong.</p>';return;}
 list.forEach(f=>{const b=document.createElement('button');b.className='btn alt';b.textContent='Pegang';b.onclick=(e)=>{e.stopPropagation();st().heldFish=f;st().userHold=true;host.style.display='none';hotbar();};body.appendChild(fishRow(f,b));});}
function viewIndex(body){body.innerHTML='<p style="text-align:center;padding:20px;font-weight:700">Memuat indeks…</p>';
 const draw=(list,dex,muts)=>{body.innerHTML='';const hd=document.createElement('div');hd.style.cssText='font-weight:900;text-align:center;margin:0 0 8px';hd.textContent='Ditemukan '+list.filter(x=>dex.includes(x.name)).length+' / '+list.length+' spesies';body.appendChild(hd);
  if(muts&&muts.length){const m=document.createElement('div');m.style.cssText='font-size:12px;text-align:center;margin-bottom:8px;font-weight:700';m.textContent='Mutasi: '+muts.map(x=>x.name+' ('+x.chance+'%)').join(' · ');body.appendChild(m);}
  const g=document.createElement('div');g.className='grid';list.forEach(x=>{const ok=dex.includes(x.name),c=document.createElement('div');c.className='cell';const cv=icon('fish',x.spr,110,70);if(!ok)cv.style.filter='brightness(0) opacity(.45)';c.appendChild(cv);c.insertAdjacentHTML('beforeend','<div>'+(ok?x.name:'???')+'</div><div style="color:'+COL[TIERS[x.tier]]+'">'+TIERS[x.tier]+'</div>');g.appendChild(c);});body.appendChild(g);};
 G().api('/fish/dex','GET').then(r=>draw(r.species,r.dex||[],r.muts)).catch(()=>{const fd=found();draw(SP.map(([k,n,t])=>({spr:k,name:n,tier:t})),SP.filter(x=>fd.includes(x[0])).map(x=>x[1]),null);});}


function viewTools(body,r){
 const wrap=document.createElement('div');wrap.style.marginTop='16px';
 const esc=t=>String(t==null?'':t).replace(/[&<>]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;'}[c]));
 const fmtD=t=>new Date(t).toLocaleString('id-ID',{hour12:false});
 const out=document.createElement('div');out.style.cssText='margin-top:8px;font-size:12px;font-weight:700;max-height:220px;overflow:auto;background:#0001;border-radius:8px;padding:8px';
 const mk=(ph,w,t)=>{const i=document.createElement('input');i.placeholder=ph;i.style.width=w;if(t)i.type=t;return i;};
 const btn=(txt,fn,alt)=>{const b=document.createElement('button');b.className='btn'+(alt?' alt':'');b.textContent=txt;b.onclick=fn;return b;};
 wrap.insertAdjacentHTML('beforeend','<div style="font-weight:900;font-size:15px;margin-bottom:6px">📋 Log mancing & alat admin</div>');
 const who=mk('ID pemain (opsional)','150px','number');const row=document.createElement('div');row.className='foot';
 const showLog=async()=>{out.textContent='Memuat…';try{const x=await G().api('/fish/log'+(who.value?'?n='+encodeURIComponent(who.value):''));out.innerHTML=x.log.length?x.log.map(l=>'<div>'+fmtD(l.t)+' · <b>#'+l.n+' '+esc(l.name)+'</b> · '+esc(l.type)+' · '+esc(l.detail)+'</div>').join(''):'Belum ada log.';}catch(e){out.textContent=e.message;}};
 row.append(who,btn('Lihat log',showLog));wrap.appendChild(row);
 if(r.sa){
  const g1=mk('ID pemain','110px','number'),g2=mk('+/- 💎','100px','number');const gr=document.createElement('div');gr.className='foot';
  gr.append(g1,g2,btn('Beri 💎',async()=>{try{const x=await G().api('/fish/give','POST',{numId:g1.value,gems:Number(g2.value)});G().toast(x.name+' sekarang '+x.gems+' 💎');}catch(e){G().toast(e.message);}}),btn('Cek profil',async()=>{out.textContent='Memuat…';try{const x=await G().api('/fish/user/'+encodeURIComponent(g1.value));const u=x.user,f=x.fish;
   out.innerHTML='<div style="font-size:14px;font-weight:900">#'+u.numId+' '+esc(u.name)+' '+(u.role?'['+esc(u.role)+']':'')+'</div>'+
   '<div>Level '+u.level+' · EXP '+u.exp+' · Koin '+u.coins+(u.premiumUntil>Date.now()?' · Premium sampai '+fmtD(u.premiumUntil):'')+'</div>'+
   '<div>💎 '+f.gems+' · Rod aktif: '+esc(f.rod)+' · Dimiliki: '+esc((f.rods||[]).join(', '))+'</div>'+
   '<div>Tas: '+f.inBag+' ikan · '+f.totalKg+' kg · nilai '+f.bagValue+' 💎</div>'+
   '<div>Per tier: '+Object.keys(f.byTier).map(k=>k+' '+f.byTier[k]).join(' · ')+'</div>'+
   '<div>Ikan terberat: '+(f.best?esc(f.best.name)+' '+f.best.kg+' kg ('+esc(f.best.rarity)+')':'-')+'</div>'+
   '<div>Total tangkap (log): '+f.caught+' · jual: '+f.sells+' · flag auto-click: '+f.flags+(f.blockedUntil>Date.now()?' · DIBLOKIR sampai '+fmtD(f.blockedUntil):'')+(f.luckPct?' · luck +'+f.luckPct+'%':'')+'</div>'+
   '<div style="margin-top:6px;font-weight:900">Aktivitas terakhir</div>'+x.recent.map(l=>'<div>'+fmtD(l.t)+' · '+esc(l.type)+' · '+esc(l.detail)+'</div>').join('');}catch(e){out.textContent=e.message;}},true));
  wrap.appendChild(gr);
 }
 wrap.appendChild(out);body.appendChild(wrap);}
function viewPanel(body){const s=st();body.innerHTML='<p style="font-weight:700">Memuat…</p>';
 G().api('/fish/admin').then(r=>{body.innerHTML='';
  const luck=document.createElement('div');luck.innerHTML='<div style="font-weight:900;font-size:15px;margin-bottom:6px">🍀 Beri Luck</div>';
  const tgt=document.createElement('input');tgt.placeholder='ID member (kosong = semua)';tgt.style.width='190px';const pct=document.createElement('input');pct.type='number';pct.placeholder='% luck';pct.value='50';pct.style.width='90px';const mins=document.createElement('input');mins.type='number';mins.placeholder='menit';mins.value='60';mins.style.width='90px';
  const go=document.createElement('button');go.className='btn';go.textContent='Terapkan';const off=document.createElement('button');off.className='btn alt';off.textContent='Matikan';
  const send=async(p)=>{try{const x=await G().api('/fish/luck','POST',{all:!tgt.value.trim(),numId:tgt.value.trim(),pct:p,minutes:Number(mins.value)||60});G().toast('Luck '+p+'% untuk '+x.target);}catch(e){G().toast(e.message);}};
  go.onclick=()=>send(Number(pct.value)||0);off.onclick=()=>send(0);const lr=document.createElement('div');lr.className='foot';lr.append(tgt,pct,mins,go,off);luck.appendChild(lr);
  const cur=r.luck&&r.luck.until>Date.now()?'Luck global aktif: +'+r.luck.pct+'% sampai '+new Date(r.luck.until).toLocaleTimeString('id-ID'):'Luck global: mati';luck.insertAdjacentHTML('beforeend','<small style="display:block;margin-top:6px;font-weight:700">'+cur+'</small>');body.appendChild(luck);
  viewTools(body,r);
  if(!r.sa){body.insertAdjacentHTML('beforeend','<p style="margin-top:14px;font-weight:700">Persentase ikan dan nilai tukar hanya bisa diubah Super Admin.</p>');return;}
  const box=document.createElement('div');box.style.marginTop='16px';box.innerHTML='<div style="font-weight:900;font-size:15px;margin-bottom:6px">🎲 Kelangkaan ikan (%)</div><small style="font-weight:700">Angka dibandingkan satu sama lain, jadi tidak harus berjumlah 100.</small>';
  const grid=document.createElement('div');grid.className='foot';const ins=r.tiers.map((t,i)=>{const w=document.createElement('label');w.style.cssText='font-size:12px;font-weight:800;color:'+(COL[t]||'#555');w.textContent=t;const i2=document.createElement('input');i2.type='number';i2.step='0.1';i2.value=r.rates[i];i2.style.cssText='display:block;width:84px';w.appendChild(i2);grid.appendChild(w);return i2;});box.appendChild(grid);
  const prev=document.createElement('div');prev.style.cssText='margin:8px 0;font-size:12px;font-weight:800';const showPrev=()=>{const v=ins.map(i=>Math.max(0,Number(i.value)||0)),t=v.reduce((a,b)=>a+b,0)||1;prev.innerHTML='Hasil nyata: '+r.tiers.map((n,i)=>'<span style="color:'+(COL[n]||'#555')+'">'+n+' '+(v[i]/t*100).toFixed(1)+'%</span>').join(' · ');};ins.forEach(i=>i.oninput=showPrev);showPrev();box.appendChild(prev);
  const only=document.createElement('button');only.className='btn alt';only.textContent='Common 100% (lainnya 0)';only.onclick=()=>{ins.forEach((i,k)=>i.value=k?0:100);showPrev();};box.appendChild(only);
  const lk=document.createElement('label');lk.style.cssText='display:block;margin-top:8px;font-weight:800;font-size:13px';const lc=document.createElement('input');lc.type='checkbox';lc.checked=r.luckRarity!==false;lk.append(lc,' Luck/rod menambah peluang ikan langka');box.appendChild(lk);
  const mk=(label,val,unit,step)=>{const d=document.createElement('div');d.className='foot';d.innerHTML='<b>'+label+'</b>';const i=document.createElement('input');i.type='number';i.step=step||'0.1';i.value=val;d.append(i,Object.assign(document.createElement('b'),{textContent:unit}));box.appendChild(d);return i;};
  const gi=mk('Jual: 1 💎 jadi',r.gemRate,'koin'),bi2=mk('Beli: 1 💎 harga',r.buyRate,'koin'),sm=mk('Nilai jual ikan',r.sellMult,'% (100 = normal)','1');
  const sv=document.createElement('button');sv.className='btn';sv.style.marginTop='10px';sv.textContent='Simpan pengaturan';sv.onclick=async()=>{try{const x=await G().api('/fish/admin','POST',{rates:ins.map(i=>Number(i.value)||0),gemRate:Number(gi.value),buyRate:Number(bi2.value),sellMult:Number(sm.value),luckRarity:lc.checked});s.rate=x.gemRate;s.buyRate=x.buyRate;s.sellMult=x.sellMult;G().toast('Tersimpan');}catch(e){G().toast(e.message);}};
  box.appendChild(sv);body.appendChild(box);}).catch(e=>{body.innerHTML='<p style="font-weight:700">'+e.message+'</p>';});}
function openShop(t){sel.clear();open(t||'jual');}
const hud=document.createElement('div');hud.id='fxHud';hud.innerHTML='<button id="fxPanelBtn" style="display:none">⚙</button><button id="zIn">＋</button><button id="zOut">－</button>';
const css2=document.createElement('style');css2.textContent='#fxHud{position:fixed;left:14px;top:178px;display:flex;flex-direction:column;gap:8px;z-index:25}#fxHud button{width:42px;height:42px;border-radius:50%;border:3px solid #fff;background:#1459b8cc;color:#fff;font:900 20px system-ui}';document.head.appendChild(css2);
(document.getElementById('game')||document.body).appendChild(hud);
let zoom=1;try{zoom=Number(localStorage.getItem('anibu_fish_zoom'))||1;}catch(e){}
function setZoom(z){zoom=Math.max(.6,Math.min(1.8,z));try{localStorage.setItem('anibu_fish_zoom',String(zoom));}catch(e){}}
document.getElementById('zIn').onclick=()=>setZoom(zoom*1.2);document.getElementById('zOut').onclick=()=>setZoom(zoom/1.2);document.getElementById('fxPanelBtn').onclick=()=>openShop('panel');
const getZoom=()=>zoom;
const lb=document.createElement('div');lb.id='luckBadge';lb.style.cssText='position:fixed;left:14px;top:112px;z-index:26;display:none;align-items:center;gap:8px;padding:6px 12px 6px 8px;border-radius:14px;border:3px solid #fff;background:#0b6b2fe6;color:#fff;font:900 13px system-ui;box-shadow:0 3px 0 #0007';
lb.innerHTML='<svg width="30" height="30" viewBox="0 0 32 32"><g fill="#5be37d" stroke="#0a3d1b" stroke-width="1.5"><circle cx="11" cy="11" r="6"/><circle cx="21" cy="11" r="6"/><circle cx="11" cy="21" r="6"/><circle cx="21" cy="21" r="6"/></g><path d="M16 17 Q17 26 22 30" stroke="#0a3d1b" stroke-width="2.5" fill="none"/></svg><div><div id="lbTxt">LUCK</div><div id="lbTime" style="font-size:12px;opacity:.9"></div></div>';
(document.getElementById('game')||document.body).appendChild(lb);
const fmtT=ms=>{const t=Math.max(0,Math.floor(ms/1000)),h=Math.floor(t/3600),m=Math.floor(t%3600/60),c=t%60;return (h?h+':'+String(m).padStart(2,'0'):m)+':'+String(c).padStart(2,'0');};
setInterval(()=>{const s=st(),now=Date.now(),g=s.luckG,m=s.luckM,ga=g&&g.until>now&&g.pct>0,ma=m&&m.until>now&&m.pct>0;if(!ga&&!ma){lb.style.display='none';return;}lb.style.display='flex';const parts=[];if(ga)parts.push('GLOBAL +'+g.pct+'%');if(ma)parts.push('KAMU +'+m.pct+'%');document.getElementById('lbTxt').textContent='LUCK '+parts.join(' · ');document.getElementById('lbTime').textContent='⏱ '+fmtT((ga?g.until:m.until)-now);},1000);
function inventory(){open('tas',[['tas','🎒 Tas'],['jual','🐟 Jual']]);}
function fishIndex(){open('idx',[['idx','📖 Indeks']]);}
function cancel(){resetCastUi();}
return {getZoom,presence,rodDraw,rodTip,cast,chargeStart,chargeEnd,tug,cancel,reel,hotbar,pose,heldDraw,syncFx,openShop,inventory,fishIndex,touch,fmtKg,keyOf,kgOf,hero,rodNow,BASE,RODS};
})();
