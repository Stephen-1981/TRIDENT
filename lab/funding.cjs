'use strict';
// Isolated developer lab only; no public balances, addresses or real funds.
const {probe}=require('../work/probe.cjs');
class FundingError extends Error {
 constructor(code){super(code);this.name='FundingError';this.code=code}
}
const fail=code=>{throw new FundingError(code)};
function classify(error){
 if(error?.code==='ETIMEDOUT'||error?.signal==='SIGTERM')return 'cli-timeout';
 // Only known categories leave the lab. Never print the CLI's stdout/stderr.
 const raw=String(error?.stderr??'');
 if(/deadline|timed out|timeout/i.test(raw))return 'rpc-deadline';
 if(/connection refused|os error 111/i.test(raw))return 'connection-refused';
 if(/connection (?:reset|closed)|broken pipe|transport.*closed/i.test(raw))return 'connection-closed';
 if(/could not read|failed to read.*cookie|no such file|not found/i.test(raw))return 'rpc-unavailable';
 if(/wrong network|not supported on (?:this )?network/i.test(raw))return 'wrong-network';
 if(/not in blockchain|block not added|failed to mine/i.test(raw))return 'block-not-accepted';
 if(/panicked at/i.test(raw))return 'native-panic';
 return 'cli-command-failed';
}
function inspect(call,phase){
 let before,display,after;
 try{before=probe(call)}catch{fail(phase+'-probe-before-failed')}
 try{display=call('confirmed-available-balance')}catch{fail(phase+'-balance-read-failed')}
 if(!/^[0-9]+\.[0-9]{8}$/.test(display))fail(phase+'-balance-format');
 try{after=probe(call)}catch{fail(phase+'-probe-after-failed')}
 if(before.height!==after.height)fail(phase+'-unstable-height');
 return {height:BigInt(after.height),positive:/[1-9]/.test(display)};
}
async function fundDisposableRegtest(call,{wait=ms=>new Promise(resolve=>setTimeout(resolve,ms)),report=()=>{},attempts=120}={}){
 const before=inspect(call,'initial');
 if(before.height!==0n||before.positive)fail('initial-not-empty-genesis');
 if(call('network')!=='regtest')fail('wrong-network');
 report('initial empty genesis confirmed');
 // Issue once, even if an RPC deadline occurs. A timed-out command may still
 // complete server-side; observe the chain rather than retrying the mutation.
 let acknowledged=false,commandStatus;
 try{
  const result=call('mine-blocks-to-wallet','1');
  acknowledged=result.endsWith('Command completed successfully');
  commandStatus=acknowledged?'acknowledged':'unexpected-response';
 }catch(error){commandStatus=classify(error)}
 report('mock block command '+commandStatus);
 let last='post-not-observed';
 for(let i=0;i<attempts;i++){
  // The pinned debug build includes a variable-duration mock-PoW search.
  // Keep the mutation single-shot and give read-only observations time to settle.
  await wait(i?1000:0);
  if(i&&i%30===0)report('still observing funding after '+i+' probes');
  let after;
  try{after=inspect(call,'post')}catch(error){
   if(!(error instanceof FundingError))throw error;
   last=error.code;continue
  }
  if(after.height>1n)fail('post-height-exceeds-one');
  if(after.height===1n&&after.positive){
   return {height:'1',confirmedAvailablePositive:true,commandAcknowledged:acknowledged}
  }
  last=after.height===1n?'post-height-one-balance-zero':'post-height-zero';
 }
 fail(commandStatus+'-'+last);
}
module.exports={fundDisposableRegtest,FundingError,classify};
