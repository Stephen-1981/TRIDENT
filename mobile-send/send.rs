//! Isolated Android-generated regtest transaction. Actual VM witness validation;
//! upstream regtest mock proof only. Never export a witness, seed, or unlock data.
use std::path::Path;
use neptune_consensus::block::block_kernel::BlockKernel;
use neptune_consensus::transaction::transaction_kernel::TransactionKernel;
use neptune_consensus::type_scripts::native_currency_amount::NativeCurrencyAmount;
use neptune_mutator_set::mutator_set_accumulator::MutatorSetAccumulator;
use neptune_mutator_set::ms_membership_proof::MsMembershipProof;
use neptune_mutator_set::removal_record::RemovalRecord;
use neptune_primitives::network::Network;
use neptune_rpc_api::model::message::GetBlocksResponse;
use neptune_rpc_api::model::wallet::block::RpcWalletBlock;
use neptune_wallet::address::{KeyType,ReceivingAddress,SpendingKey};
use neptune_wallet::incoming_utxo::IncomingUtxo;
use neptune_wallet::wallet_entropy::WalletEntropy;
use serde::Deserialize;
use tasm_lib::prelude::Tip5;

use neptune_wallet::secret_key_material::SecretKeyMaterial;
use neptune_wallet::transaction_details::TransactionDetails;
use neptune_wallet::transaction_output::TxOutput;
use neptune_wallet::unlocked_utxo::UnlockedUtxo;
use neptune_consensus::transaction::Transaction;
use neptune_consensus::transaction::announcement::Announcement;
use neptune_consensus::transaction::transparent_input::TransparentInput;
use neptune_consensus::transaction::validity::proof_collection::ProofCollection;
use neptune_consensus::transaction::validity::neptune_proof::Proof;
use neptune_consensus::transaction::transaction_proof::TransactionProof;
use neptune_consensus::consensus_rule_set::ConsensusRuleSet;
use neptune_primitives::timestamp::Timestamp;
use neptune_rpc_api::model::wallet::transaction::RpcTransaction;
use rand::RngExt;
use zeroize::Zeroize;
use std::io::Write;
use std::os::unix::fs::OpenOptionsExt;
#[derive(Deserialize)]
struct Checkpoint{network:String,address:String,recipient:String,first:String,tip:String,height:u64}
#[derive(Deserialize)]
struct Envelope{jsonrpc:String,id:u64,result:GetBlocksResponse}
fn read(path:&Path,limit:u64)->Vec<u8>{
    assert!(std::fs::metadata(path).is_ok_and(|m|m.is_file()&&m.len()<=limit));
    std::fs::read(path).expect("private fixture")
}
fn write_new(path:&Path,bytes:&[u8]){
    let mut out=std::fs::OpenOptions::new().write(true).create_new(true).mode(0o600).open(path).expect("private file");
    out.write_all(bytes).expect("write private file");
    out.sync_all().expect("sync private file");
}
fn create(base:&Path){
    let mut material=SecretKeyMaterial(rand::rng().random());
    let entropy=WalletEntropy::new(material);
    let mut words=material.to_phrase();material.zeroize();
    assert!(words.len()==18);
    let mut encoded=serde_json::to_vec(&words).expect("serialize disposable seed");
    words.zeroize();
    write_new(&base.join("device-seed.json"),&encoded);encoded.zeroize();
    let address=entropy.nth_receiving_address(0,KeyType::Generation).to_display_bech32m(Network::RegTest).expect("native regtest address");
    assert!(address.starts_with("nolgar1")&&ReceivingAddress::from_bech32m(&address,Network::Main).is_err());
    write_new(&base.join("public-address.txt"),address.as_bytes());
    println!("TRIDENT_ANDROID_DISPOSABLE_SEND_IDENTITY_CREATED");
}
fn post(block:&RpcWalletBlock)->MutatorSetAccumulator{
    let kernel:BlockKernel=block.kernel.clone().into();
    kernel.body.mutator_set_accumulator_after(kernel.guesser_fee_addition_records(block.hash()).expect("guesser records"))
}
fn reconstruct(before:&MutatorSetAccumulator,block:&RpcWalletBlock,incoming:&IncomingUtxo)->MsMembershipProof{
    let k:BlockKernel=block.kernel.clone().into();
    let update=k.mutator_set_update(block.hash(),Network::RegTest).expect("canonical update");
    let expected=post(block);
    // Independently check the full transition with the upstream safe API.
    let mut verified=before.clone();
    update.apply_to_accumulator(&mut verified).expect("valid transition");
    assert!(verified.hash()==expected.hash());
    // Follow the upstream wallet-state order: maintain proofs and removals
    // while appending, then apply the authenticated removals.
    let item=Tip5::hash(&incoming.utxo);
    let target=incoming.addition_record();
    let mut msa=before.clone();
    let mut tracked:Option<MsMembershipProof>=None;
    let mut removals=update.removals.clone();
    for addition in &update.additions{
        if let Some(mp)=tracked.as_mut(){
            MsMembershipProof::batch_update_from_addition(&mut [mp],&[item],&msa,addition).expect("update local proof");
        }
        RemovalRecord::batch_update_from_addition(&mut removals.iter_mut().collect::<Vec<_>>(),&msa);
        if *addition==target{
            assert!(tracked.is_none());
            tracked=Some(msa.prove(item,incoming.sender_randomness,incoming.receiver_preimage));
        }
        msa.add(addition);
    }
    let mut proof=tracked.expect("found paid output");
    removals.reverse();
    while let Some(removal)=removals.pop(){
        assert!(msa.can_remove(&removal));
        MsMembershipProof::batch_update_from_remove(&mut [&mut proof],&removal).expect("update local proof through removal");
        RemovalRecord::batch_update_from_remove(&mut removals.iter_mut().collect::<Vec<_>>(),&removal);
        msa.remove(&removal);
    }
    assert!(msa.hash()==expected.hash()&&expected.verify(item,&proof));
    proof
}
async fn prepare(base:&Path){
    assert!(Network::RegTest.use_mock_proof());
    let cp:Checkpoint=serde_json::from_slice(&read(&base.join("checkpoint.json"),64*1024)).expect("checkpoint");
    let e:Envelope=serde_json::from_slice(&read(&base.join("blocks.json"),16*1024*1024)).expect("blocks");
    assert!(cp.network=="regtest"&&cp.height==2&&e.jsonrpc=="2.0"&&e.id==73);
    let [one,two]=e.result.blocks.as_slice() else{panic!("wrong block range")};
    assert!(one.kernel.header.height.value()==1&&two.kernel.header.height.value()==2&&
        format!("{:x}",one.hash())==cp.first&&format!("{:x}",two.hash())==cp.tip&&two.kernel.header.prev_block_digest==one.hash());
    let mut seed=read(&base.join("device-seed.json"),64*1024);
    let mut words:Vec<String>=serde_json::from_slice(&seed).expect("local seed");seed.zeroize();
    let entropy=WalletEntropy::from_phrase(words.iter()).expect("local disposable entropy");words.zeroize();
    let key=entropy.nth_spending_key(KeyType::Generation,0);
    let addr=key.to_address();
    assert!(addr.to_display_bech32m(Network::RegTest).is_ok_and(|a|a==cp.address));
    let recipient=ReceivingAddress::from_bech32m(&cp.recipient,Network::RegTest).expect("test recipient");
    assert!(recipient!=addr&&ReceivingAddress::from_bech32m(&cp.recipient,Network::Main).is_err());
    let tx:TransactionKernel=two.kernel.body.transaction_kernel.clone().into();
    let own:Vec<_>=SpendingKey::scan_announcements_for_keys(&tx.announcements,[key.clone()])
        .into_iter().filter(|u|tx.outputs.contains(&u.addition_record())).collect();
    assert!(own.len()==1);
    let incoming=&own[0];
    let input=NativeCurrencyAmount::coins_from_str("0.10000000").expect("input");
    let payment=NativeCurrencyAmount::coins_from_str("0.09000000").expect("payment");
    let fee=NativeCurrencyAmount::coins_from_str("0.01000000").expect("fee");
    assert!(incoming.utxo.all_type_script_states_are_valid()&&incoming.utxo.get_native_currency_amount()==input&&payment+fee==input);
    // Fresh confirmed regtest block time avoids emulator/runner clock skew.
    let timestamp=two.kernel.header.timestamp;
    assert!(timestamp<=Timestamp::now()+Timestamp::minutes(5));
    assert!(incoming.utxo.release_date().is_none_or(|date|date<=timestamp));
    let proof=reconstruct(&post(one),two,incoming);
    let msa=post(two);
    assert!(msa.verify(Tip5::hash(&incoming.utxo),&proof)&&incoming.utxo.lock_script_hash()==key.lock_script_hash());
    // All spending material and VM validation stay on this Android emulator.
    let unlocked=UnlockedUtxo::unlock(incoming.utxo.clone(),key.lock_script_and_witness(),proof.clone());
    let output=TxOutput::onchain_native_currency(payment,rand::rng().random(),recipient,false);
    // The chain can require a lustration announcement even when the actual
    // output is newer than the barrier: the consensus rule uses its plausible
    // absolute-index range. Obtain status from the trusted block's PoW field.
    // Disclosure is explicitly limited to this disposable regtest identity.
    // Never automatically lustrate a user/mainnet input.
    let kernel:BlockKernel=two.kernel.clone().into();
    let consensus=ConsensusRuleSet::infer_from(Network::RegTest,kernel.header.height);
    assert!(consensus.requires_lustration_status_in_block_header());
    let lustration_status=kernel.header.pow.lustration_status().expect("canonical lustration status");
    let lustrations=Announcement::lustration_announcements(lustration_status,&[TransparentInput::from(unlocked.clone())]);
    assert!(lustrations.len()<=1&&lustrations.iter().all(Announcement::looks_like_lustration));
    let details=TransactionDetails::new_without_coinbase(unlocked,vec![output],fee,timestamp,msa.clone(),Network::RegTest)
        .with_announcements(lustrations);
    let policy=details.transaction_kernel().verified_lustration_amount(lustration_status.max_lustrating_aocl_leaf_index,consensus.fix_lustration_double_counting()).expect("required test lustration valid");
    assert!(policy<=lustration_status.counter);
    println!("TRIDENT_ANDROID_REGTEST_LUSTRATION_POLICY_VALIDATED");
    assert!(details.tx_inputs.total_native_coins()==input&&details.tx_outputs.total_native_coins()==payment&&details.spend_amount()==payment&&details.fee==fee);
    let witness=details.primitive_witness();
    assert!(witness.kernel.inputs.len()==1&&witness.kernel.outputs.len()==1&&witness.kernel.coinbase.is_none()&&
        witness.kernel.fee==fee&&witness.kernel.mutator_set_hash==msa.hash()&&
        witness.kernel.inputs[0].absolute_indices==proof.compute_indices(Tip5::hash(&incoming.utxo)));
    witness.validate().await.expect("native witness validation");
    // Actual negative validation: membership proof with impossible index is invalid.
    let mut bad=witness.clone();
    bad.input_membership_proofs[0].aocl_leaf_index=u64::MAX;
    assert!(bad.validate().await.is_err());
    // Upstream RPC explicitly rejects transparent secret-bearing witnesses.
    assert!(RpcTransaction::try_from(Transaction{kernel:witness.kernel.clone(),proof:TransactionProof::Witness(witness.clone())}).is_err());
    println!("TRIDENT_ANDROID_NATIVE_TRANSACTION_VM_VALIDATED");
    // A genuine STARK for this transaction's generation-address lock claim.
    // Not a complete transaction proof. No private nondeterminism or proof
    // bytes leave the offline Android process.
    {
        use tasm_lib::triton_vm::{self, stark::Stark, vm::VM};
        assert!(witness.lock_scripts_and_witnesses.len()==1);
        let lock=&witness.lock_scripts_and_witnesses[0];
        // Public upstream claim constructor selects the exact pinned consensus proof version.
        let claims=ProofCollection::produce_mock(&witness,true).lock_script_claims(consensus);
        assert!(claims.len()==1);
        let claim=claims[0].clone();
        assert!(claim.program_digest==lock.program.hash());
        let (trace,_)=VM::trace_execution(lock.program.clone(),(&claim.input).into(),lock.nondeterminism())
            .expect("native lock trace");
        let height=trace.padded_height();
        // Bound the first experiment; no unbounded prover work.
        assert!(height<=4096);
        println!("TRIDENT_ANDROID_LOCK_PROOF_TRACE_HEIGHT={height}");
        let started=std::time::Instant::now();
        let genuine=Stark::default().prove(&claim,&trace).expect("native real lock proof");
        assert!(triton_vm::verify(Stark::default(),&claim,&genuine));
        let mut altered=claim.clone();
        altered.input[0]+=tasm_lib::triton_vm::prelude::BFieldElement::new(1);
        assert!(!triton_vm::verify(Stark::default(),&altered,&genuine));
        println!("TRIDENT_ANDROID_REAL_LOCK_PROOF_VERIFIED");
        println!("TRIDENT_ANDROID_LOCK_PROOF_ELAPSED_MS={}",started.elapsed().as_millis());
    }
    // Regtest consensus uses mock proofs. We do NOT claim a genuine STARK or
    // allow witness export, mainnet or a user-funded transaction.
    let proof=TransactionProof::ProofCollection(ProofCollection::produce_mock(&witness,true));
    let collection_tx=Transaction{kernel:witness.kernel.clone(),proof};
    assert!(collection_tx.is_valid(Network::RegTest,ConsensusRuleSet::infer_from(Network::RegTest,kernel.header.height)).await);
    // Upstream mock-block composition accepts only SingleProof transactions.
    // A proof collection can enter mempool but is not directly mineable.
    // Use upstream's regtest-only mock single proof for the already VM-validated
    // kernel, exactly as the pinned Core's mock transaction builder does.
    assert!(Network::RegTest.use_mock_proof()&&!Network::Main.use_mock_proof());
    let tx=Transaction{kernel:witness.kernel.clone(),proof:TransactionProof::SingleProof(Proof::valid_mock())};
    assert!(tx.is_valid(Network::RegTest,ConsensusRuleSet::infer_from(Network::RegTest,kernel.header.height)).await);
    let expected_kernel=tx.kernel.clone();
    let exported=RpcTransaction::try_from(tx).expect("public regtest transaction only");
    let bytes=serde_json::to_vec(&exported).expect("serialize public transaction");
    // Ensure exact RPC wire round trip, including single proof and large integers.
    let decoded:RpcTransaction=serde_json::from_slice(&bytes).expect("public transaction RPC decode");
    let decoded:Transaction=decoded.into();
    assert!(decoded.proof.is_single_proof()&&decoded.kernel==expected_kernel&&decoded.is_valid(Network::RegTest,ConsensusRuleSet::infer_from(Network::RegTest,kernel.header.height)).await);
    write_new(&base.join("transaction.json"),&bytes);
    println!("TRIDENT_ANDROID_PUBLIC_REGTEST_MOCK_PROOF_TX_EXPORTED");
}
fn main(){
    std::panic::set_hook(Box::new(|_|eprintln!("Native isolated transaction gate failed")));
    let result=std::thread::Builder::new().stack_size(32*1024*1024).spawn(||{
        assert!(cfg!(target_os="android"));
        let args:Vec<_>=std::env::args().collect();assert!(args.len()==3);
        let base=Path::new(&args[2]);assert!(base.is_dir());
        match args[1].as_str(){
            "create"=>create(base),
            "prepare"=>tokio::runtime::Builder::new_current_thread().enable_all().thread_stack_size(32*1024*1024).build().expect("local runtime").block_on(prepare(base)),
            _=>panic!("unknown mode")
        }
    });
    match result{Ok(h)=>if h.join().is_err(){std::process::exit(1)},Err(_)=>std::process::exit(1)}
}
