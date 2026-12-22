'use strict';
// Only used in the disposable three-node regtest lab; no monetary mutation.
const amount='0.10000000',zero='0.00000000',digest=/^[0-9a-f]{80}$/i;
class RecoveryError extends Error{constructor(code){super(code);this.code=code}}
const fail=code=>{throw new RecoveryError(code)};
function network(call){const n=call('network');if(n==='')fail('network-not-ready');if(n!=='regtest')fail('wrong-network')}
function view(call){
 network(call);const height=call('block-height'),tip=call('tip-digest'),balance=call('confirmed-available-balance');
 if(!/^Block height: \d+$/.test(height)||!digest.test(tip)||!/^\d+\.\d{8}$/.test(balance))fail('invalid-view');
 network(call);if(call('block-height')!==height||call('tip-digest')!==tip)fail('unstable-view');
 return {height,tip,balance}
}
function sameTip(x,y){return x.height==='Block height: 2'&&y.height===x.height&&x.tip===y.tip}
async function until(read,wait,attempts,code){
 for(let i=0;i<attempts;i++){await wait(i?1000:0);try{const v=read();if(v)return v}catch(e){if(e?.code==='wrong-network')throw e}}
 fail(code)
}
function index(call){const n=call('get-derivation-index','generation');if(!/^\d{1,2}$/.test(n)||Number(n)>16)fail('invalid-index');return Number(n)}
function assertSameConfirmed(original,restored){const x=view(original),y=view(restored);return sameTip(x,y)&&x.balance===amount&&y.balance===amount}
async function recoverConfirmedRecipient(original,restored,{expectedIndex,completionCount,wait=ms=>new Promise(r=>setTimeout(r,ms)),attempts=120,report=()=>{}}={}){
 if(!Number.isSafeInteger(expectedIndex)||expectedIndex<0||expectedIndex>16||typeof completionCount!=='function')fail('invalid-recovery-input');
 const initial=await until(()=>{const x=view(original),y=view(restored);if(sameTip(x,y)&&x.balance===amount&&(y.balance===zero||y.balance===amount))return y},wait,attempts,'restore-sync-gate');
 if(index(original)!==expectedIndex)fail('original-index-changed');
 const current=index(restored);
 if(current>expectedIndex)fail('restored-index-unexpected');
 network(original);network(restored);
 if(current<expectedIndex&&restored('set-derivation-index','generation',String(expectedIndex))!=='done')fail('derivation-registration-failed');
 if(index(restored)!==expectedIndex)fail('derivation-registration-unverified');
 report('restored seed node synced; recipient derivation index registered');
 // Native scan is asynchronous. Require a fresh completion marker each time
 // and exact confirmed amounts on the matching chain after it.
 for(let i=0;i<2;i++){
  const before=completionCount();
  network(original);network(restored);
  if(!sameTip(view(original),view(restored)))fail('tip-changed-before-rescan');
  if(restored('rescan','announced','2','2')!=='Rescan started. Please check application log for progress.')fail('rescan-not-acknowledged');
  await until(()=>completionCount()===before+1&&assertSameConfirmed(original,restored),wait,attempts,'rescan-completion-or-balance-gate');
  report(i?'repeat rescan exact without double credit':'historical rescan exact confirmed test balance');
 }
 return {height:'2',seedOnlyRecoveredExact:true,rescanCompletedTwice:true,automaticBalanceBeforeRescan:initial.balance===amount}
}
async function verifyRecoveredRestart(original,restored,{wait=ms=>new Promise(r=>setTimeout(r,ms)),attempts=120}={}){
 await until(()=>assertSameConfirmed(original,restored),wait,attempts,'restored-wallet-restart-gate');
 return {restartConfirmedExact:true}
}
module.exports={recoverConfirmedRecipient,verifyRecoveredRestart,RecoveryError};
