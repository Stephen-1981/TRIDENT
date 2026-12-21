'use strict';
// Synthetic receipt model. Sequence numbers come from an ordered observer,
// never block height. All amounts are integer strings in the fixture's scale.
function matchReceipts(requests,events){
 const validId=x=>typeof x==='string'&&/^[a-zA-Z0-9_-]{1,96}$/.test(x);
 const units=x=>typeof x==='string'&&/^[1-9][0-9]{0,63}$/.test(x);
 const targets=new Map(),ids=new Set(),latest=new Map(),seen=new Map();
 for(const r of requests){
  if(!r||!validId(r.id)||!validId(r.destination)||!units(r.amountUnits)||ids.has(r.id)||targets.has(r.destination)||
    (r.expires!==undefined&&(!Number.isSafeInteger(r.expires)||r.expires<0)))throw Error('Invalid or ambiguous request');
  ids.add(r.id);targets.set(r.destination,r)
 }
 for(const e of events){
  if(!e||e.network!=='regtest'||!validId(e.outputId)||!validId(e.destination)||!units(e.amountUnits)||
   !Number.isSafeInteger(e.sequence)||e.sequence<0||!Number.isSafeInteger(e.seenAt)||e.seenAt<0||
   !['detected','confirmed','reversed'].includes(e.state)||typeof e.locked!=='boolean')
   throw Error('Invalid regtest observation');
  const key=e.outputId+':'+e.sequence,signature=e.state+':'+e.locked;
  if(seen.has(key)&&seen.get(key)!==signature)throw Error('Conflicting observation');
  seen.set(key,signature);
  const prev=latest.get(e.outputId);
  if(prev){
   if(prev.destination!==e.destination||prev.amountUnits!==e.amountUnits||prev.seenAt!==e.seenAt)
    throw Error('Conflicting output identity');
   if(prev.sequence>=e.sequence)continue
  }
  latest.set(e.outputId,e)
 }
 const rows=requests.map(r=>{
  const all=[...latest.values()].filter(e=>e.destination===r.destination);
  const active=all.filter(e=>e.state!=='reversed');
  let state=all.length?'reversed':'open',available='0';
  if(active.length){
   const e=active[0];
   if(active.length!==1||e.amountUnits!==r.amountUnits||(r.expires!==undefined&&e.seenAt>=r.expires))state='review';
   else if(e.state==='detected')state='detected';
   else if(e.locked)state='locked';
   else {state='available';available=e.amountUnits}
  }
  return {id:r.id,state,available}
 });
 return {rows,available:rows.reduce((s,r)=>s+BigInt(r.available),0n).toString()}
}
if(typeof module!=='undefined')module.exports={matchReceipts};
