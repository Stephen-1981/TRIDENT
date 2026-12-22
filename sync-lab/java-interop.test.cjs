'use strict';
const {test}=require('node:test'),assert=require('node:assert/strict'),crypto=require('node:crypto');
const {spawn}=require('node:child_process'),readline=require('node:readline');
const {makePair,signer}=require('./protocol.cjs');
const fields=['version','network','nonce','height','tip','afterHeight','afterTip','issuedMs','expiresMs','payloadSha256'];
const NOW=1000000, bytes=Buffer.from('test public blocks');
const cp=process.env.TRIDENT_JAVA_TEST_CLASSES;
assert.ok(cp,'Must compile the Java verifier before its cross-language test');
for(const phase of ['valid','wrongKey','tamper','expired','replay','rollback','fork','commitFail','mainnet','wrongNonce','badBase64']){
 test('Node to Java paired checkpoint: '+phase,{timeout:10000},async()=>{
  const pair=makePair(),other=makePair(),child=spawn('java',['-cp',cp,'org.lionshare.trident.walletlab.PairedCheckpointHarness',phase],{stdio:['pipe','pipe','pipe']});
  const exit=new Promise((resolve,reject)=>{child.once('error',reject);child.once('exit',resolve)});
  const lines=readline.createInterface({input:child.stdout})[Symbol.asyncIterator]();
  let errors='';child.stderr.on('data',b=>errors+=b.toString());
  try{
   child.stdin.write(pair.publicKey.export({type:'spki',format:'der'}).toString('base64')+'\n');
   const result=await lines.next();assert.equal(result.done,false);
   const [nonce,afterH,afterT]=result.value.split(' '),afterHeight=Number(afterH),afterTip=afterT==='-'?'':afterT;
   const height=phase==='fork'?3:2,tip='a'.repeat(80);
   // In rollback/fork cases deliberately sign invalid/conflicting metadata
   // using the paired key. Authenticity must not bypass cursor checks.
   const req={nonce,afterHeight:phase==='rollback'||phase==='fork'?0:afterHeight,afterTip:phase==='rollback'||phase==='fork'?'':afterTip};
   const env=signer(phase==='wrongKey'?other.privateKey:pair.privateKey,()=>phase==='expired'?NOW-31000:NOW)(
     req,{network:'regtest',height,tip,bytes,tipAt:h=>h===height?tip:undefined});
   if(phase==='fork'||phase==='rollback') {
    env.meta.afterHeight=afterHeight;env.meta.afterTip=afterTip;
    const malicious=Buffer.from(['TRIDENT-REGTEST-SYNC-V1',...fields.map(f=>String(env.meta[f]))].join('\n')+'\n','ascii');
    env.signature=crypto.sign('sha256',malicious,pair.privateKey).toString('base64');
   }
   if(phase==='mainnet')env.meta.network='mainnet';
   if(phase==='wrongNonce')env.meta.nonce='d'.repeat(64);
   if(phase==='mainnet'||phase==='wrongNonce'){
    const malicious=Buffer.from(['TRIDENT-REGTEST-SYNC-V1',...fields.map(f=>String(env.meta[f]))].join('\n')+'\n','ascii');
    env.signature=crypto.sign('sha256',malicious,pair.privateKey).toString('base64');
   }
   if(phase==='tamper')env.payload=Buffer.from('modified public blocks').toString('base64');
   if(phase==='badBase64')env.payload+='=';
   child.stdin.end([...fields.map(f=>String(env.meta[f])),env.signature,env.payload].join('\n')+'\n');
   const final=await lines.next();assert.equal(final.value,'PASS '+phase);
   assert.equal(await exit,0,errors);
  }finally{child.kill()}
 });
}
