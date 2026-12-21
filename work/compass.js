// A turned brass case, recessed enamel dial and raised compass rose.
// Dimensions are local instrument units. All maps are drawn once, on device.
function compass(canvas,id,still=false){
 const ctx=canvas.getContext('2d'), tau=2*Math.PI;
 const themes=[
  ['SAFE HARBOUR','#71ffbc','#008564','#043431'],
  ['TRUE NORTH','#9cf8ff','#1099b9','#052b48'],
  ['SILENT RUNNING','#e2cfff','#834ec9','#221338'],
  ['FAIR SHARES','#ffd2ba','#c34539','#471424'],
  ['TIDE WATCH','#92d5ff','#2068c4','#081b40'],
  ['STEADY HELM','#ffca9b','#d26720','#461e13'],
  ['GOLDEN SHELLBACK','#fff0b8','#de9b36','#092c40']
 ];
 const [name,light,hue,base]=themes[id],ink='#030d17',ivory='#fff0c7';
 const grad=(g,colors)=>{colors.forEach((v,i)=>g.addColorStop(i/(colors.length-1),v));return g};
 const metal=['#532607','#e7b770','#fff7d8','#cc8535','#764015','#4b240d','#c88735','#ffdd91','#fffcec','#e7bf78','#9f5820','#60300c','#e1a34e','#fff3bd','#fffbdd','#dc9c48','#79410e','#532607'];
 const surface=(size=1024)=>{const el=document.createElement('canvas');el.width=el.height=size;return el};
 let seed=711;
 const rnd=()=>((seed=Math.imul(seed,1664525)+1013904223>>>0)/4294967296);
 const bg=surface(),b=bg.getContext('2d');
 b.translate(512,512);
 b.fillStyle=grad(b.createRadialGradient(-40,-60,0,0,0,571),[base,base,'#0a2334','#030a12']);
 b.fillRect(-512,-512,1024,1024);
 for(let i=0;i<900;i++){
  const a=tau*rnd(),d=305+450*rnd(),x=Math.cos(a)*d,y=Math.sin(a)*d;
  b.fillStyle=i%2?'#ffdc93':'#b6e8fb';b.globalAlpha=.05+.6*rnd()**4;
  b.beginPath();b.arc(x,y,.3+2.5*rnd()**6,0,tau);b.fill()
 }
 b.globalAlpha=1;
 for(const r of [477,483,540]){
  b.strokeStyle='#c9b07838';b.lineWidth=1;b.beginPath();b.arc(0,0,r,0,tau);b.stroke()
 }
 function texture(reverse=false,raised=false){
  const el=surface(),c=el.getContext('2d');c.translate(512,512);
  const lin=(x,y,u,v,colors)=>grad(c.createLinearGradient(x,y,u,v),colors);
  const radial=(x,y,r,colors)=>grad(c.createRadialGradient(x,y,0,0,0,r),colors);
  const turn=(a=0)=>grad(c.createConicGradient(a,0,0),metal);
  const brass=turn(.32), gold=lin(-150,-320,190,300,['#fffbdf','#eebd67','#99521c','#ffe5a2','#fff9d6','#c77f2c','#fff5bf']);
  function disc(r,col,edge,w=1){c.beginPath();c.arc(0,0,r,0,tau);if(col){c.fillStyle=col;c.fill()}if(edge){c.strokeStyle=edge;c.lineWidth=w;c.stroke()}}
  function line(x,y,X,Y,col,w=1){c.beginPath();c.moveTo(x,y);c.lineTo(X,Y);c.strokeStyle=col;c.lineWidth=w;c.stroke()}
  function poly(points,col,stroke,w=1){c.beginPath();for(const p of points)c.lineTo(...p);c.closePath();c.fillStyle=col;c.fill();if(stroke){c.strokeStyle=stroke;c.lineWidth=w;c.stroke()}}
  function text(t,x,y,size,col=ivory,font='Georgia'){c.fillStyle=col;c.font='bold '+size+'px '+font;c.textAlign='center';c.textBaseline='middle';c.fillText(t,x,y)}
  function bevel(r,w,angle=0){
   disc(r,turn(angle),'#ffeab2',1.2);disc(r-w*.22,turn(angle+1.28));disc(r-w*.72,turn(angle-.27));disc(r-w,'#271406','#522707',1)
  }
  function gem(x,y,r){
   c.save();c.translate(x,y);bevel(r,4,.4);disc(r-4,ink);
   const pt=(i,l)=>[Math.sin(tau*i/10)*l,-Math.cos(tau*i/10)*l];
   const facets=[ivory,light,hue,base,light,hue,'#fffbe4',hue,base,light];
   for(let i=0;i<10;i++){
    poly([pt(i,r-5),pt(i+1,r-5),pt(i+.5,r*.47)],facets[i]);
    poly([pt(i,r-5),pt(i-.5,r*.47),pt(i+.5,r*.47)],facets[(i+4)%10])
   }
   poly(Array.from({length:10},(_,i)=>pt(i+.5,r*.48)),lin(-r/2,-r/2,r/2,r/2,[light,hue,base,light]));
   c.restore()
  }
  function arcTitle(t,step,bottom=false){
   const dir=bottom?-1:1;
   c.save();c.rotate(-dir*(t.length-1)*step/2);
   for(const ch of t){
    text(ch,1,-dir*422+2,32,'#000');text(ch,0,-dir*422,32,'#ffe3a4');c.rotate(step*dir)
   }
   c.restore()
  }
  if(raised){
   // Independent facets, tapered shoulders and enamel channels on each point.
   for(const tier of [1,2,0])for(let i=0;i<16;i++){
    if((i%2?1:i%4?2:0)!==tier)continue;
    const len=tier===1?169:tier===2?236:277,w=tier===1?15:tier===2?33:54;
    c.save();c.rotate(i*tau/16);
    const shine=Math.cos(i*tau/16+.5)>0;
    const sun=lin(0,-len,0,-35,shine?['#fffbe2','#fde3a7','#bb742a','#ffeec0','#b78142']:['#ba7535','#fff4c9','#ffcf72','#bd712d','#ffedba']);
    const shade=lin(0,-len,0,-30,['#d09746','#4a2108','#965425','#361905','#d5933d']);
    poly([[0,-len-3],[w+4,-57],[0,-23],[-w-4,-57]],'#071421','#1d0d02',3);
    poly([[0,-len],[w,-57],[0,-25],[-w,-57]],sun,'#fff3c1',2);
    poly([[0,-len+2],[w-2,-57],[0,-25]],shade);
    if(!tier){
     poly([[0,-len+36],[-w+12,-67],[0,-86]],lin(0,-len,0,-64,[light,hue,base,hue]),'#ffc97a',2);
     poly([[0,-len+36],[w-12,-67],[0,-86]],lin(0,-len,0,-64,[hue,base,ink,base]),'#b88639',1.5)
    }
    line(0,-len,0,-70,ivory,2);
    c.restore()
   }
   bevel(85,13,-.9);disc(71,radial(-33,-48,72,[base,'#031220','#020712']),'#ffdc90',2);
   disc(63,null,'#d5a45b',1.4);
   const mark=new Path2D('M0 -52 L13 -25 L5 -30 L5 4 Q30 3 30 -19 L22 -14 L34 -40 L45 -14 L38 -20 Q39 11 5 14 L5 20 L13 20 L13 26 L5 26 L5 41 L0 49 L-5 41 L-5 26 L-13 26 L-13 20 L-5 20 L-5 14 Q-39 11 -38 -20 L-45 -14 L-34 -40 L-22 -14 L-30 -19 Q-30 3 -5 4 L-5 -30 L-13 -25Z');
   c.fillStyle=lin(-28,-45,24,42,['#ffe7a6','#c58129','#fffce4','#e9a44a','#fff5bb']);c.fill(mark);c.strokeStyle=ivory;c.lineWidth=1;c.stroke(mark);
   return el
  }
  bevel(509,14,.45);disc(495,brass);
  for(let j=0;j<180;j++){
   c.rotate(tau/180);
   poly([[-8,-494],[0,-495],[4,-468],[-5,-469]],'#fff5c188');
   poly([[0,-495],[8,-494],[12,-469],[4,-468]],'#4618009c');
   line(-7,-493,-3,-470,'#fffad7c0',1.9)
  }
  bevel(470,13,-1.1);
  disc(457,lin(-160,-460,245,420,['#051220','#17364a','#030d17','#081622','#20374a','#030b14']),'#190d05',4);
  disc(450,null,brass,2);disc(394,null,brass,2);
  arcTitle('TRIDENT',.124);arcTitle(name,.079,true);
  for(let s of [-1,1]){
   c.save();c.scale(s,1);
   for(let j=0;j<2;j++){
    c.save();c.scale(1,j?-1:1);
    c.beginPath();c.arc(0,0,422,.109,.715);c.strokeStyle=gold;c.lineWidth=2;c.stroke();
    for(let k=0;k<9;k++){
     c.save();c.rotate(.151+k*.063);let z=13-k*.72;
     poly([[422,0],[422-z,-8],[421,-16]],gold);poly([[422,0],[422+z,-8],[423,-16]],gold);c.restore()
    }c.restore()
   }c.restore();gem(422*s,0,27)
  }
  bevel(389,15,.9);
  disc(373,radial(-80,-160,386,[hue,base,'#05111e','#010710']),'#bf8b44',2);
  // Guilloché rosette cut into the enamel.
  for(let i=0;i<144;i++){
   c.rotate(tau/144);c.strokeStyle=i%2?'#ffe5aa40':'#011023bb';c.lineWidth=1.45;
   c.beginPath();c.ellipse(0,-151,55,123,0,0,tau);c.stroke()
  }
  disc(281,null,brass,2.4);disc(274,null,'#dbc185b0',1);
  for(let j=0;j<180;j++){c.rotate(tau/180);const big=(j+1)%5===0;line(0,-365,0,big?-345:-355,big?'#ffe6a4':'#bb9559',big?4:1.6)}
  disc(338,null,'#b27d39',1.6);
  if(!reverse){
   for(let j=0;j<24;j++){
    c.save();c.rotate(tau*j/24);
    if(j%6)text(String(j*15),0,-311,19,'#d6ba85','Arial');
    c.restore()
   }
   for(let i=0;i<32;i++){
    c.rotate(tau/32);line(0,-134,0,-271,'#f1cf7880',1.1);
    if(i%2===0)poly([[0,-274],[4,-263],[0,-252],[-4,-263]],ivory)
   }
   disc(193,null,brass,2);disc(188,null,'#b98e4b',1);
   ['N','E','S','W'].forEach((v,i)=>text(v,309*Math.sin(i*tau/4),-309*Math.cos(i*tau/4),45,i?ivory:light))
  }else{
   disc(269,radial(-80,-130,305,[base,'#061729','#020b15']),gold,3);
   for(let j=1;j<=6;j++){
    for(let t of [0,Math.PI/2]){c.strokeStyle='#88c9d363';c.lineWidth=1.5;c.beginPath();c.ellipse(0,0,268*Math.sin(j*Math.PI/14),268,t,0,tau);c.stroke()}
   }
   for(let j=0;j<48;j++){c.rotate(tau/48);poly([[0,-320],[4,-309],[0,-298],[-4,-309]],brass)}
   line(-276,0,276,0,ivory,3);line(0,-267,0,267,gold,3);
   for(const s of [-1,1]){
    c.fillStyle=lin(-221,0,221,0,['#03121c00','#041422','#041422','#041422','#041422','#041422','#03121c00']);c.fillRect(-220,127*s-73,440,146);
    text(s<0?'L A T I T U D E':'L O N G I T U D E',0,s*127-35,21,'#e5b870','Arial');
    text(s<0?'00° 00′':'180° 00′',0,s*127+24,64)
   }
   for(let j=0;j<4;j++){c.rotate(Math.PI/2);poly([[0,-62],[10,-14],[-10,-14]],gold)}
   gem(0,0,31)
  }
  return el
 }
 const front=texture(),back=texture(true),rose=texture(false,true);
 const rib=surface(),r=rib.getContext('2d');
 r.fillStyle=grad(r.createLinearGradient(0,0,0,1024),metal);r.fillRect(0,0,1024,1024);
 for(let i=0;i<144;i++){
  const y=512-512*Math.cos(i*Math.PI/144),h=512-512*Math.cos((i+1)*Math.PI/144)-y;
  r.fillStyle='#351100a8';r.fillRect(162,y,700,h*.45);r.fillStyle='#fff7bb61';r.fillRect(162,y+h*.47,700,h*.26)
 }
 r.fillStyle=grad(r.createLinearGradient(0,0,1024,0),['#3e1806','#ffeeaa88','#412107ee','#a5540800','#fff6bc22','#00000000','#61350baa','#fff1b2aa','#381700']);r.fillRect(0,0,1024,1024);
 const reduce=matchMedia('(prefers-reduced-motion: reduce)').matches;
 let a=.12,playing=!still&&!reduce,prev=0,raf,drag=null;
 function draw(){
  ctx.setTransform(canvas.width/1024,0,0,canvas.height/1024,0,0);ctx.drawImage(bg,0,0);ctx.translate(512,512);
  const cs=Math.cos(a),sn=Math.sin(a),x=435*Math.abs(cs),z=41*sn*(cs<0?-1:1);
  ctx.save();ctx.rotate(-.054*sn);
  // Project the visible cylindrical wall one longitudinal strip at a time.
  if(Math.abs(z)>.05){
   ctx.save();ctx.beginPath();
   const edgeRadius=x*.994;
   ctx.ellipse(-z,0,edgeRadius,433,0,-Math.PI/2,Math.PI/2,z>0);
   ctx.ellipse(z,0,edgeRadius,433,0,Math.PI/2,-Math.PI/2,z>0);
   ctx.closePath();ctx.clip();
   for(let j=0;j<200;j++){
    const h=Math.PI/200,mid=(j+.5)*h,y=-433*Math.cos(j*h),hh=-433*Math.cos((j+1)*h)-y;
    const edge=-Math.sign(z)*x*Math.sin(mid)*.994;
    ctx.drawImage(rib,0,j*5.11,1024,5.12,edge-Math.abs(z)-1,y,2*Math.abs(z)+2,hh+.95)
   }
   ctx.restore()
  }
  if(x>.1){
   ctx.save();ctx.translate(z,0);ctx.scale(x/512,435/512);ctx.drawImage(cs>=0?front:back,-512,-512);
   ctx.beginPath();ctx.arc(0,0,509,0,tau);ctx.clip();
   if(cs>=0){
    const lift=20*sn/Math.max(.12,cs);
    ctx.save();ctx.beginPath();ctx.arc(0,0,373,0,tau);ctx.clip();
    ctx.shadowColor='#000c';ctx.shadowOffsetX=4;ctx.shadowOffsetY=9;ctx.shadowBlur=11;
    ctx.drawImage(rose,lift-512,-512);ctx.restore()
   }
   ctx.fillStyle='rgba(10,6,2,'+(.5*(1-Math.abs(cs)))+')';ctx.fillRect(-520,-520,1040,1040);
   const pos=sn*870*(cs<0?-1:1);
   ctx.rotate(-.53);
   ctx.globalCompositeOperation='screen';
   ctx.fillStyle=grad(ctx.createLinearGradient(pos-440,0,pos+170,0),['#fad79700','#ffebb307','#fff6ca24','#ffefbf09','#fffffe00']);
   ctx.fillRect(-600,-600,1200,1200);
   // A narrow reflection travels along the polished rim as it turns.
   const theta=-2.04+sn*1.18;
   for(let k=0;k<2;k++){
    const dir=theta+k*Math.PI;
    ctx.save();ctx.translate(Math.cos(dir)*465,Math.sin(dir)*465);
    ctx.globalAlpha=.15+.72*Math.pow(Math.max(0,Math.cos(a*4+.45+k)),6);
    ctx.fillStyle=grad(ctx.createRadialGradient(0,0,0,0,0,62),['#fffdeb','#ffe7a77a','#ffac5000']);ctx.fillRect(-62,-62,124,124);
    ctx.rotate(dir*.4);
    ctx.fillStyle='#fff8cf';ctx.beginPath();
    for(let i=0;i<8;i++){const l=i%2?1.8:i%4?15:29;ctx.lineTo(Math.cos(i*tau/8)*l,Math.sin(i*tau/8)*l)}
    ctx.fill();ctx.restore()
   }
   ctx.globalCompositeOperation='source-over';
   ctx.beginPath();ctx.arc(0,0,375,0,tau);ctx.clip();
   ctx.fillStyle=grad(ctx.createRadialGradient(-35,-930,520,-35,-930,785),['#e3f8ff27','#caeaff11','#c2ebff00']);ctx.fillRect(-500,-500,1000,1000);
   ctx.restore()
  }
  ctx.restore()
 }
 function loop(t){
  if(!canvas.isConnected||!playing)return;
  if(!prev||t-prev>=30){
   if(prev)a+=Math.min(70,t-prev)*.001*(.29+1.65*Math.sin(a)**2);
   prev=t;draw()
  }
  raf=requestAnimationFrame(loop)
 }
 function play(on){playing=on;prev=0;cancelAnimationFrame(raf);if(on)raf=requestAnimationFrame(loop);if(canvas.onstate)canvas.onstate(playing)}
 canvas.onpointerdown=e=>{drag=[e.clientX,a];canvas.setPointerCapture(e.pointerId);play(false)};
 canvas.onpointermove=e=>{if(drag){a=drag[1]+(e.clientX-drag[0])*tau/Math.max(260,canvas.clientWidth);draw()}};
 canvas.onpointerup=canvas.onpointercancel=()=>drag=null;
 draw();play(playing);
 return {play,toggle:()=>play(!playing),running:()=>playing,flip:()=>{
  play(false);
  const from=a,delta=Math.PI*(Math.floor(a/Math.PI+.5)+1)-from;
  if(reduce){a+=delta;draw();return}
  const start=performance.now();
  function animate(t){const p=Math.min(1,Math.max(0,(t-start)/820));a=from+delta*(.5-.5*Math.cos(Math.PI*p));draw();if(p<1)raf=requestAnimationFrame(animate)}
  raf=requestAnimationFrame(animate)
 }}
}
