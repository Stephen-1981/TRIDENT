'use strict';
const test=require('node:test'),assert=require('node:assert/strict');
const {recoverConfirmedRecipient,verifyRecoveredRestart}=require('./recovery.cjs');
const tip='a'.repeat(80),amount='0.10000000',zero='0.00000000';
function fixture({wrongNetwork=false,wrongTip=false,wrongBalance=false,duplicate=false,noCompletion=false,auto=false}={}){
 let scans=0,completed=0,derivation=0,trace=[];
 function call(isRestore,cmd,...args){
  trace.push([isRestore,cmd,...args]);
  switch(cmd){
   case 'network':return isRestore&&wrongNetwork?'main':'regtest';
   case 'block-height':return 'Block height: 2';
   case 'tip-digest':return isRestore&&wrongTip?'b'.repeat(80):tip;
   case 'confirmed-available-balance':return !isRestore?amount:scans?(wrongBalance||duplicate&&scans>1?'0.20000000':amount):auto?amount:zero;
   case 'get-derivation-index':return isRestore?String(derivation):'1';
   case 'set-derivation-index':assert.ok(isRestore);assert.deepEqual(args,['generation','1']);derivation=1;return 'done';
   case 'rescan':assert.ok(isRestore);assert.deepEqual(args,['announced','2','2']);scans++;if(!noCompletion)completed++;return 'Rescan started. Please check application log for progress.';
   default:throw Error('unexpected command')
  }
 }
 return {a:(...args)=>call(false,...args),b:(...args)=>call(true,...args),trace,options:{expectedIndex:1,wait:async()=>{},attempts:2,completionCount:()=>completed}};
}
test('historical seed-only recovery requires two completed scans and exact amount, including restart check',async()=>{
 const f=fixture();assert.deepEqual(await recoverConfirmedRecipient(f.a,f.b,f.options),{height:'2',seedOnlyRecoveredExact:true,rescanCompletedTwice:true,automaticBalanceBeforeRescan:false});
 assert.deepEqual(await verifyRecoveredRestart(f.a,f.b,f.options),{restartConfirmedExact:true});
 assert.equal(f.trace.filter(x=>x[1]==='rescan').length,2);
});
test('automatic recovery is distinguished from an initially empty wallet',async()=>{
 const f=fixture({auto:true});assert.equal((await recoverConfirmedRecipient(f.a,f.b,f.options)).automaticBalanceBeforeRescan,true)
});
test('wrong network or mismatched chain never starts a rescan',async()=>{
 for(const c of [{wrongNetwork:true},{wrongTip:true}]){const f=fixture(c);await assert.rejects(recoverConfirmedRecipient(f.a,f.b,f.options));assert.equal(f.trace.filter(x=>x[1]==='rescan').length,0)}
});
test('missing scan completion, incorrect amount or duplicate credit cannot pass',async()=>{
 for(const c of [{noCompletion:true},{wrongBalance:true},{duplicate:true}]){const f=fixture(c);await assert.rejects(recoverConfirmedRecipient(f.a,f.b,f.options));assert.equal(f.trace.filter(x=>x[1]==='rescan').length,c.duplicate?2:1)}
});
