'use strict';
// Read-only, local feasibility probe. Never export raw wallet status.
const {execFileSync}=require('node:child_process');
function probe(call){
 const check=()=>{if(call('network')!=='regtest')throw Error('Only an isolated regtest node is supported.')};
 const height=()=>{
  const m=/^Block height: ([0-9]+)$/.exec(call('block-height'));
  if(!m)throw Error('Unrecognised height');
  return m[1]
 };
 check();const before=height();check();
 const display=call('confirmed-available-balance');
 check();const after=height();check();
 if(!/^[0-9]+\.[0-9]{8}$/.test(display))throw Error('Unrecognised CLI amount format');
 if(before!==after)throw Error('Height changed during probe. Retry.');
 return {network:'regtest',height:after,balanceDisplayReadable:true}
}
if(require.main===module){
 try{
  console.log(JSON.stringify(probe(command=>execFileSync('neptune-cli',[command],{
   timeout:15000,encoding:'utf8',stdio:['ignore','pipe','ignore'],maxBuffer:4096
  }).trim())))
 }catch(e){
  console.error(e.code==='ENOENT'?'neptune-cli is not installed or is missing from PATH.':
   'Probe stopped. Check the regtest network, stable height and CLI compatibility.');
  process.exitCode=1
 }
}
module.exports={probe};
