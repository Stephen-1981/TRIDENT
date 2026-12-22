'use strict';
// CI-only, fresh isolated regtest nodes. Never use a user wallet or upload fixtures.
const fs=require('node:fs'),os=require('node:os'),path=require('node:path');
const {execFileSync,spawn}=require('node:child_process');
const {fundDisposableRegtest}=require('../lab/funding.cjs');
const {twoWalletPayment}=require('../lab/payment.cjs');
const {address}=require('../work/core.js');
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const bin=path.resolve('tools-bin'), amount='0.10000000', digest=/^[0-9a-f]{80}$/i;
const check=(v)=>{if(!v)throw Error('gate failure')};
async function main(){
 check(process.platform==='linux'&&Object.keys(os.networkInterfaces()).every(k=>k==='lo')&&
    fs.readFileSync('/proc/self/net/dev','utf8').trim().split('\n').slice(2)
      .map(line=>line.split(':')[0].trim()).join(',')==='lo');
 process.umask(0o077);
 const destination=path.resolve(process.argv[2]||'');
 check(path.basename(destination).startsWith('trident-scan-')&&fs.statSync(destination).isDirectory()&&fs.readdirSync(destination).length===0);
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'trident-mobile-regtest-'));
 const env={HOME:dir,PATH:bin+':/usr/bin:/bin',RUST_LOG:'info',RUST_MIN_STACK:'33554432'};
 const fa=fs.openSync(path.join(dir,'a.log'),'w',0o600),fb=fs.openSync(path.join(dir,'b.log'),'w',0o600);
 const cli=(name,...args)=>execFileSync(path.join(bin,'neptune-cli'),['--port',name==='b'?'9899':'9799','--data-dir',path.join(dir,name),...args],{
   cwd:dir,env,stdio:['ignore','pipe','pipe'],encoding:'utf8',timeout:30000,maxBuffer:65536
 }).trim();
 let a,b,stage='generate';
 let paymentAddress;
 try{
  for(const name of ['a','b'])cli(name,'generate-wallet','--network','regtest');
  stage='start sender';
  a=spawn(path.join(bin,'neptune-core'),['--network','regtest','--peer-listen-addr','127.0.0.1','--tx-proving-capability','singleproof',
    '--listen-rpc','127.0.0.1:9797','--rpc-modules','Node,Chain,Wallet','--data-dir',path.join(dir,'a')],{cwd:dir,env,stdio:['ignore',fa,fa]});
  let ready=false;
  for(let i=0;i<120;i++){await sleep(1000);check(a.exitCode===null);let n;try{n=cli('a','network')}catch{continue}
   if(n==='')continue;check(n==='regtest');ready=true;break}
  check(ready);
  stage='fund sender';
  await fundDisposableRegtest((...args)=>cli('a',...args),{report:message=>console.log('Funding:',message)});
  const first=cli('a','tip-digest');check(digest.test(first)&&cli('a','block-height')==='Block height: 1');
  stage='start recipient';
  b=spawn(path.join(bin,'neptune-core'),['--network','regtest','--peer-listen-addr','127.0.0.1',
    '--rpc-port','9899','--peer-port','9898','--quic-port','9900','--tcp-port','9901',
    '--peer','/ip4/127.0.0.1/udp/9800/quic-v1','--tx-proving-capability','proofcollection',
    '--data-dir',path.join(dir,'b')],{cwd:dir,env,stdio:['ignore',fb,fb]});
  stage='confirmed payment';
  await twoWalletPayment((...args)=>cli('a',...args),(...args)=>{
    const output=cli('b',...args);if(args[0]==='next-receiving-address')paymentAddress=output;return output;
  },{report:message=>console.log('Payment:',message)});
  const tip=cli('a','tip-digest');
  check(digest.test(tip)&&tip!==first&&cli('b','tip-digest')===tip&&cli('b','confirmed-available-balance')===amount&&
    cli('a','block-height')==='Block height: 2'&&cli('b','block-height')==='Block height: 2'&&
    cli('a','network')==='regtest'&&cli('b','network')==='regtest');
  stage='export canonical wallet blocks';
  const request={jsonrpc:'2.0',id:73,method:'wallet_getBlocks',params:[1,2]};
  const response=await fetch('http://127.0.0.1:9797/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(request),redirect:'error',signal:AbortSignal.timeout(30000)});
  check(response.ok&&response.body);
  const reader=response.body.getReader(),chunks=[];let bytes=0;
  for(;;){const {done,value}=await reader.read();if(done)break;bytes+=value.length;check(bytes<=16*1024*1024);chunks.push(Buffer.from(value))}
  const raw=Buffer.concat(chunks);const envelope=JSON.parse(raw.toString('utf8'));
  check(envelope.jsonrpc==='2.0'&&envelope.id===73&&!envelope.error&&Array.isArray(envelope.result?.blocks)&&envelope.result.blocks.length===2);
  // Critical: do NOT stringify parsed block fields; JS's numbers can round u64s.
  fs.writeFileSync(path.join(destination,'blocks.json'),raw,{mode:0o600,flag:'wx'});
  stage='verify fixture recipient identity';
  const idx=cli('b','get-derivation-index','generation');
  check(/^\d{1,2}$/.test(idx)&&Number(idx)<=16&&paymentAddress&&
    address(paymentAddress)&&cli('b','nth-receiving-address',idx,'generation','--network','regtest')===paymentAddress);
  const words=[...cli('b','export-seed-phrase','--network','regtest').matchAll(/^(\d+)\. ([a-z]+)$/gm)];
  check(words.length===18&&words.every((m,i)=>Number(m[1])===i+1));
  check(cli('a','tip-digest')===tip&&cli('b','tip-digest')===tip&&cli('b','confirmed-available-balance')===amount);
  fs.writeFileSync(path.join(destination,'recipient.json'),JSON.stringify({
    network:'regtest',words:words.map(m=>m[2]),index:Number(idx),address:paymentAddress,first,tip,amount
  }),{mode:0o600,flag:'wx'});
  console.log('TRIDENT_REGTEST_MOBILE_FIXTURE_CONFIRMED');
 }catch(e){throw Error(stage+((typeof e?.code==='string'&&/^[a-z-]{1,64}$/.test(e.code))?' ['+e.code+']':''))}
 finally{
  for(const child of [b,a])if(child&&child.exitCode===null){
    child.kill('SIGTERM');
    for(let i=0;i<50&&child.exitCode===null&&child.signalCode===null;i++)await sleep(100);
    if(child.exitCode===null&&child.signalCode===null)child.kill('SIGKILL')
  }
  fs.closeSync(fa);fs.closeSync(fb);fs.rmSync(dir,{recursive:true,force:true})
 }
}
main().catch(e=>{console.error('Mobile regtest fixture stopped at',e.message==='gate failure'?'isolation or fixture directory':e.message);process.exitCode=1});
