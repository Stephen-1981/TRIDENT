'use strict';
const test=require('node:test'),assert=require('node:assert/strict');
const {twoWalletPayment}=require('./payment.cjs');
function fakeAddress(){
 const chars='qpzry9x8gf2tvdw0s3jn54khce6mua7l',words=Array(3469).fill(2);
 let chk=1;
 for(let x of [3,3,3,3,3,3,0,14,15,12,7,1,18,...words,0,0,0,0,0,0]){
  let hi=chk>>>25;chk=(chk&0x1ffffff)*32^x;
  for(let j=0;j<5;j++)if(hi&(1<<j))chk^=[996825010,642813549,513874426,1027748829,705979059][j];
 }
 chk^=0x2bc830a3;
 for(let j=5;j>=0;j--)words.push(chk>>5*j&31);
 return 'nolgar1'+words.map(x=>chars[x]).join('');
}
const tip1='a'.repeat(80),tip2='b'.repeat(80),txid='c'.repeat(80),out='d'.repeat(80),address=fakeAddress();
function fixture({wrongNetwork=false,nonempty=false,sendTimeout=false,wrongAmount=false,missingOutput=false,wrongTip=false,emptyNetworkReads=0,recipientNetworkLostAtSend=false,recipientNetworkLostBeforeMine=false}={}){
 let phase=0,trace=[],recipientNetworkReads=0,addressIssued=false;
 const rpc=(id,cmd,...args)=>{
  trace.push([id,cmd,...args]);
  switch(cmd){
   case 'network':
    if(id==='b'){
     if(wrongNetwork)return 'main';
     if(recipientNetworkReads++<emptyNetworkReads||(recipientNetworkLostAtSend&&addressIssued)||(recipientNetworkLostBeforeMine&&phase===1&&trace.some(x=>x[1]==='mempool-tx-outputs')))return '';
    }
    return 'regtest';
   case 'block-height':return 'Block height: '+(phase===2?2:1);
   case 'tip-digest':return phase===2?(id==='b'&&wrongTip?'e'.repeat(80):tip2):tip1;
   case 'confirmed-available-balance':return id==='a'?'64.00000000':phase===2||nonempty?'0.10000000':'0.00000000';
   case 'unconfirmed-available-balance':return phase===0?'0.00000000':wrongAmount?'0.20000000':'0.10000000';
   case 'mempool-tx-count':return phase===1?'1':'0';
   case 'next-receiving-address':assert.equal(id,'b');addressIssued=true;return address;
   case 'send':assert.equal(id,'a');assert.equal(args[0],address);assert.equal(args[1],'0.10000000');phase=1;if(sendTimeout)throw {stderr:'deadline exceeded PRIVATE'};return 'Successfully created transaction: '+txid;
   case 'list-mempool-transaction-ids':return txid;
   case 'mempool-tx-outputs':assert.equal(args[0],txid);return out;
   case 'mine-blocks-to-wallet':assert.equal(id,'a');assert.deepEqual(args,['1']);phase=2;return 'Command completed successfully';
   case 'block-outputs':assert.equal(args[0],tip2);return missingOutput?'f'.repeat(80):out;
   default:throw Error('Unexpected command')
  }
 };
 return {a:(...args)=>rpc('a',...args),b:(...args)=>rpc('b',...args),trace}
}
const options={wait:async()=>{},attempts:2};
test('two-wallet proof requires exact amount, shared tip and included outputs',async()=>{
 const f=fixture();assert.deepEqual(await twoWalletPayment(f.a,f.b,options),{height:'2',recipientConfirmedExact:true,transactionOutputsIncluded:true,sendAcknowledged:true,confirmationAcknowledged:true});
 assert.equal(f.trace.filter(x=>x[1]==='send').length,1)
});
test('wrong network and nonempty recipient never send',async()=>{
 for(const config of [{wrongNetwork:true},{nonempty:true}]){const f=fixture(config);await assert.rejects(twoWalletPayment(f.a,f.b,options));assert.equal(f.trace.filter(x=>x[1]==='send').length,0)}
});
test('RPC timeout may be observed but never causes a duplicate send',async()=>{
 const f=fixture({sendTimeout:true});const evidence=await twoWalletPayment(f.a,f.b,options);assert.equal(evidence.sendAcknowledged,false);assert.equal(f.trace.filter(x=>x[1]==='send').length,1)
});
test('wrong recipient amount never mines; missing output or mismatched tip never passes',async()=>{
 for(const config of [{wrongAmount:true},{missingOutput:true},{wrongTip:true}]){const f=fixture(config);await assert.rejects(twoWalletPayment(f.a,f.b,options));if(config.wrongAmount)assert.equal(f.trace.filter(x=>x[1]==='mine-blocks-to-wallet').length,0)}
});

test('empty startup network reads retry without sending until confirmed regtest',async()=>{
 const f=fixture({emptyNetworkReads:1});const evidence=await twoWalletPayment(f.a,f.b,options);assert.equal(evidence.recipientConfirmedExact,true);
 assert.equal(f.trace.filter(x=>x[1]==='send').length,1);assert.ok(f.trace.filter(x=>x[0]==='b'&&x[1]==='network').length>2);
});
test('missing network cannot authorize a send or confirmation mutation',async()=>{
 for(const config of [{emptyNetworkReads:Infinity},{recipientNetworkLostAtSend:true},{recipientNetworkLostBeforeMine:true}]){
  const f=fixture(config);await assert.rejects(twoWalletPayment(f.a,f.b,options));
  assert.equal(f.trace.filter(x=>x[1]==='mine-blocks-to-wallet').length,0);
  assert.equal(f.trace.filter(x=>x[1]==='send').length,config.recipientNetworkLostBeforeMine?1:0);
 }
});
