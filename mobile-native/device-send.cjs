'use strict';
// CI-only, fresh isolated regtest nodes. Never use a user wallet or upload fixtures.
const fs=require('node:fs'),os=require('node:os'),path=require('node:path');
const {execFileSync,spawn}=require('node:child_process');
const {fundDisposableRegtest}=require('../lab/funding.cjs');
const {classify}=require('../lab/funding.cjs');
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
 check(path.basename(destination).startsWith('trident-device-send-')&&fs.statSync(destination).isDirectory()&&fs.readdirSync(destination).length===1&&fs.statSync(path.join(destination,'public-address.txt')).isFile());
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'trident-mobile-regtest-'));
 const env={HOME:dir,PATH:bin+':/usr/bin:/bin',RUST_LOG:'info',RUST_MIN_STACK:'33554432'};
 const fa=fs.openSync(path.join(dir,'a.log'),'w',0o600),fb=fs.openSync(path.join(dir,'b.log'),'w',0o600);
 const cli=(name,...args)=>execFileSync(path.join(bin,'neptune-cli'),['--port',name==='b'?'9899':'9799','--data-dir',path.join(dir,name),...args],{
   cwd:dir,env,stdio:['ignore','pipe','pipe'],encoding:'utf8',timeout:30000,maxBuffer:65536
 }).trim();
 let a,b,stage='validate public test address';
 try{
  const paymentAddress=address(fs.readFileSync(path.join(destination,'public-address.txt'),'utf8').trim());
  check(paymentAddress.startsWith('nolgar1')&&paymentAddress.length<4096);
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
  await fundDisposableRegtest((...args)=>cli('a',...args),{attempts:270,report:message=>console.log('Funding:',message)});
  const first=cli('a','tip-digest');check(digest.test(first)&&cli('a','block-height')==='Block height: 1');
  stage='start recipient';
  b=spawn(path.join(bin,'neptune-core'),['--network','regtest','--peer-listen-addr','127.0.0.1',
    '--rpc-port','9899','--peer-port','9898','--quic-port','9900','--tcp-port','9901',
    '--peer','/ip4/127.0.0.1/udp/9800/quic-v1','--tx-proving-capability','proofcollection',
    '--data-dir',path.join(dir,'b')],{cwd:dir,env,stdio:['ignore',fb,fb]});
  stage='independent peer readiness';
  const until=async(read)=>{for(let i=0;i<120;i++){try{if(read())return}catch{}await sleep(1000)}throw Error('deadline')};
  const net=()=>{check(cli('a','network')==='regtest'&&cli('b','network')==='regtest')};
  await until(()=>{net();return cli('a','tip-digest')===first&&cli('b','tip-digest')===first&&
     cli('b','block-height')==='Block height: 1'&&cli('a','mempool-tx-count')==='0'&&cli('b','mempool-tx-count')==='0'&&
     cli('b','confirmed-available-balance')==='0.00000000'});
  const recipient=address(cli('b','next-receiving-address'));
  check(recipient.startsWith('nolgar1')&&recipient!==paymentAddress);
  const list=(value)=>{let values=value.trim().split(/\r?\n/);check(values.length&&values.every(x=>digest.test(x)));return values};
  // Two genuinely separate payments, one send each, never retry a mutation.
  async function pay(value,prior,height){
    stage='pay device-created address at height '+height;net();
    check(cli('a','tip-digest')===prior&&cli('b','tip-digest')===prior&&
      cli('a','mempool-tx-count')==='0'&&cli('b','mempool-tx-count')==='0');
    let expectedTx=null;
    try{
      const reply=cli('a','send',paymentAddress,value,'0.01','trident-regtest','on-chain','on-chain','--accept-lustrations');
      const match=reply.match(/Successfully created transaction: ([0-9a-f]{80})/i);if(match)expectedTx=match[1].toLowerCase();
      console.log('Device test payment '+height+': '+(expectedTx?'acknowledged':'awaiting observation'));
    }catch(error){console.log('Device test payment '+height+': '+classify(error))}
    let sentOutputs;
    await until(()=>{net();const ids=list(cli('a','list-mempool-transaction-ids'));
      if(ids.length!==1||(expectedTx&&ids[0].toLowerCase()!==expectedTx))return false;
      sentOutputs=list(cli('a','mempool-tx-outputs',ids[0]));return new Set(sentOutputs).size===sentOutputs.length});
    await sleep(5000);net();check(cli('a','tip-digest')===prior&&cli('b','tip-digest')===prior);
    stage='confirm device payment at height '+height;
    try{cli('a','mine-blocks-to-wallet','1')}catch(error){console.log('Confirmation: '+classify(error))}
    let tip;
    await until(()=>{net();const candidate=cli('a','tip-digest');
      if(!digest.test(candidate)||candidate===prior||cli('b','tip-digest')!==candidate||
         cli('a','block-height')!=='Block height: '+height||cli('b','block-height')!=='Block height: '+height)return false;
      const aOutputs=new Set(list(cli('a','block-outputs',candidate))),bOutputs=new Set(list(cli('b','block-outputs',candidate)));
      if(!sentOutputs.every(x=>aOutputs.has(x)&&bOutputs.has(x)))return false;
      tip=candidate;return true});
    console.log('TRIDENT_DEVICE_PAYMENT_OUTPUTS_CONFIRMED_ON_TWO_NODES_HEIGHT_'+height);return tip;
  }
  async function exportCheckpoint(tip,height){
    stage='export canonical wallet blocks at '+height;
    const request={jsonrpc:'2.0',id:73,method:'wallet_getBlocks',params:[1,height]};
    const response=await fetch('http://127.0.0.1:9797/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(request),redirect:'error',signal:AbortSignal.timeout(30000)});
    check(response.ok&&response.body);
    const reader=response.body.getReader(),chunks=[];let bytes=0;
    for(;;){const {done,value}=await reader.read();if(done)break;bytes+=value.length;check(bytes<=16*1024*1024);chunks.push(Buffer.from(value))}
    const raw=Buffer.concat(chunks),envelope=JSON.parse(raw.toString('utf8'));
    check(envelope.jsonrpc==='2.0'&&envelope.id===73&&!envelope.error&&Array.isArray(envelope.result?.blocks)&&envelope.result.blocks.length===height);
    // Preserve original JSON, especially 64-bit integers.
    fs.writeFileSync(path.join(destination,'blocks-'+height+'.json'),raw,{mode:0o600,flag:'wx'});
    net();check(cli('a','tip-digest')===tip&&cli('b','tip-digest')===tip);
    fs.writeFileSync(path.join(destination,'checkpoint-'+height+'.json'),JSON.stringify({
      network:'regtest',address:paymentAddress,recipient,first,tip,height
    }),{mode:0o600,flag:'wx'});
  }
  const tip2=await pay('0.10000000',first,2);await exportCheckpoint(tip2,2);
  check(cli('b','confirmed-available-balance')==='0.00000000');
  fs.writeFileSync(path.join(destination,'ready'),'',{mode:0o600,flag:'wx'});
  stage='await public Android-generated transaction';
  const file=path.join(destination,'transaction.json');
  for(let i=0;i<240&&!fs.existsSync(file);i++)await sleep(1000);
  check(fs.statSync(file).isFile()&&fs.statSync(file).size<=16*1024*1024);
  const raw=fs.readFileSync(file,'utf8'),parsed=JSON.parse(raw);
  check(Object.keys(parsed).sort().join(',')==='kernel,proof'&&parsed.kernel?.inputs?.length===1&&
    parsed.kernel?.outputs?.length===1&&parsed.kernel.coinbase===null&&typeof parsed.proof==='string'&&
    /^0x[0-9a-f]{16,64}$/i.test(parsed.proof));
  net();check(cli('a','tip-digest')===tip2&&cli('b','tip-digest')===tip2&&
    cli('a','mempool-tx-count')==='0'&&cli('b','mempool-tx-count')==='0');
  // Exactly one submission of the public RPC transaction. Preserve raw u64s.
  stage='submit Android regtest mock-proof transaction';
  const payload='{"jsonrpc":"2.0","id":74,"method":"wallet_submitTransaction","params":['+raw+']}';
  let ack=false;
  try{
    const response=await fetch('http://127.0.0.1:9797/',{method:'POST',headers:{'content-type':'application/json'},body:payload,redirect:'error',signal:AbortSignal.timeout(30000)});
    const envelope=await response.json();
    // Diagnostic allowlist: do not log raw RPC messages, data or public tx bytes.
    if(!response.ok||envelope.error||envelope.result?.success!==true){
      const info=JSON.stringify(envelope.error??{}).toLowerCase();
      const known=['method not found','invalid params','invalid transaction','future-dated','too old','retires too soon','not confirmable','lustration','restricted','negative','coinbase','too many'];
      const category=known.find(x=>info.includes(x))??'unclassified';
      console.log('Device RPC submission status: HTTP '+response.status+'; code='+
        (Number.isInteger(envelope.error?.code)?envelope.error.code:'none')+'; category='+category+
        '; resultSuccess='+(envelope.result?.success===true?'true':'false'));
      throw Error('submission rejected');
    }
    check(envelope.jsonrpc==='2.0'&&envelope.id===74);
    ack=true;
  }catch(error){
    // On lost/ambiguous transport observe only, never resubmit.
    if(!['TimeoutError','TypeError','AbortError'].includes(error?.name))throw error;
  }
  console.log('Device transaction submission: '+(ack?'acknowledged':'awaiting node observation'));
  stage='verify exact device send recipient mempool';
  let expectedOutputs;
  await until(()=>{net();if(cli('b','unconfirmed-available-balance')!=='0.09000000'||cli('b','confirmed-available-balance')!=='0.00000000')return false;
    const x=list(cli('a','list-mempool-transaction-ids')),y=list(cli('b','list-mempool-transaction-ids'));
    if(x.length!==1||y.length!==1||x[0]!==y[0])return false;
    expectedOutputs=list(cli('a','mempool-tx-outputs',x[0]));return new Set(expectedOutputs).size===expectedOutputs.length});
  console.log('TRIDENT_ANDROID_SEND_EXACT_RECIPIENT_MEMPOOL');
  await sleep(5000);net();check(cli('a','tip-digest')===tip2&&cli('b','tip-digest')===tip2&&cli('b','confirmed-available-balance')==='0.00000000');
  stage='confirm Android-created transaction';
  try{cli('a','mine-blocks-to-wallet','1')}catch(error){console.log('Device send confirmation: '+classify(error))}
  let confirmedTip;
  await until(()=>{net();const tip=cli('a','tip-digest');
    if(!digest.test(tip)||tip===tip2||cli('b','tip-digest')!==tip||
      cli('a','block-height')!=='Block height: 3'||cli('b','block-height')!=='Block height: 3'||
      cli('b','confirmed-available-balance')!=='0.09000000'||cli('b','unconfirmed-available-balance')!=='0.09000000')return false;
    const x=new Set(list(cli('a','block-outputs',tip))),y=new Set(list(cli('b','block-outputs',tip)));
    if(!expectedOutputs.every(v=>x.has(v)&&y.has(v)))return false;
    confirmedTip=tip;return true});
  await exportCheckpoint(confirmedTip,3);
  console.log('TRIDENT_ANDROID_ORIGINATED_REGTEST_SEND_CONFIRMED_0_09000000');
 }catch(e){
  // Mock PoW can take a variable amount of time. One mining command only;
  // read fixed diagnostic categories, never log wallet or raw node messages.
  if(stage==='fund sender'&&a){
    console.log('Funding node state:',a.exitCode===null&&a.signalCode===null?'running':'stopped');
    const fd=fs.openSync(path.join(dir,'a.log'),'r');
    try{
      const size=fs.fstatSync(fd).size,buf=Buffer.alloc(Math.min(size,256*1024));
      fs.readSync(fd,buf,0,buf.length,Math.max(0,size-buf.length));
      const raw=buf.toString('utf8');
      for(const [label,pattern] of [['mock block constructed',/Mined RegTest block of height 1(?:\D|$)/i],['stack overflow',/stack overflow|overflowed its stack/i],['panic',/panicked at/i],['out of memory',/out of memory|memory allocation.*failed/i],['block rejected',/block.*(?:invalid|reject)|invalid.*block/i],['rpc deadline',/deadline|timed out/i],['shutdown',/shutting down|shutdown requested/i]])if(pattern.test(raw))console.log('Funding log category:',label);
      buf.fill(0)
    }finally{fs.closeSync(fd)}
  }
  throw Error(stage+((typeof e?.code==='string'&&/^[a-z-]{1,64}$/.test(e.code))?' ['+e.code+']':''))}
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
