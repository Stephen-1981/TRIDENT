//! Local proof reconstruction across genuine disposable regtest receive/spend blocks.
//! Known CI checkpoint only, never live or user balances; no fixture data logged.
use std::path::Path;
use neptune_consensus::block::block_kernel::BlockKernel;
use neptune_consensus::transaction::transaction_kernel::TransactionKernel;
use neptune_consensus::type_scripts::native_currency_amount::NativeCurrencyAmount;
use neptune_mutator_set::authenticated_item::AuthenticatedItem;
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
use tasm_lib::prelude::{Digest,Tip5};
use tasm_lib::twenty_first::prelude::Mmr;

#[derive(Deserialize)]
#[serde(rename_all="camelCase")]
struct Recipient {network:String,words:Vec<String>,index:u64,address:String,first:String,tip:String,spent_tip:String,amount:String}
#[derive(Deserialize)]
struct Envelope {jsonrpc:String,id:u64,result:GetBlocksResponse}
fn read(path:&Path,limit:u64)->Vec<u8>{
    assert!(std::fs::metadata(path).is_ok_and(|m|m.is_file()&&m.len()<=limit));
    std::fs::read(path).expect("private fixture")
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
fn check(){
    assert!(cfg!(target_os="android"));
    let path=std::env::args().nth(1).expect("fixture directory");let base=Path::new(&path);
    let f:Recipient=serde_json::from_slice(&read(&base.join("recipient.json"),64*1024)).expect("recipient");
    let e:Envelope=serde_json::from_slice(&read(&base.join("blocks.json"),16*1024*1024)).expect("blocks");
    assert!(f.network=="regtest"&&f.words.len()==18&&f.index<=16&&f.amount=="0.10000000");
    assert!(e.jsonrpc=="2.0"&&e.id==73&&e.result.blocks.len()==3);
    let [one,two,three]=e.result.blocks.as_slice() else {panic!("wrong range")};
    assert!(one.kernel.header.height.value()==1&&two.kernel.header.height.value()==2&&three.kernel.header.height.value()==3);
    assert!(format!("{:x}",one.hash())==f.first&&format!("{:x}",two.hash())==f.tip&&format!("{:x}",three.hash())==f.spent_tip);
    assert!(two.kernel.header.prev_block_digest==one.hash()&&three.kernel.header.prev_block_digest==two.hash());
    let entropy=WalletEntropy::from_phrase(&f.words).expect("disposable test seed");
    let key=entropy.nth_spending_key(KeyType::Generation,f.index);
    let address=key.to_address();
    assert!(address.to_display_bech32m(Network::RegTest).is_ok_and(|a|a==f.address));
    assert!(ReceivingAddress::from_bech32m(&f.address,Network::Main).is_err());
    let tx:TransactionKernel=two.kernel.body.transaction_kernel.clone().into();
    let own:Vec<_>=SpendingKey::scan_announcements_for_keys(&tx.announcements,[key])
        .into_iter().filter(|u|tx.outputs.contains(&u.addition_record())).collect();
    assert!(own.len()==1);
    let incoming=&own[0];
    let expected=NativeCurrencyAmount::coins_from_str("0.10000000").expect("test amount");
    assert!(incoming.utxo.all_type_script_states_are_valid()&&incoming.utxo.get_native_currency_amount()==expected);
    assert!(incoming.utxo.release_date().is_none_or(|date|date<=two.kernel.header.timestamp));
    let item=Tip5::hash(&incoming.utxo);
    let before=post(one);let after=post(two);
    let proof=reconstruct(&before,two,incoming);
    assert!(after.verify(item,&proof));
    // A wrong leaf/index/secret cannot establish the same membership.
    let mut invalid=proof.clone();invalid.aocl_leaf_index=u64::MAX;
    assert!(!after.verify(item,&invalid));
    let mut invalid=proof.clone();invalid.receiver_preimage=Digest::default();
    assert!(proof.receiver_preimage!=invalid.receiver_preimage&&!after.verify(item,&invalid));
    println!("TRIDENT_ANDROID_LOCAL_UNSPENT_PROOF_0_10000000");
    let spending_indices=proof.compute_indices(item);
    let k:BlockKernel=three.kernel.clone().into();
    let update=k.mutator_set_update(three.hash(),Network::RegTest).expect("spend update");
    assert!(update.removals.iter().filter(|r|r.absolute_indices==spending_indices).count()==1);
    let mut tracked=AuthenticatedItem{item,ms_membership_proof:proof};
    let mut accumulator=after.clone();
    update.apply_to_accumulator_and_records(&mut accumulator,&mut [],&mut [&mut tracked]).expect("valid spend transition");
    let spent=post(three);
    assert!(accumulator.hash()==spent.hash());
    let mp=&tracked.ms_membership_proof;
    // Check its updated AOCL authentication still proves the original output
    // exists; the spent predicate fails because the removal is now committed.
    assert!(mp.auth_path_aocl.verify(mp.aocl_leaf_index,mp.addition_record(item).canonical_commitment,&spent.aocl.peaks(),spent.aocl.num_leafs()));
    assert!(!spent.verify(item,mp));
    println!("TRIDENT_ANDROID_SPENT_OUTPUT_NO_LONGER_VERIFIES");
    let mut forged=three.clone();forged.kernel.body.transaction_kernel.inputs.clear();
    assert!(format!("{:x}",forged.hash())!=f.spent_tip);
    println!("TRIDENT_ANDROID_PROOF_NEGATIVES_OK");
}
fn main(){
    std::panic::set_hook(Box::new(|_|eprintln!("Native unspent proof gate failed")));
    match std::thread::Builder::new().stack_size(32*1024*1024).spawn(check){
        Ok(handle)=>if handle.join().is_err(){std::process::exit(1)},
        Err(_)=>std::process::exit(1)
    }
}
