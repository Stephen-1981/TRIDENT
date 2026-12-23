//! Offline host admission of genuine public proof collection against validated disposable regtest state.
use std::{io::Read,path::Path};
use neptune_consensus::{block::Block,consensus_rule_set::ConsensusRuleSet,transaction::{Transaction,transaction_proof::TransactionProof,validity::neptune_proof::Proof},type_scripts::native_currency_amount::NativeCurrencyAmount};
use neptune_mempool::{recent_mutator_sets::RecentMutatorSets,tx_admission::{admissible,TxAdmissionError}};
use neptune_primitives::{network::Network,timestamp::Timestamp};
use neptune_rpc_api::model::{message::{GetBlockResponse,GetBlocksResponse},wallet::{block::RpcWalletBlock,transaction::RpcTransaction}};
use serde::Deserialize;
const MAX:u64=16*1024*1024;
#[derive(Deserialize)] struct Envelope<T>{jsonrpc:String,id:u64,result:T}
#[derive(Deserialize)] struct Checkpoint{network:String,first:String,tip:String,height:u64}
fn bytes(path:&Path)->Vec<u8>{
 assert!(std::fs::metadata(path).is_ok_and(|m|m.is_file()&&m.len()>0&&m.len()<=MAX));
 let mut out=Vec::new();
 std::fs::File::open(path).expect("public file").take(MAX+1).read_to_end(&mut out).expect("bounded read");
 assert!(!out.is_empty()&&out.len() as u64<=MAX);out
}
fn read<T:serde::de::DeserializeOwned>(base:&Path,name:&str,id:u64)->T{
 let e:Envelope<T>=serde_json::from_slice(&bytes(&base.join(name))).expect("typed envelope");
 assert!(e.jsonrpc=="2.0"&&e.id==id);e.result
}
fn binds(block:&Block,wallet:&RpcWalletBlock)->bool{
    let projection=RpcWalletBlock::from(block);
    // Both parsed typed values serialize canonically in the same model; do
    // not reserialize original raw wallet bytes in the JS transport.
    block.hash()==wallet.hash()&&serde_json::to_vec(&projection).ok().is_some_and(|p|serde_json::to_vec(wallet).ok()==Some(p))
}
async fn gate(public:&Path,base:&Path){
 eprintln!("TRIDENT_ADMISSION_STAGE_PUBLIC_WIRE");
 let raw=bytes(public);
 let rpc:RpcTransaction=serde_json::from_slice(&raw).expect("typed public transaction");
 assert_eq!(serde_json::to_vec(&rpc).expect("canonical public wire"),raw);
 let tx:Transaction=rpc.into();
 let reg=Network::RegTest;
 let strict=Network::Testnet(1);
 assert!(reg.use_mock_proof()&&!strict.use_mock_proof()&&!strict.allows_mock_pow());
 eprintln!("TRIDENT_ADMISSION_STAGE_CHECKPOINT");
 let cp:Checkpoint=serde_json::from_slice(&bytes(&base.join("checkpoint-2.json"))).expect("public checkpoint");
 assert!(cp.network=="regtest"&&cp.height==2);
 let wallet:GetBlocksResponse=read(base,"blocks-2.json",73);
 assert_eq!(wallet.blocks.len(),2);
 let genesis=Block::genesis(reg);
 let mut parent=genesis.clone();
 let now=Timestamp::now();
 for(i,w) in wallet.blocks.iter().enumerate(){
   let h=i as u64+1;
   let envelope:GetBlockResponse=read(base,&format!("full-{h}.json"),75);
   let block:Block=envelope.block.expect("full block").into();
   assert!(binds(&block,w));
   let mut altered=w.clone();
   altered.proof_leaf=genesis.hash();
   assert_ne!(altered.proof_leaf,w.proof_leaf);
   assert!(!binds(&block,&altered));
   assert_eq!(format!("{:x}",block.hash()),if h==1{cp.first.clone()}else{cp.tip.clone()});
   assert_eq!(block.header().height.value(),h);
   assert_eq!(block.header().prev_block_digest,parent.hash());
   block.validate(&parent,now,reg).await.expect("pinned mock-policy block");
   assert!(block.has_proof_of_work(reg,parent.header()));
   parent=block;
 }
 println!("TRIDENT_FULL_WALLET_PROJECTION_BOUND_AND_TAMPER_REJECTED");
 eprintln!("TRIDENT_ADMISSION_STAGE_CONSENSUS");
 let consensus=ConsensusRuleSet::infer_from(reg,parent.header().height);
 assert_eq!(consensus,ConsensusRuleSet::infer_from(strict,parent.header().height));
 assert_eq!(consensus,ConsensusRuleSet::infer_from(strict,parent.header().height.next()));
 eprintln!("TRIDENT_ADMISSION_STAGE_ACCUMULATOR");
 let recent=RecentMutatorSets::new(&parent);
 assert_eq!(recent.tip_mutator_set_hash(),tx.kernel.mutator_set_hash);
 let status=Some(parent.header().pow.lustration_status().expect("canonical fixture lustration status"));
 assert!(tx.kernel.inputs.len()==1&&tx.kernel.outputs.len()==1&&tx.kernel.coinbase.is_none());
 assert_eq!(tx.kernel.fee,NativeCurrencyAmount::coins_from_str("0.01").expect("disposable fee"));
 let TransactionProof::ProofCollection(pc)=&tx.proof else {panic!("collection only")};
 assert_eq!(pc.num_proofs(),6);
 assert!([&pc.removal_records_integrity,&pc.collect_lock_scripts,&pc.kernel_to_outputs,&pc.collect_type_scripts]
    .into_iter().chain(pc.lock_scripts_halt.iter()).chain(pc.type_scripts_halt.iter()).all(|p|p.is_standard()&&!p.is_mock()));
 eprintln!("TRIDENT_ADMISSION_STAGE_STRICT_POLICY");
 let now=Timestamp::now();
 // No claims preloaded, no test helper or user key. Production admission routine,
 // strict proof network policy, synthetic/regtest state, no actual testnet chain.
 admissible((&tx).into(),&recent,status,false,now,strict,consensus).await.expect("strict public admission");
 println!("TRIDENT_GENUINE_PUBLIC_COLLECTION_STRICT_ADMISSION_OK");
 eprintln!("TRIDENT_ADMISSION_STAGE_NEGATIVE_POLICIES");
 let mut mixed=pc.clone();mixed.collect_lock_scripts=Proof::valid_mock();
 let mock=Transaction{kernel:tx.kernel.clone(),proof:TransactionProof::ProofCollection(mixed)};
 assert_eq!(admissible((&mock).into(),&recent,status,false,now,strict,consensus).await,Err(TxAdmissionError::Invalid));
 assert_eq!(admissible((&tx).into(),&recent,status,false,now,reg,consensus).await,Err(TxAdmissionError::Invalid));
 let stale=RecentMutatorSets::new(&genesis);
 assert_ne!(stale.tip_mutator_set_hash(),tx.kernel.mutator_set_hash);
 assert_eq!(admissible((&tx).into(),&stale,status,false,now,strict,consensus).await,Err(TxAdmissionError::NotSynced));
 assert_eq!(admissible((&tx).into(),&recent,status,true,now,strict,consensus).await,Err(TxAdmissionError::AlreadyKnown));
 println!("TRIDENT_STRICT_ADMISSION_REJECTED_MOCK_WRONG_STATE_DUPLICATE_AND_REGTEST_POLICY");
 println!("TRIDENT_OFFLINE_GENUINE_ADMISSION_DISPOSABLE_STATE_OK");
}
fn main(){
 std::panic::set_hook(Box::new(|_|eprintln!("Offline admission failed")));
 let args:Vec<_>=std::env::args_os().collect();assert_eq!(args.len(),3);
 let public=std::path::PathBuf::from(&args[1]);let base=std::path::PathBuf::from(&args[2]);
 std::thread::Builder::new().stack_size(32*1024*1024).spawn(move||
  tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024)
   .build().expect("runtime").block_on(gate(&public,&base))
 ).expect("thread").join().expect("completed");
}
