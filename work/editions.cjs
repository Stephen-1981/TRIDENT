const fs=require('node:fs');
const traits=require('./compass.js');
const out='outputs/compasses';
fs.mkdirSync(out,{recursive:true});
const art=fs.readFileSync('work/compass.js','utf8');
const names=['Safe Harbour','True North','Silent Running','Fair Shares','Tide Watch','Steady Helm','Golden Shellback'];
names.forEach((name,id)=>{
 const key=String(id+1).padStart(2,'0');
 const metadata={name:'TRIDENT • '+name,description:'Series 01. The equator meets the International Date Line. Artwork preview only. No token issued.',animation_url:key+'.html',attributes:[...['Metal','Gemstone','Insignia'].map((trait_type,j)=>({trait_type,value:traits[id][j]})),{trait_type:'Edition',value:name},{trait_type:'Latitude',value:'00° 00′'},{trait_type:'Longitude',value:'180° 00′'}]};
 fs.writeFileSync(out+'/'+key+'.json',JSON.stringify(metadata,null,2));
 fs.writeFileSync(out+'/'+key+'.html',`<!doctype html><html lang=en><title>TRIDENT | ${name}</title><meta name=viewport content="width=device-width, initial-scale=1"><meta charset=utf-8><style>body{margin:0;background:#030a12;display:grid;place-items:center;height:100dvh}canvas{width:min(100vw,100dvh);height:min(100vw,100dvh);touch-action:none;cursor:grab}button{background:#071627;color:#ffe3a0;border:1px solid #b7874f;border-radius:30px;font:15px Georgia;padding:11px 17px}nav[hidden]{display:none}nav{position:fixed;bottom:2%;right:2%;display:flex;gap:8px}button{cursor:pointer;min-width:72px;min-height:44px;background:#071627da;border-color:#987842}</style><canvas width=1024 height=1024 aria-label="${name} • ${traits[id].slice(0,3).join(", ")} • 0° latitude, 180° longitude. Drag to rotate."></canvas><nav><button>Pause</button><button id="flip">Flip</button></nav><script>${art}
const canvas=document.querySelector('canvas'),button=document.querySelector('button'),ctrl=compass(canvas,${id},location.hash==='#still');
if(location.hash==='#still')button.parentElement.hidden=true;
canvas.onstate=on=>button.textContent=on?'Pause':'Spin';
canvas.onstate(ctrl.running());button.onclick=ctrl.toggle;document.getElementById('flip').onclick=ctrl.flip;</script></html>`);
});
