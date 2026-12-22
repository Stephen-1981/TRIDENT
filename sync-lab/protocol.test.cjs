'use strict';
const {test}=require('node:test'), assert=require('node:assert/strict');
const {makePair,signer,verifier,transcript,TTL}=require('./protocol.cjs');
const crypto=require('node:crypto');
const tip2='a'.repeat(80),tip3='b'.repeat(80), other='c'.repeat(80);
let now=1700000000000;
const snapshot=(height=2,tip=tip2)=>({network:'regtest',height,tip,bytes:Buffer.from(JSON.stringify({height,tip})),tipAt:h=>h===2?tip2:h===3?tip3:undefined});
function validate(bytes,meta,cursor){
  const parsed=JSON.parse(bytes);return parsed.height===meta.height&&parsed.tip===meta.tip&&meta.network==='regtest'&&meta.height>=cursor.height
}
const setup=()=>{const pair=makePair();return {pair,sign:signer(pair.privateKey,()=>now),verify:verifier(pair.publicKey,()=>now)}}
test('signed public test checkpoints advance only after payload validation',()=>{
  const {sign,verify}=setup();const first=sign(verify.challenge(),snapshot());
  assert.deepEqual(verify.accept(first,validate).cursor,{height:2,tip:tip2});
  const second=sign(verify.challenge(),snapshot(3,tip3));
  assert.deepEqual(verify.accept(second,validate).cursor,{height:3,tip:tip3});
});
test('a challenge is consumed after successful or failed validation',()=>{
  const {sign,verify}=setup(),req=verify.challenge(),response=sign(req,snapshot());
  assert.throws(()=>sign(req,snapshot()));
  verify.accept(response,validate);assert.throws(()=>verify.accept(response,validate));
  const newReq=verify.challenge(),newResponse=sign(newReq,snapshot(3,tip3));
  assert.throws(()=>verify.accept(newResponse,()=>false));assert.throws(()=>verify.accept(newResponse,validate));
  assert.deepEqual(verify.cursor(),{height:2,tip:tip2});
});
test('payload corruption, changed metadata, wrong key and malformed response fail closed',()=>{
  for(const edit of [
    v=>{v.payload=Buffer.from('tamper').toString('base64')},
    v=>{v.meta.tip=other},
    v=>{v.meta.network='main'},
    v=>{v.meta.height=3},
    v=>{v.meta.nonce='0'.repeat(64)},
    v=>{v.extra=true},
    v=>{v.signature='A'},
    v=>{v.meta.payloadSha256='0'.repeat(64)}
  ]){
    const {sign,verify}=setup(),response=sign(verify.challenge(),snapshot());
    edit(response);assert.throws(()=>verify.accept(response,validate));assert.equal(verify.cursor().height,0);
  }
  const {verify}=setup(),foreign=setup();
  assert.throws(()=>verify.accept(foreign.sign(verify.challenge(),snapshot()),validate));
});
test('stale, future and superseded challenge responses are rejected',()=>{
  const {sign,verify}=setup(),first=sign(verify.challenge(),snapshot());
  now+=TTL+1;assert.throws(()=>verify.accept(first,validate));
  const prior=sign(verify.challenge(),snapshot());
  verify.challenge();assert.throws(()=>verify.accept(prior,validate));
  const req=verify.challenge();now+=6000;const future=sign(req,snapshot());now-=6000;
  assert.throws(()=>verify.accept(future,validate));
});
test('rollback, same-height conflict and inconsistent anchor rejected',()=>{
  const {pair,sign,verify}=setup();verify.accept(sign(verify.challenge(),snapshot()),validate);
  const req=verify.challenge();assert.throws(()=>sign(req,snapshot(1,other)));
  assert.throws(()=>sign(req,{...snapshot(3,tip3),tipAt:()=>other}));
  assert.throws(()=>sign(req,snapshot(2,other)));
  const bad=sign(req,snapshot());bad.meta.tip=other;
  bad.signature=crypto.sign('sha256',transcript(bad.meta),pair.privateKey).toString('base64');
  assert.throws(()=>verify.accept(bad,validate));
  assert.equal(verify.cursor().tip,tip2);
});
test('non-regtest snapshot and request with wallet data rejected',()=>{
  const {sign,verify}=setup(),req=verify.challenge();
  assert.throws(()=>sign({...req,address:'not collected'},snapshot()));
  assert.throws(()=>sign(req,{...snapshot(),network:'main'}));
});

test('actual loopback HTTP transport rejects unrelated routes and returns signed public bytes',async()=>{
  const {createServer,requestCheckpoint}=require('./loopback.cjs');
  const {sign,verify}=setup();let current=snapshot();
  const server=createServer(sign,()=>current),port=await server.listen();
  try{
    assert.equal((await fetch('http://127.0.0.1:'+port+'/')).status,400);
    assert.deepEqual((await requestCheckpoint(port,verify,validate)).cursor,{height:2,tip:tip2});
    current=snapshot(3,tip3);
    assert.deepEqual((await requestCheckpoint(port,verify,validate)).cursor,{height:3,tip:tip3});
  }finally{await server.close()}
});
