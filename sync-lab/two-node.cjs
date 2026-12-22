'use strict';
// CI-only, fresh isolated regtest nodes. Never use a user wallet or upload fixtures.
const fs=require('node:fs'),os=require('node:os'),path=require('node:path');
const {execFileSync,spawn}=require('node:child_process');
const {fundDisposableRegtest}=require('../lab/funding.cjs');
const {classify}=require('../lab/funding.cjs');
const {address}=require('../work/core.js');
const {makePair,signer,verifier}=require('./protocol.cjs');
const {createServer,requestCheckpoint}=require('./loopback.cjs');
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const bin=path.resolve('tools-bin'), amount='0.10000000', digest=/^[0-9a-f]{80}$/i;
const check=(v)=>{if(!v)throw Error('gate failure')};
async function main(){
 check(process.platform==='linux'&&Object.keys(os.networkInterfaces()).every(k=>k==='lo')&&
    fs.readFileSync('/proc/self/net/dev','utf8').trim().split('\n').slice(2)
      .map(line=>line.split(':')[0].trim()).join(',')==='lo');
 process.umask(0o077);
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'trident-mobile-regtest-'));
 const env={HOME:dir,PATH:bin+':/usr/bin:/bin',RUST_LOG:'info',RUST_MIN_STACK:'33554432'};
 const fa=fs.openSync(path.join(dir,'a.log'),'w',0o600),fb=fs.openSync(path.join(dir,'b.log'),'w',0o600);
 const cli=(name,...args)=>execFileSync(path.join(bin,'neptune-cli'),['--port',name==='b'?'9899':'9799','--data-dir',path.join(dir,name),...args],{
   cwd:dir,env,stdio:['ignore','pipe','pipe'],encoding:'utf8',timeout:30000,maxBuffer:65536
 }).trim();
 let a,b,server,stage='initialise sync test';
 try{
  stage='generate';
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
    '--listen-rpc','127.0.0.1:9897','--rpc-modules','Node,Chain,Wallet','--rpc-port','9899','--peer-port','9898','--quic-port','9900','--tcp-port','9901',
    '--peer','/ip4/127.0.0.1/udp/9800/quic-v1','--tx-proving-capability','proofcollection',
    '--data-dir',path.join(dir,'b')],{cwd:dir,env,stdio:['ignore',fb,fb]});
  stage='independent peer readiness';
  const until=async(read)=>{for(let i=0;i<120;i++){try{if(read())return}catch{}await sleep(1000)}throw Error('deadline')};
  const net=()=>{check(cli('a','network')==='regtest'&&cli('b','network')==='regtest')};
  await until(()=>{net();return cli('a','tip-digest')===first&&cli('b','tip-digest')===first&&
     cli('b','block-height')==='Block height: 1'&&cli('a','mempool-tx-count')==='0'&&cli('b','mempool-tx-count')==='0'&&
     cli('b','confirmed-available-balance')==='0.00000000'});
  const paymentAddress=address(cli('b','next-receiving-address'));
  check(paymentAddress.startsWith('nolgar1')&&paymentAddress.length<4096);
  const list=(value)=>{let values=value.trim().split(/\r?\n/);check(values.length&&values.every(x=>digest.test(x)));return values};
  // Two genuinely separate payments, one send each, never retry a mutation.
  async function pay(value,prior,height){
    stage='pay isolated recipient at height '+height;net();
    check(cli('a','tip-digest')===prior&&cli('b','tip-digest')===prior&&
      cli('a','mempool-tx-count')==='0'&&cli('b','mempool-tx-count')==='0');
    let expectedTx=null;
    try{
      const reply=cli('a','send',paymentAddress,value,'0.01','trident-regtest','on-chain','on-chain','--accept-lustrations');
      const match=reply.match(/Successfully created transaction: ([0-9a-f]{80})/i);if(match)expectedTx=match[1].toLowerCase();
      console.log('Isolated test payment '+height+': '+(expectedTx?'acknowledged':'awaiting observation'));
    }catch(error){console.log('Isolated test payment '+height+': '+classify(error))}
    let sentOutputs;
    await until(()=>{net();const ids=list(cli('a','list-mempool-transaction-ids'));
      if(ids.length!==1||(expectedTx&&ids[0].toLowerCase()!==expectedTx))return false;
      sentOutputs=list(cli('a','mempool-tx-outputs',ids[0]));return new Set(sentOutputs).size===sentOutputs.length});
    await sleep(5000);net();check(cli('a','tip-digest')===prior&&cli('b','tip-digest')===prior);
    stage='confirm isolated payment at height '+height;
    try{cli('a','mine-blocks-to-wallet','1')}catch(error){console.log('Confirmation: '+classify(error))}
    let tip;
    await until(()=>{net();const candidate=cli('a','tip-digest');
      if(!digest.test(candidate)||candidate===prior||cli('b','tip-digest')!==candidate||
         cli('a','block-height')!=='Block height: '+height||cli('b','block-height')!=='Block height: '+height)return false;
      const aOutputs=new Set(list(cli('a','block-outputs',candidate))),bOutputs=new Set(list(cli('b','block-outputs',candidate)));
      if(!sentOutputs.every(x=>aOutputs.has(x)&&bOutputs.has(x)))return false;
      const total=height===2?'0.10000000':'0.30000000';
      if(cli('b','confirmed-available-balance')!==total||cli('b','unconfirmed-available-balance')!==total)return false;
      tip=candidate;return true});
    console.log('TRIDENT_SYNC_PAYMENT_OUTPUTS_CONFIRMED_ON_TWO_NODES_HEIGHT_'+height);return tip;
  }
  // Pair the client and host before responses are ever received.
  const pair=makePair(),sign=signer(pair.privateKey),verify=verifier(pair.publicKey);
  let activeSnapshot=null;
  server=createServer(sign,()=>{check(activeSnapshot);return activeSnapshot});
  const port=await server.listen();
  const anchors=new Map([[1,first]]);
  async function readBlocks(rpcPort,height){
    const request={jsonrpc:'2.0',id:73,method:'wallet_getBlocks',params:[1,height]};
    const response=await fetch('http://127.0.0.1:'+rpcPort+'/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(request),redirect:'error',signal:AbortSignal.timeout(30000)});
    check(response.ok&&response.body);
    const reader=response.body.getReader(),chunks=[];let bytes=0;
    for(;;){const {done,value}=await reader.read();if(done)break;bytes+=value.length;check(bytes<=16*1024*1024);chunks.push(Buffer.from(value))}
    const raw=Buffer.concat(chunks),envelope=JSON.parse(raw.toString('utf8'));
    check(envelope.jsonrpc==='2.0'&&envelope.id===73&&!envelope.error&&Array.isArray(envelope.result?.blocks)&&envelope.result.blocks.length===height);
    // Raw bytes are retained; never reserialize integers above JS safe range.
    return raw
  }
  async function transport(tip,height){
    stage='verify agreed public blocks at '+height;
    const stable=()=>{net();check(cli('a','tip-digest')===tip&&cli('b','tip-digest')===tip&&
      cli('a','block-height')==='Block height: '+height&&cli('b','block-height')==='Block height: '+height)};
    stable();
    const source=await readBlocks(9797,height), independent=await readBlocks(9897,height);
    check(source.equals(independent));stable();anchors.set(height,tip);
    activeSnapshot={network:'regtest',tip,height,bytes:source,tipAt:h=>anchors.get(h)};
    const accepted=await requestCheckpoint(port,verify,(bytes,meta,cursor)=>{
      // CI client uses independently observed peer bytes for this integration.
      // Not a standalone consensus client or claim of Android validation.
      return bytes.equals(independent)&&meta.height===height&&meta.tip===tip&&
        meta.network==='regtest'&&meta.height>cursor.height&&
        (cursor.height===0||anchors.get(cursor.height)===cursor.tip);
    });
    check(accepted.bytes.equals(independent)&&accepted.cursor.height===height&&accepted.cursor.tip===tip);
    stable();console.log('TRIDENT_SIGNED_ACTUAL_TWO_NODE_BLOCKS_ACCEPTED_HEIGHT_'+height);
  }
  const tip2=await pay('0.10000000',first,2);await transport(tip2,2);
  const tip3=await pay('0.20000000',tip2,3);await transport(tip3,3);
  check(verify.cursor().height===3&&verify.cursor().tip===tip3);
  console.log('TRIDENT_ISOLATED_AUTHENTICATED_NODE_SYNC_OK');
 }catch(e){throw Error(stage+((typeof e?.code==='string'&&/^[a-z-]{1,64}$/.test(e.code))?' ['+e.code+']':''))}
 finally{
  if(server)await server.close();
  for(const child of [b,a])if(child&&child.exitCode===null){
    child.kill('SIGTERM');
    for(let i=0;i<50&&child.exitCode===null&&child.signalCode===null;i++)await sleep(100);
    if(child.exitCode===null&&child.signalCode===null)child.kill('SIGKILL')
  }
  fs.closeSync(fa);fs.closeSync(fb);fs.rmSync(dir,{recursive:true,force:true})
 }
}
main().catch(e=>{console.error('Two-node sync fixture stopped at',e.message==='gate failure'?'isolation or fixture directory':e.message);process.exitCode=1});
