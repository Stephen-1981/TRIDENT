//! Canonical owner-session disposable host full-block gate. Explicit mock regtest only.
use std::path::Path;
use neptune_consensus::block::{Block,block_validation_error::BlockValidationError};
use neptune_primitives::{network::Network,timestamp::Timestamp};
use neptune_rpc_api::model::{block::RpcBlock,message::{GetBlockResponse,GetBlocksResponse},wallet::block::RpcWalletBlock};
use serde::Deserialize;
#[derive(Deserialize)]
struct Envelope<T>{jsonrpc:String,id:u64,result:T}
fn read<T:serde::de::DeserializeOwned>(base:&Path,name:&str,id:u64)->T{
    let p=base.join(name);
    assert!(std::fs::metadata(&p).is_ok_and(|m|m.is_file()&&m.len()>0&&m.len()<=16*1024*1024));
    let bytes=std::fs::read(p).expect("bounded public fixture");
    assert!(bytes.len()>0&&bytes.len()<=16*1024*1024);
    let e:Envelope<T>=serde_json::from_slice(&bytes).expect("typed RPC");
    assert!(e.jsonrpc=="2.0"&&e.id==id);e.result
}
fn binds(block:&Block,wallet:&RpcWalletBlock)->bool{
    let projection=RpcWalletBlock::from(block);
    // Both parsed typed values serialize canonically in the same model; do
    // not reserialize original raw wallet bytes in the JS transport.
    block.hash()==wallet.hash()&&serde_json::to_vec(&projection).ok().is_some_and(|p|serde_json::to_vec(wallet).ok()==Some(p))
}
async fn gate(base:&Path,height:usize,anchors:Vec<String>){
    assert!((height==2||height==3)&&anchors.len()==height);
    assert!(anchors.iter().all(|x|x.len()==80&&x.bytes().all(|c|c.is_ascii_hexdigit())));
    let network=Network::RegTest;
    assert!(network.use_mock_proof()&&network.allows_mock_pow());
    let wallet:GetBlocksResponse=read(base,&format!("blocks-{height}.json"),73);
    assert_eq!(wallet.blocks.len(),height);
    let mut parent=Block::genesis(network);
    assert_eq!(parent.hash(),Block::genesis_digest(network));
    let genesis=parent.hash();
    let now=Timestamp::now();
    for (i,w) in wallet.blocks.iter().enumerate(){
        let h=i as u64+1;
        let full:GetBlockResponse=read(base,&format!("host-full-{height}-{h}.json"),75);
        let original:RpcBlock=full.block.expect("full block");
        assert!(original.proof.is_some());
        let block:Block=original.clone().into();
        assert!(binds(&block,w));
        assert_eq!(format!("{:x}",block.hash()),anchors[i].to_ascii_lowercase());
        assert_eq!(block.header().height.value(),h);
        assert_eq!(block.header().prev_block_digest,parent.hash());
        block.validate(&parent,now,network).await.expect("pinned native block validation");
        assert!(block.has_proof_of_work(network,parent.header()));
        if h==height as u64 {
            let mut wrong=original.clone();
            wrong.kernel.header.prev_block_digest=genesis;
            let wrong:Block=wrong.into();
            assert!(!binds(&wrong,w));
            assert!(matches!(wrong.validate(&parent,now,network).await,Err(BlockValidationError::PrevBlockDigest)));
            let mut missing=original.clone();missing.proof=None;
            let missing:Block=missing.into();
            assert!(!binds(&missing,w));
            assert!(matches!(missing.validate_block_proof(network).await,Err(BlockValidationError::ProofQuality)));
            let mut bad_wallet=w.clone();bad_wallet.proof_leaf=genesis;
            assert!(!binds(&block,&bad_wallet));
            println!("TRIDENT_OWNER_NATIVE_FULL_NEGATIVES_REJECTED_HEIGHT_{height}");
        }
        println!("TRIDENT_OWNER_NATIVE_FULL_BLOCK_{height}_HEIGHT_{h}");
        parent=block;
    }
    assert_eq!(parent.header().height.value(),height as u64);
    println!("TRIDENT_OWNER_NATIVE_FULL_REGTEST_MOCK_OK_HEIGHT_{height}");
}
fn main(){
    std::panic::set_hook(Box::new(|_|eprintln!("Owner host native full-block gate failed")));
    let args:Vec<_>=std::env::args_os().collect();assert!(args.len()==5||args.len()==6);
    let base=std::path::PathBuf::from(&args[1]);
    let height=args[2].to_str().expect("height").parse::<usize>().expect("height");
    let anchors=args[3..].iter().map(|x|x.to_str().expect("digest").to_owned()).collect();
    std::thread::Builder::new().stack_size(32*1024*1024).spawn(move||
        tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024)
            .build().expect("local runtime").block_on(gate(&base,height,anchors))
    ).expect("verification thread").join().expect("completed gate");
}
