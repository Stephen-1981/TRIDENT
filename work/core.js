'use strict';
function split(total,n){
 if(!Number.isInteger(n)||n<1||n>12) throw Error("Choose 1 to 12 requests.");
 if(!/^(0|[1-9]\d{0,7})(\.\d{1,6})?$/.test(total)) throw Error("Enter up to eight digits and six decimal places.");
 const [a,b='']=total.split('.'), units=BigInt(a+b.padEnd(6,'0')), count=BigInt(n);
 if(units<count) throw Error("Allow at least 0.000001 NPT per request.");
 return Array.from({length:n},(_,i)=>{
 const x=units/count+(BigInt(i)<units%count?1n:0n);
 return (x/1000000n+'.'+String(x%1000000n).padStart(6,'0')).replace(/\.?0+$/,'');
 });
}
function address(s){
 if(typeof s!=='string'||s.length!==3482||!/^nolgar1[023456789acdefghjklmnpqrstuvwxyz]+$/.test(s))throw Error('Expected a full regtest generation address.');
 let c=1;
 const step=v=>{const top=c>>>25;c=((c&33554431)<<5)^v;
 [0x3b6a57b2,0x26508e6d,0x1ea119fa,0x3d4233dd,0x2a1462b3].forEach((g,i)=>{if(top>>i&1)c^=g})};
 for(const x of 'nolgar')step(x.charCodeAt(0)>>5);
 step(0);for(const x of 'nolgar')step(x.charCodeAt(0)&31);
 for(const x of s.slice(7))step('qpzry9x8gf2tvdw0s3jn54khce6mua7l'.indexOf(x));
 if(c!==0x2bc830a3)throw Error('Invalid address checksum.');
 return s;
}
function payload(s){return 'NPT:'+address(s).toUpperCase()}
if(typeof module!=='undefined')module.exports={split,address,payload};
