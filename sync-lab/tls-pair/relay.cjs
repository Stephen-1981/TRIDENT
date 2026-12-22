'use strict';
// Private CI relay. Only serves raw blocks already compared across isolated nodes.
// No RPC mutations, no wallet keys, no external bind.
const fs=require('node:fs'),path=require('node:path'),https=require('node:https'),crypto=require('node:crypto');
const {makePair,signer,MAX_BYTES}=require('../protocol.cjs');
const root=path.resolve(process.argv[2]||'');
const requireOk=v=>{if(!v)throw Error('sync relay gate')};
const read=name=>fs.readFileSync(path.join(root,name));
const cp=height=>JSON.parse(read('checkpoint-'+height+'.json'));
const pair=makePair(),wrong=makePair(),sign=signer(pair.privateKey),wrongSign=signer(wrong.privateKey);
const first=cp(2).first,recipient=cp(2).recipient;
requireOk(typeof recipient==='string'&&recipient.startsWith('nolgar1')&&recipient.length<=4096);
requireOk(path.basename(root).startsWith('trident-device-send-')&&/^[0-9a-f]{80}$/.test(first));
const submitToken=crypto.randomBytes(32).toString('hex');
const good={key:read('tls-good.key'),cert:read('tls-good.crt')},bad={key:read('tls-wrong.key'),cert:read('tls-wrong.crt')};
const tlsCert=new crypto.X509Certificate(good.cert).raw.toString('base64');
const paired={network:'regtest',submitToken,tlsCert,key:pair.publicKey.export({type:'spki',format:'der'}).toString('base64'),first,recipient};
function snapshot(height){
 const checkpoint=cp(height),bytes=read('blocks-'+height+'.json');
 requireOk(checkpoint.network==='regtest'&&checkpoint.height===height&&checkpoint.first===first&&checkpoint.recipient===recipient&&/^[0-9a-f]{80}$/.test(checkpoint.tip)&&bytes.length>0&&bytes.length<=MAX_BYTES);
 return {network:'regtest',height,tip:checkpoint.tip,bytes,tipAt:h=>h===1?first:cp(h).tip};
}
const server=https.createServer({...good,minVersion:'TLSv1.2',requestTimeout:8000,headersTimeout:5000},async(req,res)=>{
 try{
  requireOk(req.socket.remoteAddress==='127.0.0.1'&&req.method==='POST'&&req.headers['content-type']==='application/json');
  if(req.url==='/v1/test-submit'){
   const secret=req.headers.authorization;
   const expected='Bearer '+submitToken;
   if(typeof secret!=='string'||secret.length!==expected.length||!crypto.timingSafeEqual(Buffer.from(secret),Buffer.from(expected))){
    console.log('TRIDENT_TEST_SUBMIT_UNAUTHORIZED_REJECTED');
    res.writeHead(403,{'content-type':'application/json'});res.end('{"error":"not authorized"}');return;
   }
   let length=0,parts=[];for await(const chunk of req){length+=chunk.length;requireOk(length<=MAX_BYTES);parts.push(chunk);}
   const raw=Buffer.concat(parts),parsed=JSON.parse(raw.toString('utf8'));
   requireOk(Object.keys(parsed).sort().join(',')==='kernel,proof'&&parsed.kernel?.inputs?.length===1&&parsed.kernel?.outputs?.length===1&&
     parsed.kernel.coinbase===null&&typeof parsed.proof==='string'&&/^0x[0-9a-f]{16,64}$/i.test(parsed.proof));
   const hash=crypto.createHash('sha256').update(raw).digest('hex'),file=path.join(root,'transaction.json');
   if(fs.existsSync(file)){
    requireOk(fs.readFileSync(file).equals(raw));
    console.log('TRIDENT_TEST_SUBMIT_DUPLICATE_SAME_BYTES_NO_REPEAT');
   }else{
    requireOk(read('relay-stage').toString('utf8').trim()==='submit');
    const temp=path.join(root,'relay-transaction.tmp'),fd=fs.openSync(temp,'wx',0o600);
    try{fs.writeFileSync(fd,raw);fs.fsyncSync(fd);}finally{fs.closeSync(fd)}
    fs.renameSync(temp,file);
    console.log('TRIDENT_TEST_SUBMIT_QUEUED_ONCE');
   }
   res.writeHead(200,{'content-type':'application/json','cache-control':'no-store'});
   res.end(JSON.stringify({status:'queued',sha256:hash}));return;
  }
  requireOk(req.url==='/v1/checkpoint');
  let size=0,chunks=[];for await(const b of req){size+=b.length;requireOk(size<=512);chunks.push(b);}
  const request=JSON.parse(Buffer.concat(chunks).toString('utf8'));
  requireOk(Object.keys(request).sort().join(',')==='afterHeight,afterTip,nonce'&&typeof request.nonce==='string'&&/^[0-9a-f]{64}$/.test(request.nonce));
  const stage=read('relay-stage').toString('utf8').trim();
  const prior=stage==='review'?(request.afterHeight===0?0:2):['submit','pending','spent','forged-before'].includes(stage)?2:3;
  const expected=prior===0?'':cp(prior).tip;
  requireOk(request.afterHeight===prior&&request.afterTip===expected);
  let envelope;
  if(stage==='rollback'||stage==='forged-before'){
   // Construct even correctly signed invalid metadata; the device must reject.
   const height=stage==='rollback'?2:3,s=snapshot(height);
   envelope=sign({nonce:request.nonce,afterHeight:0,afterTip:''},s);
   envelope.meta.afterHeight=prior;envelope.meta.afterTip=expected;
   if(stage==='forged-before')envelope.meta.tip='0'.repeat(80);
   const keys=['version','network','nonce','height','tip','afterHeight','afterTip','issuedMs','expiresMs','payloadSha256'];
   const transcript=Buffer.from(['TRIDENT-REGTEST-SYNC-V1',...keys.map(k=>String(envelope.meta[k]))].join('\n')+'\n','ascii');
   envelope.signature=crypto.sign('sha256',transcript,pair.privateKey).toString('base64');
  }else{
   requireOk(['review','submit','pending','spent','spent-reopen','wrong-key','restore'].includes(stage));
   const height=stage==='review'||stage==='submit'||stage==='pending'?2:3;
   envelope=(stage==='wrong-key'?wrongSign:sign)(request,snapshot(height));
  }
  res.writeHead(200,{'content-type':'application/json','cache-control':'no-store'});res.end(JSON.stringify(envelope));
  console.log('TRIDENT_SYNC_RELAY_STAGE_'+stage+'_PRIOR_'+prior);
 }catch{
  if(!res.destroyed){res.writeHead(400,{'content-type':'application/json'});res.end('{"error":"test checkpoint unavailable"}')}
  console.log('TRIDENT_SYNC_RELAY_REJECTED');
 }
});
server.on('tlsClientError',()=>console.log('TRIDENT_TLS_HANDSHAKE_REJECTED'));
let wrongActive=false;
const tlsTimer=setInterval(()=>{
    try{
        const shouldBeWrong=read('relay-stage').toString('utf8').trim()==='tls-wrong';
        if(shouldBeWrong!==wrongActive){
            server.setSecureContext(shouldBeWrong?bad:good);
            wrongActive=shouldBeWrong;
            console.log(shouldBeWrong?'TRIDENT_TLS_WRONG_CERT_ACTIVE':'TRIDENT_TLS_PINNED_CERT_RESTORED');
        }
    }catch{console.log('TRIDENT_TLS_CONTEXT_SWITCH_FAILED')}
},100);
tlsTimer.unref();
server.once('error',()=>{console.error('Regtest relay bind failed');process.exitCode=1});
server.listen(19473,'127.0.0.1',()=>{
 fs.writeFileSync(path.join(root,'pair.tmp'),JSON.stringify(paired),{mode:0o600,flag:'wx'});
 fs.renameSync(path.join(root,'pair.tmp'),path.join(root,'pair.json'));
 console.log('TRIDENT_SYNC_RELAY_READY');
});
process.on('SIGTERM',()=>{clearInterval(tlsTimer);server.close(()=>process.exit(0))});
