'use strict';
// Disposable Linux CI only. No CLI output, addresses or wallet files leave this process.
const fs=require('node:fs'),os=require('node:os'),path=require('node:path');
const {execFileSync,spawn}=require('node:child_process');
const {address}=require('../work/core.js');
const {probe}=require('../work/probe.cjs');
const {fundDisposableRegtest,FundingError,classify}=require('./funding.cjs');
const {twoWalletPayment,PaymentError}=require('./payment.cjs');
const sleep=ms=>new Promise(resolve=>setTimeout(resolve,ms));
const bin=path.resolve('tools-bin');
async function main(){
 if(process.platform!=='linux'||Object.keys(os.networkInterfaces()).some(k=>k!=='lo')||
    fs.readFileSync('/proc/self/net/dev','utf8').trim().split('\n').slice(2)
      .map(line=>line.split(':')[0].trim()).join(',')!=='lo')throw Error('isolation');
 process.umask(0o077);
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'trident-regtest-'));
 const env={HOME:dir,PATH:bin+':/usr/bin:/bin',RUST_LOG:'info',RUST_MIN_STACK:'33554432'};
 const logPath=path.join(dir,'node.log');
 const logFd=fs.openSync(logPath,'w',0o600);
 const peerFd=fs.openSync(path.join(dir,'peer.log'),'w',0o600);
 const seen=new Set();
 const reportOnce=(key)=>{if(!seen.has(key)){seen.add(key);console.log(key)}};
 let node,peer,stage='initialise';
 const cli=(name,...args)=>execFileSync(path.join(bin,'neptune-cli'),['--port',name==='b'?'9899':'9799','--data-dir',path.join(dir,name),...args],{
   cwd:dir,env,stdio:['ignore','pipe','pipe'],encoding:'utf8',timeout:30000,maxBuffer:65536
 }).trim();
 const nth=(name,index='0')=>cli(name,'nth-receiving-address',index,'generation','--network','regtest');
 try{
  stage='generate';
  for(const name of ['a','b'])cli(name,'generate-wallet','--network','regtest');
  console.log('Two fresh regtest wallets generated');
  stage='derive';
  const a=nth('a'),b=nth('b');
  if(!a||!b||a===b)throw Error();
  console.log('Independent generation addresses differ');
  stage='backup';
  fs.cpSync(path.join(dir,'a'),path.join(dir,'restore'),{recursive:true});
  if(nth('restore')!==a)throw Error();
  console.log('Copied wallet state reproduces the first address');
  stage='seed recovery';
  // Only the brand-new disposable wallet. Pipe words privately, never as arguments.
  {
   const words=[...cli('a','export-seed-phrase','--network','regtest')
     .matchAll(/^(\d+)\. ([a-z]+)$/gm)];
   if(words.length!==18||words.some((m,i)=>Number(m[1])!==i+1))throw Error();
   const input=Buffer.from(words.map(m=>m[2]).join('\n')+'\n');
   try{
    execFileSync(path.join(bin,'neptune-cli'),['--data-dir',path.join(dir,'recovered'),
      'import-seed-phrase','--network','regtest'],{
      cwd:dir,env,input,stdio:['pipe','ignore','ignore'],timeout:30000
    });
   }finally{input.fill(0)}
  }
  const later=nth('a','7');
  if(nth('recovered')!==a||later===a||nth('recovered','7')!==later)throw Error();
  console.log('Fresh seed import reproduced two different address indices');
  stage='address format';
  console.log('Generation address length',a.length);
  address(a);address(b);
  console.log('Both native addresses passed TRIDENT validation');
  stage='startup';
  node=spawn(path.join(bin,'neptune-core'),['--network','regtest','--peer-listen-addr','127.0.0.1','--tx-proving-capability','singleproof','--data-dir',path.join(dir,'a')],{env,cwd:dir,stdio:['ignore',logFd,logFd]});
  for(let i=0;i<120;i++){
   await sleep(1000);
   if(node.exitCode!==null)throw Error();
   let net;
   try{net=cli('a','network')}catch{continue}
   stage='network';
   if(net==='')continue;
   if(net!=='regtest')throw Error();
   stage='read-only probe';
   console.log(probe(cmd=>cli('a',cmd)));
   stage='receive';
   address(cli('a','next-receiving-address'));
   console.log('Node-backed receive address accepted');
   stage='mock regtest funding';
   const funding=await fundDisposableRegtest((...args)=>{
    try{return cli('a',...args)}catch(error){
     if(['network','block-height','confirmed-available-balance','mine-blocks-to-wallet'].includes(args[0]))
      reportOnce('Funding CLI '+args[0]+' '+classify(error));
     throw error
    }
   },{report:message=>console.log('Funding:',message)});
   console.log('Disposable regtest funding verified:',funding);
   stage='two wallet payment';
   peer=spawn(path.join(bin,'neptune-core'),['--network','regtest','--peer-listen-addr','127.0.0.1',
    '--rpc-port','9899','--peer-port','9898','--quic-port','9900','--tcp-port','9901',
    '--peer','/ip4/127.0.0.1/udp/9800/quic-v1','--tx-proving-capability','proofcollection',
    '--data-dir',path.join(dir,'b')],{env,cwd:dir,stdio:['ignore',peerFd,peerFd]});
   const payment=await twoWalletPayment((...args)=>cli('a',...args),(...args)=>cli('b',...args),
    {report:message=>console.log('Payment:',message)});
   console.log('Disposable two-wallet payment verified:',payment);
   return
  }
  throw Error();
 }catch(error){
  if(stage==='two wallet payment')for(const [name,child] of [['sender',node],['recipient',peer]])if(child)
   console.log('Payment node',name,child.exitCode===null&&child.signalCode===null?'running':'stopped',Number.isInteger(child.exitCode)?child.exitCode:'none',
    ['SIGTERM','SIGKILL','SIGABRT','SIGSEGV'].includes(child.signalCode)?child.signalCode:'none');
  if(stage==='mock regtest funding'&&node){
   console.log('Native process state:', node.exitCode===null&&node.signalCode===null?'running':'stopped',
    Number.isInteger(node.exitCode)?node.exitCode:'none',
    ['SIGTERM','SIGKILL','SIGABRT','SIGSEGV'].includes(node.signalCode)?node.signalCode:'none');
   // File is private, bounded-read, and removed with disposable wallets. Only
   // source locations and fixed diagnostic categories can reach public logs.
   const fd=fs.openSync(logPath,'r');
   try{
    const size=fs.fstatSync(fd).size,buf=Buffer.alloc(Math.min(size,262144));
    fs.readSync(fd,buf,0,buf.length,Math.max(0,size-buf.length));
    const raw=buf.toString('utf8');
    for(const [label,pattern] of [
     ['mock block constructed',/Mined RegTest block of height 1(?:\D|$)/i],
     ['stack overflow',/stack overflow|overflowed its stack/i],['panic',/panicked at/i],['out of memory',/out of memory|memory allocation.*failed/i],
     ['block rejected',/block.*(?:invalid|reject)|invalid.*block/i],['rpc deadline',/deadline|timed out/i],
     ['shutdown',/shutting down|shutdown requested/i]])if(pattern.test(raw))console.log('Native log category:',label);
    const loc=raw.match(/panicked at ((?:neptune-[a-z0-9-]+\/src\/|src\/)[a-zA-Z0-9_\/-]+\.rs:\d+:\d+)/);
    if(loc)console.log('Native panic source:',loc[1]);
    buf.fill(0);
   }finally{fs.closeSync(fd)}
  }
  throw Error(stage+(error instanceof FundingError||error instanceof PaymentError?' ['+error.code+']':''))
 }
 finally{
  for(const child of [peer,node])if(child&&child.exitCode===null){
   child.kill('SIGTERM');
   for(let i=0;i<50&&child.exitCode===null&&child.signalCode===null;i++)await sleep(100);
   if(child.exitCode===null&&child.signalCode===null)child.kill('SIGKILL')
  }
  fs.closeSync(peerFd);fs.closeSync(logFd);
  fs.rmSync(dir,{recursive:true,force:true})
 }
}
main().catch(err=>{console.error('Regtest stopped at',err.message);process.exitCode=1});
