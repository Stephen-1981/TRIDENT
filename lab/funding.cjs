'use strict';
// Isolated developer lab only; no public balances, addresses or real funds.
const {probe}=require('../work/probe.cjs');
function inspect(call){
 const before=probe(call);
 const display=call('confirmed-available-balance');
 if(!/^[0-9]+\.[0-9]{8}$/.test(display))throw Error('Malformed balance');
 const after=probe(call);
 if(before.height!==after.height)throw Error('Unstable lab height');
 return {height:BigInt(after.height),positive:/[1-9]/.test(display)};
}
function fundDisposableRegtest(call){
 const before=inspect(call);
 if(before.height!==0n||before.positive)throw Error('Expected empty genesis wallet');
 if(call('network')!=='regtest')throw Error('Wrong network');
 const result=call('mine-blocks-to-wallet','1');
 if(!result.endsWith('Command completed successfully'))throw Error('Mock block request failed');
 const after=inspect(call);
 if(after.height!==1n||!after.positive)throw Error('Mock block did not fund wallet');
 return {height:after.height.toString(),confirmedAvailablePositive:true};
}
module.exports={fundDisposableRegtest};
