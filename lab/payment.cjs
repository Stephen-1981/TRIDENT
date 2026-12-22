'use strict';
// A disposable two-node regtest payment; never use with funded or public nodes.
const {address}=require('../work/core.js');
const {classify}=require('./funding.cjs');
const hex=/^[0-9a-f]{80}$/i, zero='0.00000000', amount='0.10000000';
class PaymentError extends Error{constructor(code){super(code);this.code=code}}
const fail=code=>{throw new PaymentError(code)};
function lines(s){const a=s.trim().split(/\r?\n/);if(!a.length||a.some(x=>!hex.test(x)))fail('invalid-digest-list');return a.map(x=>x.toLowerCase())}
function net(call){
 const network=call('network');
 // Pinned CLI can exit zero with empty stdout when RPC is not ready.
 if(network==='')fail('network-not-ready');
 if(network!=='regtest')fail('wrong-network');
}
function view(call){
 net(call);const h=call('block-height').match(/^Block height: ([0-9]+)$/),tip=call('tip-digest'),balance=call('confirmed-available-balance');
 if(!h||!hex.test(tip)||!/^\d+\.\d{8}$/.test(balance))fail('invalid-wallet-view');
 net(call);if(call('block-height')!=='Block height: '+h[1]||call('tip-digest')!==tip)fail('unstable-wallet-view');
 return {height:Number(h[1]),tip:tip.toLowerCase(),balance};
}
async function until(read,wait,attempts,code){
 for(let i=0;i<attempts;i++){await wait(i?1000:0);try{const result=read();if(result)return result}catch(error){if(error?.message==='wrong-network')throw error}}
 fail(code)
}
async function twoWalletPayment(a,b,{wait=ms=>new Promise(r=>setTimeout(r,ms)),report=()=>{},attempts=60}={}){
 const baseline=await until(()=>{
  const x=view(a),y=view(b);
  if(x.height===1&&y.height===1&&x.tip===y.tip&&x.balance!==zero&&y.balance===zero&&
     a('mempool-tx-count')==='0'&&b('mempool-tx-count')==='0')return x;
 },wait,attempts,'sync-or-empty-wallet-gate');
 report('independent recipient synced at sender tip; empty balance and mempools');
 net(a);net(b);
 const receiving=address(b('next-receiving-address'));
 net(a);net(b);
 let acknowledged=false,status,expectedTx=null;
 // Exactly one send, no retries even on RPC timeout. These are disposable test
 // funds, in a loopback namespace with an initially empty recipient.
 try{
  const response=a('send',receiving,amount,'0.01','trident-regtest','on-chain','on-chain','--accept-lustrations');
  const match=response.match(/Successfully created transaction: ([0-9a-f]{80})/i);
  acknowledged=!!match;if(match)expectedTx=match[1].toLowerCase();
  status=acknowledged?'acknowledged':'unexpected-response';
 }catch(error){status=classify(error)}
 report('test send '+status);
 const observed=await until(()=>{
  net(a);net(b);
  if(b('unconfirmed-available-balance')!==amount||b('confirmed-available-balance')!==zero)return;
  const ids=lines(a('list-mempool-transaction-ids'));
  if(ids.length!==1||(expectedTx&&ids[0]!==expectedTx))return;
  const outputs=lines(a('mempool-tx-outputs',ids[0]));
  if(new Set(outputs).size!==outputs.length)return;
  return {outputs};
 },wait,attempts,'unconfirmed-recipient-or-mempool-gate');
 report('exact test amount detected in recipient mempool; sender outputs captured privately');
 // Allow the proof upgrade to propagate, per the upstream integration test.
 await wait(5000);
 const preA=view(a),preB=view(b);
 if(preA.height!==1||preB.height!==1||preA.tip!==baseline.tip||preB.tip!==baseline.tip||preB.balance!==zero)
  fail('unexpected-chain-change-before-confirmation');
 net(a);net(b);let mineStatus;
 try{mineStatus=a('mine-blocks-to-wallet','1').endsWith('Command completed successfully')?'acknowledged':'unexpected-response'}
 catch(error){mineStatus=classify(error)}
 report('confirmation block command '+mineStatus);
 await until(()=>{
  const x=view(a),y=view(b);
  if(x.height!==2||y.height!==2||x.tip!==y.tip||x.tip===baseline.tip||y.balance!==amount)return;
  const outputs=new Set(lines(a('block-outputs',x.tip)));
  const peerOutputs=new Set(lines(b('block-outputs',y.tip)));
  if(!observed.outputs.every(v=>outputs.has(v)&&peerOutputs.has(v)))return;
  if(b('unconfirmed-available-balance')!==amount)return;
  return true;
 },wait,attempts,'confirmed-recipient-or-output-inclusion-gate');
 return {height:'2',recipientConfirmedExact:true,transactionOutputsIncluded:true,sendAcknowledged:acknowledged,confirmationAcknowledged:mineStatus==='acknowledged'};
}
module.exports={twoWalletPayment,PaymentError};
