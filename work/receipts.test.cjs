'use strict';
const {test}=require('node:test'),assert=require('node:assert/strict');
const {matchReceipts}=require('./receipts.js'),{probe}=require('./probe.cjs');
const requests=['A','B'].map(id=>({id,destination:'fixture-'+id,amountUnits:'4000000',expires:100}));
const pending={network:'regtest',destination:'fixture-B',amountUnits:'4000000',outputId:'o1',sequence:1,seenAt:1,state:'detected',locked:false};
const locked={...pending,state:'confirmed',sequence:2,locked:true};
const paid={...locked,sequence:3,locked:false},reversed={...paid,state:'reversed',sequence:4};
const match=(...events)=>matchReceipts(requests,events);
test('same amounts are matched by destination',()=>{
 assert.deepEqual(match(pending).rows.map(r=>r.state),['open','detected']);
 assert.deepEqual(match(locked).rows.map(r=>r.state),['open','locked']);
 assert.equal(match(locked,locked).available,'0');
 assert.equal(match(paid,paid).available,'4000000');
 assert.equal(match(paid,{...paid,outputId:'o2',destination:'fixture-A'}).available,'8000000')
});
test('replay and restart cannot revive reversed credit',()=>{
 const events=[paid,reversed,pending,locked,paid];
 const result=match(...JSON.parse(JSON.stringify(events)));
 assert.equal(result.available,'0');assert.equal(result.rows[1].state,'reversed');
 assert.deepEqual(result,match(...events.reverse()));
 assert.equal(match(reversed,{...paid,sequence:5}).available,'4000000')
});
test('unmatched, late, partial and excess receipts do not settle',()=>{
 assert.equal(match({...paid,destination:'other'}).available,'0');
 for(const x of [{seenAt:100},{amountUnits:'3999999'},{amountUnits:'4000001'}])
  assert.equal(match({...paid,...x}).rows[1].state,'review');
 assert.equal(match(paid,{...paid,outputId:'o2'}).rows[1].state,'review')
});
test('reject invalid network, amount and conflicting identities',()=>{
 for(const x of [{network:'main'},{amountUnits:'0'},{amountUnits:4},{locked:null},{sequence:-1},{amountUnits:'1e6'}])
  assert.throws(()=>match({...paid,...x}));
 assert.throws(()=>match(paid,{...paid,destination:'fixture-A'}));
 assert.throws(()=>match(reversed,paid,{...paid,locked:true}));
 assert.throws(()=>matchReceipts([requests[0],requests[0]],[]))
});
test('exact totals beyond Number precision',()=>{
 const amountUnits='9007199254740993';
 assert.equal(matchReceipts(requests.map(r=>({...r,amountUnits})),[{...paid,amountUnits}]).available,amountUnits)
});
const cli={'network':'regtest','block-height':'Block height: 123','confirmed-available-balance':'1234567.12345678'};
test('probe reads only expected fields and never returns balance',()=>{
 const calls=[];
 assert.deepEqual(probe(cmd=>{calls.push(cmd);return cli[cmd]}),{network:'regtest',height:'123',balanceDisplayReadable:true});
 assert.equal(calls.filter(x=>x==='network').length,4);
 assert.equal(calls.length,7)
});
test('probe refuses production before wallet query and rejects network switch',()=>{
 const calls=[];assert.throws(()=>probe(cmd=>{calls.push(cmd);return 'main'}));assert.deepEqual(calls,['network']);
 let count=0;assert.throws(()=>probe(cmd=>cmd==='network'&&++count===3?'main':cli[cmd]))
});
test('reject inconsistent node height and malformed CLI output',()=>{
 let h=0;assert.throws(()=>probe(cmd=>cmd==='block-height'?'Block height: '+(++h):cli[cmd]));
 for(const k of Object.keys(cli))assert.throws(()=>probe(cmd=>cmd===k?'unknown':cli[cmd]))
});
