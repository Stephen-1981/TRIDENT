'use strict';
const fs=require('node:fs'),os=require('node:os'),path=require('node:path'),https=require('node:https'),crypto=require('node:crypto'),assert=require('node:assert/strict'),{spawn,execFileSync}=require('node:child_process');
const {verifier}=require('../protocol.cjs');
const root=fs.mkdtempSync(path.join(os.tmpdir(),'trident-owner-dry-'));
const write=(n,x)=>fs.writeFileSync(path.join(root,n),typeof x==='string'?x:JSON.stringify(x),{mode:0o600,flag:'wx'});
const paymentAddress='nolgar1'+'b'.repeat(100),recipient='nolgar1'+'a'.repeat(100),first='c'.repeat(80),tip='d'.repeat(80),final='e'.repeat(80);
function cp(h,t){write('blocks-'+h+'.json',{jsonrpc:'2.0',id:73,result:{blocks:Array(h).fill({})}});write('checkpoint-'+h+'.json',{network:'regtest',height:h,first,tip:t,address:paymentAddress,recipient})}
let child;
async function main(){
 cp(2,tip);
 execFileSync('openssl',['req','-x509','-newkey','rsa:2048','-nodes','-days','1','-subj','/CN=fixture','-addext','subjectAltName=IP:127.0.0.1','-addext','basicConstraints=critical,CA:TRUE','-keyout',path.join(root,'tls-good.key'),'-out',path.join(root,'tls-good.crt')],{stdio:'ignore'});
 for(const n of ['tls-good.key','tls-good.crt'])fs.chmodSync(path.join(root,n),0o600);
 child=spawn(process.execPath,['sync-lab/owner-service/relay.cjs',root],{stdio:'ignore'});
 for(let i=0;i<30&&!fs.existsSync(path.join(root,'pair.envelope'));i++){assert.equal(child.exitCode,null);await new Promise(r=>setTimeout(r,100))}
 const fields=Object.fromEntries(fs.readFileSync(path.join(root,'pair.envelope'),'utf8').trim().split('\n').slice(1).map(x=>[x.slice(0,x.indexOf('=')),x.slice(x.indexOf('=')+1)]));
 const pub=crypto.createPublicKey({key:Buffer.from(fields.signingKey,'base64'),format:'der',type:'spki'}),v=verifier(pub);
 function post(url,data,auth){
  return new Promise((resolve,reject)=>{const raw=Buffer.from(JSON.stringify(data)),headers={'content-type':'application/json','content-length':raw.length};if(auth)headers.authorization=auth;
   const r=https.request({hostname:'127.0.0.1',port:19473,path:url,method:'POST',ca:fs.readFileSync(path.join(root,'tls-good.crt')),headers},res=>{const chunks=[];res.on('data',b=>chunks.push(b));res.on('end',()=>resolve({status:res.statusCode,body:JSON.parse(Buffer.concat(chunks))}))});r.on('error',reject);r.end(raw);});
 }
 let r=await post('/v1/checkpoint',v.challenge());assert.equal(r.status,200);assert.equal(v.accept(r.body,()=>true).cursor.height,2);
 const tx={kernel:{inputs:[{}],outputs:[{}],coinbase:null},proof:'0x'+'1'.repeat(16)},auth='Bearer '+fields.submitToken;
 r=await post('/v1/test-submit',tx,'Bearer invalid');assert.equal(r.status,403);assert(!fs.existsSync(path.join(root,'transaction.json')));
 r=await post('/v1/test-submit',tx,auth);assert.equal(r.status,200);const before=fs.readFileSync(path.join(root,'transaction.json'));
 r=await post('/v1/test-submit',tx,auth);assert.equal(r.status,200);assert(fs.readFileSync(path.join(root,'transaction.json')).equals(before));
 r=await post('/v1/test-submit',{...tx,proof:'0x'+'2'.repeat(16)},auth);assert.equal(r.status,400);assert(fs.readFileSync(path.join(root,'transaction.json')).equals(before));
 cp(3,final);write('session.frozen','verified\n');r=await post('/v1/checkpoint',v.challenge());assert.equal(r.status,200);assert.equal(v.accept(r.body,()=>true).cursor.height,3);
 r=await post('/v1/checkpoint',{nonce:'f'.repeat(64),afterHeight:2,afterTip:'0'.repeat(80)});assert.equal(r.status,400);
 console.log('OWNER_RELAY_SYNTHETIC_LOOPBACK_OK');
}
main().catch(e=>{console.error('Synthetic check failed:',e.code??e.name);process.exitCode=1}).finally(()=>{if(child)child.kill('SIGTERM');fs.rmSync(root,{recursive:true,force:true})});
