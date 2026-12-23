// Shell-only verifier: consumes only a protocol-approved public RPC transaction.
// This binary has no Android Keystore integration, receipt files, seed inputs,
// network or RPC client. Never prints serialized data.
use std::io::Read;
use neptune_consensus::consensus_rule_set::ConsensusRuleSet;
use neptune_consensus::transaction::{Transaction,transaction_proof::TransactionProof,validity::proof_collection::ProofCollection};
use neptune_consensus::transaction::validity::single_proof::SingleProofWitness;
use neptune_consensus::type_scripts::native_currency_amount::NativeCurrencyAmount;
use neptune_primitives::{network::Network,block_height::BlockHeight};
use neptune_rpc_api::model::wallet::transaction::RpcTransaction;
use tasm_lib::triton_vm::{prelude::BFieldElement,vm::VMState};
const MAX:u64=16*1024*1024;
const CYCLE_CAP:u32=4_000_000;
fn recursive(pc:ProofCollection,consensus:ConsensusRuleSet){
    let witness=SingleProofWitness::from_collection(pc);
    let claim=witness.claim(consensus);
    let program=witness.program(consensus);
    assert_eq!(claim.program_digest,program.hash());
    let available=std::fs::read_to_string("/proc/meminfo").ok()
        .and_then(|s|s.lines().find_map(|l|l.strip_prefix("MemAvailable:").and_then(|v|v.split_whitespace().next()).and_then(|v|v.parse::<u64>().ok())))
        .unwrap_or(0);
    assert!(available>=1_500_000);
    let mut state=VMState::new(program.clone(),witness.standard_input(),witness.nondeterminism(consensus));
    while !state.halting && state.cycle_count<CYCLE_CAP{state.step().expect("public recursive VM");}
    assert!(state.halting&&state.public_output==claim.output&&state.public_input.is_empty());
    println!("TRIDENT_PUBLIC_RECURSIVE_VM_CYCLES={}",state.cycle_count);
    drop(state);
    let mut altered=claim.input.clone();altered[0]+=BFieldElement::new(1);
    let mut negative=VMState::new(program,altered.into(),witness.nondeterminism(consensus));
    let mut rejected=false;
    while !negative.halting&&negative.cycle_count<CYCLE_CAP{
        if negative.step().is_err(){rejected=true;break}
    }
    assert!(rejected);
    println!("TRIDENT_PUBLIC_RECURSIVE_VM_HALTED_AND_WRONG_KERNEL_REJECTED");
}
async fn verify(raw:Vec<u8>){
    let rpc:RpcTransaction=serde_json::from_slice(&raw).expect("canonical public transaction");
    assert!(serde_json::to_vec(&rpc).expect("canonical typed serialization")==raw);
    let tx:Transaction=rpc.into();
    let strict=Network::Testnet(0);
    assert!(!strict.use_mock_proof());
    let consensus=ConsensusRuleSet::infer_from(Network::RegTest,BlockHeight::new(BFieldElement::new(2)));
    assert!(tx.kernel.inputs.len()==1&&tx.kernel.outputs.len()==1&&tx.kernel.coinbase.is_none());
    assert_eq!(tx.kernel.fee,NativeCurrencyAmount::coins_from_str("0.01000000").expect("fixed fee"));
    let TransactionProof::ProofCollection(pc)=&tx.proof else {panic!("collection only")};
    assert!(pc.num_proofs()==6);
    assert!([&pc.removal_records_integrity,&pc.collect_lock_scripts,&pc.kernel_to_outputs,&pc.collect_type_scripts]
        .into_iter().chain(pc.lock_scripts_halt.iter()).chain(pc.type_scripts_halt.iter()).all(|p|p.is_standard()&&!p.is_mock()));
    assert!(tx.is_valid(strict,consensus).await);
    let wrong_kernel=neptune_consensus::transaction::transaction_kernel::TransactionKernelModifier::default()
        .fee(NativeCurrencyAmount::coins_from_str("0.02000000").expect("altered fee"))
        .clone_modify(&tx.kernel);
    assert_ne!(wrong_kernel.fee,tx.kernel.fee);
    let wrong=Transaction{kernel:wrong_kernel,proof:tx.proof.clone()};
    assert!(!wrong.is_valid(strict,consensus).await);
    let mut wrong_proof=pc.clone();
    // Swap distinct real proofs, not a shortcut rejecting mock encoding.
    assert!(wrong_proof.collect_lock_scripts!=wrong_proof.removal_records_integrity);
    wrong_proof.collect_lock_scripts=wrong_proof.removal_records_integrity.clone();
    let wrong=Transaction{kernel:tx.kernel.clone(),proof:TransactionProof::ProofCollection(wrong_proof)};
    assert!(!wrong.is_valid(strict,consensus).await);
    let mut omitted=pc.clone();omitted.lock_scripts_halt.clear();
    let wrong=Transaction{kernel:tx.kernel.clone(),proof:TransactionProof::ProofCollection(omitted)};
    assert!(!wrong.is_valid(strict,consensus).await);
    println!("TRIDENT_PUBLIC_ONLY_ROUNDTRIP_AND_NEGATIVES_OK");
    recursive(pc.clone(),consensus);
}
fn main(){
    std::panic::set_hook(Box::new(|_|eprintln!("Public proof verification failed")));
    assert!(cfg!(target_os="android"));
    let args:Vec<_>=std::env::args_os().collect();assert_eq!(args.len(),2);
    let mut bytes=Vec::new();
    std::fs::File::open(&args[1]).expect("public file").take(MAX+1).read_to_end(&mut bytes).expect("read bounded envelope");
    assert!(!bytes.is_empty()&&bytes.len() as u64<=MAX);
    std::thread::Builder::new().stack_size(32*1024*1024).spawn(move||{
        tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024)
            .build().expect("runtime").block_on(verify(bytes))
    }).expect("verification thread").join().expect("completed verification");
}
