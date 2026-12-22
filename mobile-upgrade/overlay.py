#!/usr/bin/env python3
"""Isolated proof-collection relay/foreign upgrade test (mock regtest proofs)."""
from pathlib import Path
root=Path(__file__).resolve().parent.parent
mobile=root/"mobile-send"
p=mobile/"send.rs"
s=p.read_text()
start=s.index("    // A genuine STARK for this transaction's generation-address lock claim.")
end=s.index("\n}\nfn main(){",start)
s=s[:start]+'''    let tx=Transaction{kernel:witness.kernel.clone(),proof:TransactionProof::ProofCollection(ProofCollection::produce_mock(&witness,true))};
    assert!(tx.is_valid(Network::RegTest,consensus).await);
    let expected=tx.kernel.clone();
    let exported=RpcTransaction::try_from(tx).expect("public mock proof collection only");
    let bytes=serde_json::to_vec(&exported).expect("serialize public mock collection");
    let decoded:Transaction=serde_json::from_slice::<RpcTransaction>(&bytes).expect("RPC roundtrip").into();
    assert!(matches!(&decoded.proof,TransactionProof::ProofCollection(_))&&decoded.kernel==expected&&decoded.is_valid(Network::RegTest,consensus).await);
    write_new(&base.join("transaction.json"),&bytes);
    println!("TRIDENT_ANDROID_REGTEST_PUBLIC_COLLECTION_EXPORTED");
'''+s[end:]
p.write_text(s)
p=mobile/"fixture.cjs"
s=p.read_text()
def change(old,new):
    global s
    if s.count(old)!=1:raise RuntimeError("unexpected pinned send harness")
    s=s.replace(old,new)
change("{report:message=>console.log('Funding:',message)}","{attempts:270,report:message=>console.log('Funding:',message)}")
change("'--rpc-modules','Node,Chain,Wallet'","'--rpc-modules','Node,Chain,Wallet,Mempool'")
change("  stage='start recipient';","  const reward=address(cli('a','next-receiving-address'));check(reward.startsWith('nolgar1'));\n  stage='start recipient and proof upgrader';")
change("'--rpc-port','9899','--peer-port'","'--listen-rpc','127.0.0.1:9897','--rpc-modules','Node,Chain,Wallet,Mempool','--rpc-port','9899','--peer-port'")
change("'--tx-proving-capability','proofcollection'","'--tx-proving-capability','singleproof','--tx-proof-upgrading','--min-gobbling-fee','0.001','--gobbling-fraction','0.6','--mining-address',reward")
change("  const raw=fs.readFileSync(file,'utf8'),parsed=JSON.parse(raw);","""  const parseExact=raw=>JSON.parse(raw,(k,v,ctx)=>typeof v==='number'&&!Number.isSafeInteger(v)&&/^-?\\d+$/.test(ctx?.source??'')?BigInt(ctx.source):v);
  const exactJson=v=>JSON.stringify(v,(k,x)=>typeof x==='bigint'?JSON.rawJSON(x.toString()):x);
  // RPC object keys may be reordered by serde_json::Value. Compare the
  // semantic pinned AbsoluteIndexSet fields, preserving all 45 distances in
  // their exact order and full precision of the u128 minimum.
  const sameIndices=(a,b)=>{
    if(!a||!b||!Array.isArray(a.distances)||!Array.isArray(b.distances)||
      a.distances.length!==45||b.distances.length!==45||a.minimum===undefined||b.minimum===undefined)return false;
    const valid=v=>(typeof v==='number'&&Number.isSafeInteger(v)&&v>=0)||(typeof v==='bigint'&&v>=0n)||(typeof v==='string'&&/^[0-9]+$/.test(v));
    if(!valid(a.minimum)||!valid(b.minimum)||BigInt(a.minimum)>(1n<<128n)-1n||BigInt(a.minimum)!==BigInt(b.minimum))return false;
    return a.distances.every((d,i)=>Number.isInteger(d)&&d>=0&&d<1048576&&d===b.distances[i]);
  };
  {const d=Array.from({length:45},(_,i)=>i);const a={minimum:18446744073709551617n,distances:d},b={distances:d.slice(),minimum:18446744073709551617n};check(sameIndices(a,b));check(!sameIndices(a,{...b,minimum:b.minimum+1n}));check(!sameIndices(a,{...b,distances:d.slice().reverse()}));check(!sameIndices(a,{...b,minimum:Number(b.minimum)}));console.log('TRIDENT_REGTEST_EXACT_INDEX_COMPARE_SELFTEST_OK')}
  const raw=fs.readFileSync(file,'utf8'),parsed=parseExact(raw);""")
