'use strict';
// TRIDENT isolated regtest sync transport. Authenticates a paired test source,
// NOT chain consensus. No mainnet connections, wallet keys or RPC mutations.
const crypto=require('node:crypto');
const MAX_BYTES=16*1024*1024, TTL=30000;
const HEX80=/^[0-9a-f]{80}$/, HEX64=/^[0-9a-f]{64}$/;
const hash=bytes=>crypto.createHash('sha256').update(bytes).digest('hex');
const insist=(v)=>{if(!v)throw Error('Invalid test sync response')};
const fields=['version','network','nonce','height','tip','afterHeight','afterTip','issuedMs','expiresMs','payloadSha256'];
function exact(obj,keys){
  return obj!==null&&typeof obj==='object'&&!Array.isArray(obj)&&Object.keys(obj).sort().join(',')===[...keys].sort().join(',');
}
function anchor(height,tip){return Number.isSafeInteger(height)&&height>=0&&height<=1000000&&
  (height===0?tip==='':typeof tip==='string'&&HEX80.test(tip))}
function transcript(meta){
  insist(exact(meta,fields)&&meta.version===1&&meta.network==='regtest'&&HEX64.test(meta.nonce)&&
    anchor(meta.height,meta.tip)&&meta.height>0&&anchor(meta.afterHeight,meta.afterTip)&&
    meta.height>=meta.afterHeight&&Number.isSafeInteger(meta.issuedMs)&&Number.isSafeInteger(meta.expiresMs)&&
    meta.expiresMs-meta.issuedMs===TTL&&HEX64.test(meta.payloadSha256));
  return Buffer.from(['TRIDENT-REGTEST-SYNC-V1',...fields.map(k=>String(meta[k]))].join('\n')+'\n','ascii');
}
function newChallenge(cursor={height:0,tip:''},now=Date.now()){
  insist(anchor(cursor.height,cursor.tip)&&Number.isSafeInteger(now));
  return Object.freeze({nonce:crypto.randomBytes(32).toString('hex'),afterHeight:cursor.height,afterTip:cursor.tip,createdMs:now});
}
function requestOf(challenge){return {nonce:challenge.nonce,afterHeight:challenge.afterHeight,afterTip:challenge.afterTip}}
function checkRequest(req){
  insist(exact(req,['nonce','afterHeight','afterTip'])&&typeof req.nonce==='string'&&HEX64.test(req.nonce)&&anchor(req.afterHeight,req.afterTip));
}
// Private pair-specific signing key stays on the isolated CI host. The app gets
// only this independently provisioned public key, never one from the response.
function makePair(){return crypto.generateKeyPairSync('ec',{namedCurve:'prime256v1'})}
function requireEc(key,kind){
  insist(key?.type===kind&&key.asymmetricKeyType==='ec'&&key.asymmetricKeyDetails?.namedCurve==='prime256v1');
}
function signer(privateKey,clock=Date.now){
  requireEc(privateKey,'private');
  const seen=new Map();
  return (req,snapshot)=>{
    checkRequest(req);const now=clock();
    for(const [nonce,deadline] of seen)if(deadline<now)seen.delete(nonce);
    insist(!seen.has(req.nonce)&&seen.size<128);
    // A trusted CI adapter supplies public bytes and actual independently
    // observed tip at each height. Never take a caller's proposed tip as truth.
    insist(snapshot?.network==='regtest'&&anchor(snapshot.height,snapshot.tip)&&snapshot.height>0&&
      typeof snapshot.tipAt==='function'&&snapshot.tipAt(snapshot.height)===snapshot.tip&&Buffer.isBuffer(snapshot.bytes)&&snapshot.bytes.length>0&&snapshot.bytes.length<=MAX_BYTES);
    insist(snapshot.height>=req.afterHeight&&
      (req.afterHeight===0||snapshot.tipAt(req.afterHeight)===req.afterTip));
    const meta={version:1,network:'regtest',nonce:req.nonce,height:snapshot.height,tip:snapshot.tip,
      afterHeight:req.afterHeight,afterTip:req.afterTip,issuedMs:now,expiresMs:now+TTL,payloadSha256:hash(snapshot.bytes)};
    const sig=crypto.sign('sha256',transcript(meta),privateKey).toString('base64');
    seen.set(req.nonce,meta.expiresMs);
    return {meta,signature:sig,payload:snapshot.bytes.toString('base64')};
  }
}
function canonicalBase64(s,max){
  insist(typeof s==='string'&&s.length<=4*Math.ceil(max/3)&&s.length>0&&/^[A-Za-z0-9+/]+={0,2}$/.test(s));
  const b=Buffer.from(s,'base64');insist(b.length>0&&b.length<=max&&b.toString('base64')===s);return b;
}
function verifier(publicKey,clock=Date.now){
  requireEc(publicKey,'public');let outstanding=null,cursor={height:0,tip:''};
  return {
    challenge(){outstanding=newChallenge(cursor,clock());return requestOf(outstanding)},
    accept(envelope,validatePayload){
      // Consume challenge even on failure. Never accept a stale/replayed response
      // or advance a cursor without the independent native payload validation.
      const challenge=outstanding;outstanding=null;insist(challenge&&exact(envelope,['meta','signature','payload']));
      const now=clock(),m=envelope.meta,encoded=transcript(m);
      insist(m.nonce===challenge.nonce&&m.afterHeight===challenge.afterHeight&&m.afterTip===challenge.afterTip&&
        now>=challenge.createdMs&&now-challenge.createdMs<=TTL&&
        m.issuedMs>=challenge.createdMs-5000&&m.issuedMs<=now+5000&&now<=m.expiresMs&&
        (m.height!==cursor.height||m.tip===cursor.tip));
      const sig=canonicalBase64(envelope.signature,80);insist(crypto.verify('sha256',encoded,publicKey,sig));
      const bytes=canonicalBase64(envelope.payload,MAX_BYTES);insist(hash(bytes)===m.payloadSha256);
      insist(typeof validatePayload==='function'&&validatePayload(bytes,{height:m.height,tip:m.tip,network:m.network},Object.freeze({...cursor}))===true);
      cursor={height:m.height,tip:m.tip};return {bytes,cursor:Object.freeze({...cursor})};
    },
    cursor(){return {...cursor}}
  }
}
module.exports={makePair,signer,verifier,transcript,MAX_BYTES,TTL};
