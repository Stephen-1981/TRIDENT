function compass(canvas,id,still=false){
 const ctx=canvas.getContext('2d'),tau=2*Math.PI, accent=['#41eac4','#42dbff','#bd99ff','#ff937b','#57bfff','#ffd05e','#ffdd83'][id];
 const names=['SAFE HARBOUR','TRUE NORTH','SILENT RUNNING','FAIR SHARES','TIDE WATCH','STEADY HELM','GOLDEN SHELLBACK'];
 const gold=['#4b220a','#bc681e','#ffdf80','#fffacb','#e59a39','#864715','#ffe6a2','#a5550b','#ffd673','#fff8c9','#b3671e','#522307'];
 const grad=(g,a)=>{a.forEach((v,i)=>g.addColorStop(i/(a.length-1),v));return g};
 const make=()=>{const el=document.createElement('canvas');el.width=el.height=1024;return el};
 const bg=make(),b=bg.getContext('2d');
 b.fillStyle=grad(b.createRadialGradient(512,475,1,512,512,660),['#124359','#062239','#020c1c','#010813']);b.fillRect(0,0,1024,1024);
 b.translate(512,512);
 for(let i=0;i<240;i++){const a=i*2.39996,r=414+260*((i*73)%239)/239;b.fillStyle=i%3?'#fad58977':accent+'88';b.beginPath();b.arc(r*Math.cos(a),r*Math.sin(a),i%13===0?2.4:1,0,tau);b.fill()}
 for(let i=0;i<4;i++){b.strokeStyle=i===1?'#eab96554':'#6293ab36';b.lineWidth=1.4;b.beginPath();b.arc(0,0,[438,455,461,505][i],0,tau);b.stroke()}
 for(let i=0;i<120;i++){b.rotate(tau/120);b.fillStyle=i%5?'#658d9e77':'#ffdb84a8';b.fillRect(-1,458,2,i%5?6:15)}
 function face(reverse){
 const tex=make(),c=tex.getContext('2d');c.translate(512,512);
 const brass=grad(c.createConicGradient(-1.2,0,0),gold),bright=grad(c.createLinearGradient(-260,-350,200,370),gold.slice(1,-1)),ink='#041326';
 function disc(r,color,stroke,w=1){c.beginPath();c.arc(0,0,r,0,tau);if(color){c.fillStyle=color;c.fill()}if(stroke){c.strokeStyle=stroke;c.lineWidth=w;c.stroke()}}
 function line(x,y,u,v,col,w=1){c.beginPath();c.moveTo(x,y);c.lineTo(u,v);c.strokeStyle=col;c.lineWidth=w;c.stroke()}
 function poly(pts,col){c.beginPath();pts.forEach(([x,y])=>c.lineTo(x,y));c.closePath();c.fillStyle=col;c.fill()}
 function label(t,x,y,size,col='#ffe5a0'){c.font='bold '+size+'px Georgia';c.textAlign='center';c.textBaseline='middle';c.fillStyle=col;c.fillText(t,x,y)}
 function around(txt,r,interval,lower=false){c.save();let sign=lower?-1:1;c.rotate(-sign*(txt.length-1)*interval/2);for(const ch of txt){label(ch,0,-sign*r,28);c.rotate(sign*interval)}c.restore()}
 disc(509,brass,'#ffe39c',4);disc(498,'#522b10');disc(494,brass);
 for(let j=0;j<240;j++){c.rotate(tau/240);line(0,-492,0,-475,'#512701a6',4);line(2,-492,2,-475,'#fff9c970',2)}
 disc(475,ink,'#ffdf86',4);disc(469,brass);disc(457,ink,'#3e1e0b',4);
 disc(451,'#071929','#f6c06f',2);disc(396,null,'#9c6731',3);
 around('T R I D E N T',423,.096);around(names[id],425,.074,true);
 for(let side of [-1,1]){c.save();c.translate(side*424,0);disc(19,bright);disc(14,accent,'#271708',3);disc(9,'#03132170');disc(4,'#fff8cf');c.restore()}
 for(let j=0;j<72;j++){c.rotate(tau/72);if(Math.abs(Math.cos((j+1)*tau/72))<.74&&Math.abs(Math.sin((j+1)*tau/72))<.99)poly([[0,-435],[5,-422],[0,-409],[-5,-422]],bright)}
 disc(389,brass);disc(374,grad(c.createRadialGradient(-80,-120,20,0,0,400),['#124257','#08273c','#020e21']),'#462507',4);
 for(let j=0;j<180;j++){c.rotate(tau/180);line(0,-368,0,j%5===4?-340:-355,j%5===4?'#ffdf88':'#bb8a45',j%5===4?4:2)}
 disc(333,null,'#c89042',2);
 if(!reverse){
 for(let i=0;i<36;i++){c.save();c.rotate(tau*i/36);if(i%9)label(String(i*10),0,-312,15,'#ebc482');c.restore()}
 disc(283,null,'#e6b55980',2);disc(223,null,'#e6b55980',2);
 for(let n=1;n<5;n++){c.strokeStyle='#7ecbc848';c.lineWidth=1.6;c.beginPath();c.ellipse(0,0,n*53,222,0,0,tau);c.stroke();c.beginPath();c.ellipse(0,0,222,n*53,0,0,tau);c.stroke()}
 for(let i=0;i<32;i++){c.rotate(tau/32);line(0,-65,0,-283,'#dcbe7659',1.6)}
 for(let group of [1,2,4,0])for(let j=0;j<16;j++){
 if((j%2?1:j%4?2:j%8?4:0)!==group)continue;
 c.save();c.rotate(j*tau/16);let r=group===1?159:group===2?223:276,w=group===1?17:group===2?38:55;
 poly([[0,-r-5],[w+4,-42],[0,-18],[-w-4,-42]],'#050e1d');
 poly([[0,-r],[w,-44],[0,-24],[-w,-44]],'#fee9a7');
 poly([[0,-r+6],[w-4,-46],[0,-25]],group===0?'#098b9b':'#965016');
 poly([[0,-r+6],[-w+4,-46],[0,-25]],group===0?accent:bright);
 line(0,-r,0,-24,'#fff4ce',2);c.restore()
 }
 ['N','E','S','W'].forEach((v,i)=>label(v,311*Math.sin(i*tau/4),-311*Math.cos(i*tau/4),43,i?'#ffdf93':accent));
 disc(75,brass,'#512a09',5);disc(61,ink,'#ffe192',4);disc(52,null,'#b78340',2);
 c.strokeStyle=accent;c.lineWidth=7;c.beginPath();c.moveTo(0,36);c.lineTo(0,-34);c.moveTo(-23,-20);c.quadraticCurveTo(-28,18,0,10);c.quadraticCurveTo(28,18,23,-20);c.stroke();
 for(let x of [-23,0,23]){let y=x?-29:-43;poly([[x,y],[x-8,y+16],[x+8,y+16]],'#ffdf92')}
 }else{
 disc(308,null,brass,5);disc(300,null,'#d2994d',2);
 for(let i=0;i<6;i++){c.strokeStyle='#5194a580';c.lineWidth=2;c.beginPath();c.ellipse(0,0,48*i+4,291,0,0,tau);c.stroke();c.beginPath();c.ellipse(0,0,291,48*i+4,0,0,tau);c.stroke()}
 line(-299,0,299,0,'#fdda8a',5);line(0,-299,0,299,'#fdda8a',5);
 for(let s of [-1,1]){c.fillStyle='#041726';c.fillRect(-225,100*s-57,450,114);label(s<0?'LAT   00° 00′':'LON   180° 00′',0,s*100,47)}
 disc(27,brass);disc(16,accent);label('EQUATOR',0,-207,25);label('DATE LINE',0,207,23)
 }
 return tex
 }
 const front=face(false),back=face(true);
 const rib=make(),r=rib.getContext('2d');
 r.fillStyle=grad(r.createLinearGradient(0,78,0,946),gold);r.fillRect(0,0,1024,1024);
 for(let y=0;y<1024;y+=10){r.fillStyle='#3211007a';r.fillRect(0,y,1024,3)}
 let a=.18,playing=!still&&!matchMedia('(prefers-reduced-motion: reduce)').matches,prev=0,raf,drag=null;
 function draw(){
 ctx.setTransform(canvas.width/1024,0,0,canvas.height/1024,0,0);ctx.drawImage(bg,0,0);ctx.translate(512,512);
 const cs=Math.cos(a),sn=Math.sin(a),x=424*Math.abs(cs),z=36*sn*(cs<0?-1:1);
 ctx.save();ctx.rotate(-.07*Math.sin(a));
 ctx.save();ctx.beginPath();ctx.ellipse(0,0,x+Math.abs(z),424,0,0,tau);ctx.shadowBlur=45;ctx.shadowColor='#ffbb4c70';ctx.fillStyle='#bf762d';ctx.fill();ctx.restore();
 for(let j=0;j<260;j++){
 let t1=Math.PI*j/260,t2=Math.PI*(j+1)/260,y=-424*Math.cos(t1),yy=-424*Math.cos(t2),w=x*Math.sin(t1);
 ctx.drawImage(rib,0,y+512,1024,Math.max(1,yy-y),-w-Math.abs(z),y,2*(w+Math.abs(z)),yy-y+1.2)
 }
 if(x>.1){
 ctx.save();ctx.translate(z,0);ctx.scale(x/512,424/512);ctx.drawImage(cs>=0?front:back,-512,-512);
 ctx.beginPath();ctx.arc(0,0,508,0,tau);ctx.clip();
 let pos=sn*810;ctx.rotate(-.32);ctx.fillStyle=grad(ctx.createLinearGradient(pos-230,0,pos+230,0),['#fff0c000','#fffde536','#fff0c000']);ctx.fillRect(-800,-800,1600,1600);
 ctx.fillStyle='rgba(21,8,0,'+(.48*(1-Math.abs(cs)))+')';ctx.fillRect(-800,-800,1600,1600);ctx.restore()
 }ctx.restore()
 }
 function loop(t){if(!canvas.isConnected||!playing)return;if(prev)a+=Math.min(60,t-prev)*.001*(.36+1.18*Math.sin(a)**2);prev=t;draw();raf=requestAnimationFrame(loop)}
 function play(on){playing=on;prev=0;cancelAnimationFrame(raf);if(on)raf=requestAnimationFrame(loop);if(canvas.onstate)canvas.onstate(playing)}
 canvas.onpointerdown=e=>{drag=[e.clientX,a];canvas.setPointerCapture(e.pointerId);play(false)};
 canvas.onpointermove=e=>{if(drag){a=drag[1]+(e.clientX-drag[0])*.017;draw()}};
 canvas.onpointerup=canvas.onpointercancel=()=>drag=null;
 draw();play(playing);
 return {play,toggle:()=>play(!playing),running:()=>playing,flip:()=>{play(false);a=Math.cos(a)>=0?Math.PI:0;draw()}}
}