change("parsed.kernel?.outputs?.length===1&&parsed.kernel.coinbase===null&&typeof parsed.proof==='string'&&\n    /^0x[0-9a-f]{16,64}$/i.test(parsed.proof)","parsed.kernel?.outputs?.length===1&&parsed.kernel.coinbase===null&&parsed.proof&&typeof parsed.proof==='object'&&typeof parsed.proof.removalRecordsIntegrity==='string'&&typeof parsed.proof.collectLockScripts==='string'")
change("  stage='submit Android regtest mock-proof transaction';","  stage='submit Android regtest mock proof collection';")
start=s.index("  stage='verify exact device send recipient mempool';")
end=s.index("  await sleep(5000);net();",start)
s=s[:start]+'''  stage='observe foreign proof collection and upgraded single proof';
  const reported=new Set();
  function once(key,detail){if(!reported.has(key)){reported.add(key);console.log('Upgrade diagnostic: '+key+' '+detail)}}
  async function rpc(port,method,params=[]){
    const response=await fetch('http://127.0.0.1:'+port+'/',{method:'POST',headers:{'content-type':'application/json'},body:exactJson({jsonrpc:'2.0',id:85,method,params}),redirect:'error',signal:AbortSignal.timeout(5000)});
    const body=parseExact(await response.text());
    if(!response.ok||body.jsonrpc!=='2.0'||body.id!==85||body.error||!body.result){
      once(port+' '+method+' rejected','HTTP '+response.status+' RPC code '+(Number.isInteger(body.error?.code)?body.error.code:'none'));
      throw Error('read-only mempool RPC rejected');
    }
    return body.result;
  }
  async function current(port){
    const ids=(await rpc(port,'mempool_transactions')).transactions;
    if(!Array.isArray(ids)||ids.length!==1){once(port+' ids','count '+(Array.isArray(ids)?ids.length:'invalid-shape'));return null;}
    const id=ids[0],proof=(await rpc(port,'mempool_getTransactionProof',[id])).proof;
    const kernel=(await rpc(port,'mempool_getTransactionKernel',[id])).kernel;
    once(port+' proof '+(typeof proof),'kernel '+(kernel?'present':'missing'));
    return {id,proof,kernel};
  }
  let sawCollection=false,expectedOutputs,upgradedFeePercent=null;
  for(let i=0;i<150;i++){
    net();check(cli('a','tip-digest')===tip2&&cli('b','tip-digest')===tip2);
    let left,right;
    try{left=await current(9797)}catch(e){once('A read exception',e.name);}
    try{right=await current(9897)}catch(e){once('B read exception',e.name);}
    for(const item of [left,right]){
      if(item?.proof&&typeof item.proof==='object'&&item.kernel&&exactJson(item.kernel.outputs)===exactJson(parsed.kernel.outputs)&&
         item.kernel.inputs[0]?.absoluteIndices!==undefined&&parsed.kernel.inputs[0].absoluteIndices!==undefined&&
         sameIndices(item.kernel.inputs[0].absoluteIndices,parsed.kernel.inputs[0].absoluteIndices)){
        if(!sawCollection)console.log('TRIDENT_REGTEST_FOREIGN_COLLECTION_SEEN');
        sawCollection=true;
      }else if(item?.proof&&typeof item.proof==='object'&&item.kernel){
        once('collection match','outputs '+(exactJson(item.kernel.outputs)===exactJson(parsed.kernel.outputs))+' input '+(sameIndices(item.kernel.inputs?.[0]?.absoluteIndices,parsed.kernel.inputs[0].absoluteIndices)));
      }
    }
    if(left&&right&&typeof left.proof==='string'&&typeof right.proof==='string'&&left.proof===right.proof&&exactJson(left.id)===exactJson(right.id)&&
      left.kernel&&right.kernel&&exactJson(left.kernel)===exactJson(right.kernel)){
      const k=left.kernel,originalFee=BigInt(parsed.kernel.fee),remainingFee=BigInt(k.fee);
      const fraction=(originalFee-remainingFee)*1000n/originalFee;
      once('single proof matching','inputs '+k.inputs?.length+' outputs '+k.outputs?.length+' merge '+k.mergeBit+' original output '+k.outputs?.some(o=>exactJson(o)===exactJson(parsed.kernel.outputs[0]))+' fee share '+Number(fraction)/10+' recipient exact '+(cli('b','unconfirmed-available-balance')==='0.09000000'));
      if(k.inputs?.length===1&&k.outputs?.length===2&&k.coinbase===null&&k.mergeBit===true&&
        sameIndices(k.inputs[0].absoluteIndices,parsed.kernel.inputs[0].absoluteIndices)&&
        k.outputs.some(o=>exactJson(o)===exactJson(parsed.kernel.outputs[0]))&&
        remainingFee>0n&&fraction>=599n&&fraction<=601n&&
        cli('b','unconfirmed-available-balance')==='0.09000000'&&cli('b','confirmed-available-balance')==='0.00000000'){
        const x=list(cli('a','list-mempool-transaction-ids')),y=list(cli('b','list-mempool-transaction-ids'));
        if(x.length===1&&y.length===1&&x[0]===y[0]){
          expectedOutputs=list(cli('a','mempool-tx-outputs',x[0]));
          check(expectedOutputs.length===2&&new Set(expectedOutputs).size===2);
          upgradedFeePercent=Number(fraction)/10;break;
        }
      }
    }
    await sleep(1000);
  }
  if(!sawCollection||!expectedOutputs||upgradedFeePercent===null){
    for(const node of ['a','b']){
      let summary='unavailable';try{summary='mempool '+cli(node,'mempool-tx-count')+' recipient-exact '+(cli('b','unconfirmed-available-balance')==='0.09000000')}catch{}
      console.log('Upgrade diagnostic node '+node+': '+summary);
      const file=path.join(dir,node+'.log'),fd=fs.openSync(file,'r');
      try{const size=fs.fstatSync(fd).size,buf=Buffer.alloc(Math.min(size,256*1024));fs.readSync(fd,buf,0,buf.length,Math.max(0,size-buf.length));const logs=buf.toString('utf8');
        for(const [label,pattern] of [['upgrade start',/Proof-upgrader.*(?:start|job)/i],['gobble merge done',/Proof-upgrader merging with gobbler: Done/i],['gobbler produced',/Done producing gobbler-transaction/i],['upgrade error',/proof.upgrad[^\\n]*(?:error|failed)/i],['mempool rejected',/mempool[^\\n]*(?:rejected|invalid)/i]])if(pattern.test(logs))console.log('Upgrade diagnostic node '+node+' log category '+label);
        buf.fill(0)
      }finally{fs.closeSync(fd)}
    }
  }
  check(sawCollection&&expectedOutputs&&upgradedFeePercent!==null);
  console.log('TRIDENT_REGTEST_FOREIGN_COLLECTION_RAISED_TO_SINGLE_PROOF_ON_TWO_NODES');
  console.log('TRIDENT_REGTEST_UPGRADER_FEE_FRACTION_PERCENT='+upgradedFeePercent);
  console.log('TRIDENT_ANDROID_SEND_EXACT_RECIPIENT_MEMPOOL');
'''+s[end:]
p.write_text(s)
p=mobile/"check.sh"
s=p.read_text().replace("timeout 780 sudo unshare","timeout 1200 sudo unshare").replace("for i in {1..240}; do","for i in {1..420}; do")
start=s.index('printf \'%s\\n\' "$result" | grep -Ex')
end=s.index('printf \'%s\\n\' "$result"\n# Public RPC',start)
s=s[:start]+'''test "$result" = "$(printf '%s\\n%s\\n%s' TRIDENT_ANDROID_REGTEST_LUSTRATION_POLICY_VALIDATED TRIDENT_ANDROID_NATIVE_TRANSACTION_VM_VALIDATED TRIDENT_ANDROID_REGTEST_PUBLIC_COLLECTION_EXPORTED)"
'''+s[end:]
s=s.replace("echo TRIDENT_ANDROID_DEVICE_REGTEST_SEND_GATE_OK","echo TRIDENT_REGTEST_FOREIGN_COLLECTION_UPGRADE_AND_CONFIRM_GATE_OK")
p.write_text(s)
print("TRIDENT_DISPOSABLE_FOREIGN_UPGRADE_VARIANT_GENERATED")
