//! Host-only disposable regtest full-block consensus boundary; mock proofs/PoW explicitly allowed.
use std::path::Path;
use neptune_consensus::block::{Block,block_validation_error::BlockValidationError};
use neptune_primitives::{network::Network,timestamp::Timestamp};
use neptune_rpc_api::model::{block::RpcBlock,message::{GetBlockResponse,GetBlocksResponse}};
use serde::Deserialize;
#[derive(Deserialize)]
struct Envelope<T>{jsonrpc:String,id:u64,result:T}
fn read<T:serde::de::DeserializeOwned>(base:&Path,name:&str,id:u64)->T{
    let p=base.join(name);
    assert!(std::fs::metadata(&p).is_ok_and(|m|m.is_file()&&m.len()>0&&m.len()<=16*1024*1024));
    let e:Envelope<T>=serde_json::from_slice(&std::fs::read(p).expect("bounded public fixture")).expect("typed RPC");
    assert!(e.jsonrpc=="2.0"&&e.id==id);e.result
}
async fn gate(base:&Path,anchors:Vec<String>){
    assert_eq!(anchors.len(),3);
    assert!(anchors.iter().all(|x|x.len()==80&&x.bytes().all(|c|c.is_ascii_hexdigit())));
    let network=Network::RegTest;
    assert!(network.use_mock_proof()&&network.allows_mock_pow());
    let wallet:GetBlocksResponse=read(base,"wallet-3.json",73);
    assert_eq!(wallet.blocks.len(),3);
    let mut parent=Block::genesis(network);
    assert_eq!(parent.hash(),Block::genesis_digest(network));
    let genesis=parent.hash();
    let now=Timestamp::now();
    for (i,w) in wallet.blocks.iter().enumerate(){
        let h=i as u64+1;
        let full:GetBlockResponse=read(base,&format!("full-{h}.json"),75);
        let original:RpcBlock=full.block.expect("full block");
        assert!(original.proof.is_some()); // RPC block has proof bytes, not only commitment
        let block:Block=original.clone().into();
        assert_eq!(block.hash(),w.hash());
        assert_eq!(format!("{:x}",block.hash()),anchors[i].to_ascii_lowercase());
        assert_eq!(block.header().height.value(),h);
        assert_eq!(block.header().prev_block_digest,parent.hash());
        block.validate(&parent,now,network).await.expect("pinned native block validation");
        assert!(block.has_proof_of_work(network,parent.header()));
        if h==3 {
            let mut wrong=original.clone();
            wrong.kernel.header.prev_block_digest=genesis;
            let wrong:Block=wrong.into();
            assert_ne!(wrong.hash(),w.hash());
            assert!(matches!(wrong.validate(&parent,now,network).await,Err(BlockValidationError::PrevBlockDigest)));
            let mut missing=original.clone();missing.proof=None;
            let missing:Block=missing.into();
            assert_ne!(missing.hash(),w.hash());
            assert!(matches!(missing.validate_block_proof(network).await,Err(BlockValidationError::ProofQuality)));
            println!("TRIDENT_NATIVE_FULL_BLOCK_WRONG_PARENT_AND_MISSING_PROOF_REJECTED");
        }
        println!("TRIDENT_NATIVE_FULL_BLOCK_REGTEST_VALIDATED_HEIGHT_{h}");
        parent=block;
    }
    assert_eq!(parent.header().height.value(),3);
    println!("TRIDENT_NATIVE_FULL_BLOCK_REGTEST_MOCK_CONSENSUS_OK");
}
fn main(){
    std::panic::set_hook(Box::new(|_|eprintln!("Native full-block gate failed")));
    let args:Vec<_>=std::env::args_os().collect();assert_eq!(args.len(),5);
    let base=std::path::PathBuf::from(&args[1]);
    let anchors=args[2..].iter().map(|x|x.to_str().expect("digest").to_owned()).collect();
    std::thread::Builder::new().stack_size(32*1024*1024).spawn(move||
        tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024)
            .build().expect("local runtime").block_on(gate(&base,anchors))
    ).expect("verification thread").join().expect("completed gate");
}
