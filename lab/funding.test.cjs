'use strict';
const test=require('node:test'),assert=require('node:assert/strict');
const {fundDisposableRegtest,classify}=require('./funding.cjs');
const options={wait:async()=>{},attempts:2};
function fixture({network='regtest',initial='0.00000000',height='0',after='1.00000000',afterHeight='1',result='Command completed successfully',error=null}={}){
 let calls=[],mined=false;
 return {calls,call:(cmd,...args)=>{
  calls.push([cmd,...args]);
  if(cmd==='network')return network;
  if(cmd==='block-height')return 'Block height: '+(mined?afterHeight:height);
  if(cmd==='confirmed-available-balance')return mined?after:initial;
  if(cmd==='mine-blocks-to-wallet'){mined=true;if(error)throw error;return result}
  throw Error('Unexpected CLI command')
 }};
}
test('one mock block must advance genesis and produce available test funds',async()=>{
 const f=fixture();
 assert.deepEqual(await fundDisposableRegtest(f.call,options),{height:'1',confirmedAvailablePositive:true,commandAcknowledged:true});
 assert.deepEqual(f.calls.filter(c=>c[0]==='mine-blocks-to-wallet'),[['mine-blocks-to-wallet','1']])
});
test('reject mainnet, nonempty wallet and non-genesis before mining',async()=>{
 for(const config of [{network:'main'},{initial:'1.00000000'},{height:'2'}]){
  const f=fixture(config);await assert.rejects(fundDisposableRegtest(f.call,options));
  assert.equal(f.calls.some(c=>c[0]==='mine-blocks-to-wallet'),false)
 }
});
test('reject non-advancing chain, zero payout, malformed response and oversized height',async()=>{
 for(const [config,expected] of [[{afterHeight:'0'},/post-height-zero/],[{after:'0.00000000'},/post-height-one-balance-zero/],[{after:'garbled'},/post-probe-before-failed/],[{afterHeight:'2'},/post-height-exceeds-one/]]){
  const f=fixture(config);await assert.rejects(fundDisposableRegtest(f.call,options),expected)
 }
});
test('deadline with observed funding is distinguished from acknowledged command',async()=>{
 const f=fixture({error:{stderr:'rpc deadline exceeded PRIVATE'}});
 assert.deepEqual(await fundDisposableRegtest(f.call,options),{height:'1',confirmedAvailablePositive:true,commandAcknowledged:false});
 assert.equal(f.calls.filter(c=>c[0]==='mine-blocks-to-wallet').length,1)
});
test('failed command with no funding reports only a category, never raw data',async()=>{
 const f=fixture({error:{stderr:'rpc deadline exceeded PRIVATE'},afterHeight:'0',after:'0.00000000'});
 const report=[];
 await assert.rejects(fundDisposableRegtest(f.call,{...options,report:s=>report.push(s)}),{message:'rpc-deadline-post-height-zero'});
 assert.ok(!report.join(' ').includes('PRIVATE'));
 assert.equal(f.calls.filter(c=>c[0]==='mine-blocks-to-wallet').length,1)
});

test('CLI failure categories classify deadline and closed/refused connections without raw errors',()=>{
 assert.equal(classify({stderr:'Error: the request exceeded its deadline PRIVATE'}),'rpc-deadline');
 assert.equal(classify({stderr:'Connection refused (os error 111) PRIVATE'}),'connection-refused');
 assert.equal(classify({stderr:'Transport closed PRIVATE'}),'connection-closed');
 assert.equal(classify({stderr:'PRIVATE'}),'cli-command-failed');
});

test('late block after an RPC deadline is observed without a second mutation',async()=>{
 let mutated=false,probes=0,sendCount=0;
 const call=(cmd,...args)=>{
  if(cmd==='network')return 'regtest';
  if(cmd==='mine-blocks-to-wallet'){assert.deepEqual(args,['1']);mutated=true;sendCount++;throw {stderr:'rpc deadline exceeded PRIVATE'}}
  if(cmd==='block-height')return 'Block height: '+(mutated&&probes>=30?'1':'0');
  if(cmd==='confirmed-available-balance')return mutated&&probes>=30?'1.00000000':'0.00000000';
  throw Error('unexpected command');
 };
 const result=await fundDisposableRegtest(call,{wait:async()=>{probes++}});
 assert.equal(result.confirmedAvailablePositive,true);assert.equal(result.commandAcknowledged,false);assert.equal(sendCount,1);assert.equal(probes,30);
});
