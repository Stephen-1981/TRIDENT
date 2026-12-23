"""Generate separate host-only full-block gate without changing original fixture."""
from pathlib import Path
root=Path(__file__).resolve().parents[2]
s=(root/"sync-lab/two-node.cjs").read_text()
assert s.count("'Node,Chain,Wallet'")==2
s=s.replace("'Node,Chain,Wallet'","'Node,Chain,Wallet,Archival'")
old="    stable();console.log('TRIDENT_SIGNED_ACTUAL_TWO_NODE_BLOCKS_ACCEPTED_HEIGHT_'+height);"
new="""    stable();console.log('TRIDENT_SIGNED_ACTUAL_TWO_NODE_BLOCKS_ACCEPTED_HEIGHT_'+height);
    if(height===3){
      const getFull=async (port,id)=>{
        const req={jsonrpc:'2.0',id:75,method:'archival_getBlock',params:[id]};
        const response=await fetch('http://127.0.0.1:'+port+'/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(req),redirect:'error',signal:AbortSignal.timeout(30000)});
        check(response.ok&&response.body);
        const reader=response.body.getReader(),chunks=[];let size=0;
        for(;;){const {done,value}=await reader.read();if(done)break;size+=value.length;check(size<=16*1024*1024);chunks.push(Buffer.from(value))}
        const raw=Buffer.concat(chunks),env=JSON.parse(raw.toString('utf8'));
        check(env.jsonrpc==='2.0'&&env.id===75&&!env.error&&env.result?.block&&env.result.block.proof!==null);
        return raw;
      };
      fs.writeFileSync(path.join(dir,'wallet-3.json'),source,{mode:0o600,flag:'wx'});
      for(let h=1;h<=3;h++){
        const id=anchors.get(h);check(digest.test(id));stable();
        const one=await getFull(9797,id),two=await getFull(9897,id);
        check(one.equals(two));stable();
        fs.writeFileSync(path.join(dir,'full-'+h+'.json'),one,{mode:0o600,flag:'wx'});
        console.log('TRIDENT_FULL_ARCHIVAL_BYTES_AGREE_HEIGHT_'+h);
      }
      const result=execFileSync(path.join(bin,'trident_full_block_verify'),[dir,...[1,2,3].map(h=>anchors.get(h))],{cwd:dir,env,stdio:['ignore','pipe','pipe'],encoding:'utf8',timeout:180000,maxBuffer:65536});
      for(const marker of ['TRIDENT_NATIVE_FULL_BLOCK_REGTEST_VALIDATED_HEIGHT_1','TRIDENT_NATIVE_FULL_BLOCK_REGTEST_VALIDATED_HEIGHT_2','TRIDENT_NATIVE_FULL_BLOCK_REGTEST_VALIDATED_HEIGHT_3','TRIDENT_NATIVE_FULL_BLOCK_WRONG_PARENT_AND_MISSING_PROOF_REJECTED','TRIDENT_NATIVE_FULL_BLOCK_REGTEST_MOCK_CONSENSUS_OK']){
        check(result.trim().split(/\\r?\\n/).includes(marker));console.log(marker);
      }
      stable();
    }"""
assert s.count(old)==1
(root/"sync-lab/chain-validation.generated.cjs").write_text(s.replace(old,new))
print("TRIDENT_FULL_BLOCK_HOST_VARIANT_GENERATED")
