// Original compass and trident mark. Render at 3x before sampling to PNG.
const fs=require('node:fs'),{deflateSync}=require('node:zlib');
function u32(n){const b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function chunk(type,data){
 const t=Buffer.concat([Buffer.from(type),data]);let crc=-1;
 for(const b of t){crc^=b;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}
 return Buffer.concat([u32(data.length),t,u32(~crc)])
}
function pixel(x,y){
 const a=Math.abs(x),r=Math.hypot(x,y),angle=Math.atan2(x,-y);
 const gold=0.5+0.5*Math.sin(6*x+3*y);
 const tine=(d,h)=>y>=h&&y<h+.18&&Math.abs(a-d)<(y-h)*.55;
 const mark=tine(0,-.53)||tine(.32,-.393)||(a<.043&&y>-.41&&y<.48-a)||
 (a<.135&&Math.abs(y-.219)<.029)||(a>.282&&a<.358&&y>-.27&&y<-.116)||
 (y>=-.14&&y<.15&&Math.abs(Math.hypot(a,(y+.14)*1.25)-.32)<.038);
 if(mark||Math.abs(r-.735)<.017||Math.abs(r-.677)<.006||(r>.578&&r<.66&&Math.cos(4*angle)>.95+(r-.578)*.6)||(r>.62&&r<.66&&Math.cos(48*angle)>.87))
 return [255,187+63*gold,77+135*gold];
 const glow=Math.max(0,1-r);
 return [3+7*glow,14+43*glow,26+57*glow]
}
for(const n of [192,512]){
 const rows=Buffer.alloc(n*(1+3*n));
 for(let j=0;j<n;j++)for(let i=0;i<n;i++){
  const sum=[0,0,0];
  for(let v=0;v<3;v++)for(let u=0;u<3;u++){
   const p=pixel(2*(i+(u+.5)/3)/n-1,2*(j+(v+.5)/3)/n-1);
   for(let k=0;k<3;k++)sum[k]+=p[k]
  }
  for(let k=0;k<3;k++)rows[j*(1+3*n)+1+3*i+k]=Math.round(sum[k]/9)
 }
 fs.writeFileSync('outputs/trident-'+n+'.png',Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u32(n),u32(n),Buffer.from([8,2,0,0,0])])),chunk('IDAT',deflateSync(rows)),chunk('IEND',Buffer.alloc(0))]))
}
