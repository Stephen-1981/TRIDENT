'use strict';
const test=require('node:test'),assert=require('node:assert/strict');
const {fundDisposableRegtest}=require('./funding.cjs');
function fixture({network='regtest',initial='0.00000000',height='0',after='1.00000000',afterHeight='1',result='Command completed successfully'}={}){
 let calls=[],mined=false;
 return {calls,call:(cmd,...args)=>{
  calls.push([cmd,...args]);
  if(cmd==='network')return network;
  if(cmd==='block-height')return 'Block height: '+(mined?afterHeight:height);
  if(cmd==='confirmed-available-balance')return mined?after:initial;
  if(cmd==='mine-blocks-to-wallet'){mined=true;return result}
  throw Error('Unexpected CLI command')
 }};
}
test('one mock block must advance genesis and produce available test funds',()=>{
 const f=fixture();
 assert.deepEqual(fundDisposableRegtest(f.call),{height:'1',confirmedAvailablePositive:true});
 assert.deepEqual(f.calls.filter(c=>c[0]==='mine-blocks-to-wallet'),[['mine-blocks-to-wallet','1']])
});
test('reject mainnet, nonempty wallet and non-genesis before mining',()=>{
 for(const config of [{network:'main'},{initial:'1.00000000'},{height:'2'}]){
  const f=fixture(config);assert.throws(()=>fundDisposableRegtest(f.call));
  assert.equal(f.calls.some(c=>c[0]==='mine-blocks-to-wallet'),false)
 }
});
test('reject non-advancing chain, zero payout, malformed response or failed command',()=>{
 for(const config of [{afterHeight:'0'},{after:'0.00000000'},{after:'garbled'},{result:'failed'}])
  assert.throws(()=>fundDisposableRegtest(fixture(config).call))
});
