//! Disposable offline Android scanner. No private/user wallet material, network,
//! live activity or fixture contents in logs; no production balance claim.
use std::collections::HashMap;
use std::path::Path;
use neptune_consensus::transaction::transaction_kernel::TransactionKernel;
use neptune_consensus::type_scripts::native_currency_amount::NativeCurrencyAmount;
use neptune_mutator_set::addition_record::AdditionRecord;
use neptune_primitives::network::Network;
use neptune_rpc_api::model::message::GetBlocksResponse;
use neptune_wallet::address::{KeyType, ReceivingAddress, SpendingKey};
use neptune_wallet::wallet_entropy::WalletEntropy;
use serde::Deserialize;

#[derive(Deserialize)]
struct Recipient {
    network: String,
    words: Vec<String>,
    index: u64,
    address: String,
    first: String,
    tip: String,
    amount: String,
}
#[derive(Deserialize)]
struct Envelope {
    jsonrpc: String,
    id: u64,
    result: GetBlocksResponse,
}
fn read(path: &Path, limit: u64) -> Vec<u8> {
    assert!(std::fs::metadata(path).is_ok_and(|m| m.is_file() && m.len()<=limit));
    std::fs::read(path).expect("fixture read")
}
fn owned(kernel: &TransactionKernel, key: &SpendingKey) -> HashMap<AdditionRecord, NativeCurrencyAmount> {
    let mut result = HashMap::new();
    for incoming in SpendingKey::scan_announcements_for_keys(&kernel.announcements,[key.clone()]) {
        let record=incoming.addition_record();
        if !kernel.outputs.contains(&record) {continue}
        assert!(incoming.utxo.all_type_script_states_are_valid());
        let amount=incoming.utxo.get_native_currency_amount();
        if let Some(previous)=result.insert(record,amount) {assert!(previous==amount)}
    }
    result
}
fn scan() {
    assert!(cfg!(target_os="android"));
    let root=std::env::args().nth(1).expect("fixture directory");
    let base=Path::new(&root);
    let fixture: Recipient=serde_json::from_slice(&read(&base.join("recipient.json"),64*1024)).expect("recipient fixture");
    let response: Envelope=serde_json::from_slice(&read(&base.join("blocks.json"),16*1024*1024)).expect("block fixture");
    assert!(fixture.network=="regtest"&&fixture.words.len()==18&&fixture.index<=16&&fixture.amount=="0.10000000");
    assert!(response.jsonrpc=="2.0"&&response.id==73&&response.result.blocks.len()==2);
    let [one,two]=response.result.blocks.as_slice() else {panic!("wallet block count")};
    assert!(one.kernel.header.height.value()==1&&two.kernel.header.height.value()==2);
    assert!(format!("{:x}",one.hash())==fixture.first&&format!("{:x}",two.hash())==fixture.tip);
    assert!(two.kernel.header.prev_block_digest==one.hash());
    let entropy=WalletEntropy::from_phrase(&fixture.words).expect("disposable seed import");
    let key=entropy.nth_spending_key(KeyType::Generation,fixture.index);
    let address=key.to_address();
    assert!(address.to_display_bech32m(Network::RegTest).is_ok_and(|a|a==fixture.address));
    assert!(ReceivingAddress::from_bech32m(&fixture.address,Network::RegTest).is_ok_and(|a|a==address));
    assert!(ReceivingAddress::from_bech32m(&fixture.address,Network::Main).is_err());
    let first: TransactionKernel=one.kernel.body.transaction_kernel.clone().into();
    let confirmed: TransactionKernel=two.kernel.body.transaction_kernel.clone().into();
    assert!(owned(&first,&key).is_empty());
    let received=owned(&confirmed,&key);
    let expected: NativeCurrencyAmount=NativeCurrencyAmount::coins_from_str(&fixture.amount).expect("expected amount");
    assert!(received.len()==1&&received.values().next().is_some_and(|a|*a==expected));
    println!("TRIDENT_ANDROID_REGTEST_OUTPUT_EXACT_0_10000000_NPT");
    // Negative: wrong wallet, removed commitment, replayed announcement, and
    // altered block must not credit a recipient or establish canonical identity.
    let other=WalletEntropy::devnet_wallet().nth_spending_key(KeyType::Generation,fixture.index);
    assert!(other.to_address()!=address&&owned(&confirmed,&other).is_empty());
    let mut missing=two.kernel.body.transaction_kernel.clone();
    missing.outputs.clear();
    let missing: TransactionKernel=missing.into();
    assert!(owned(&missing,&key).is_empty());
    let mut duplicated=two.kernel.body.transaction_kernel.clone();
    duplicated.announcements.extend(duplicated.announcements.clone());
    let duplicated: TransactionKernel=duplicated.into();
    assert!(owned(&duplicated,&key)==received);
    let mut tampered=two.clone();
    tampered.kernel.body.transaction_kernel.outputs.clear();
    assert!(format!("{:x}",tampered.hash())!=fixture.tip);
    println!("TRIDENT_ANDROID_REGTEST_SCAN_NEGATIVES_OK");
}
fn main(){
    // All failures use generic output; serde errors or wallet data never logged.
    std::panic::set_hook(Box::new(|_|eprintln!("Native mobile scan gate failed")));
    let result=std::thread::Builder::new().stack_size(32*1024*1024).spawn(scan);
    match result {Ok(handle) => {if handle.join().is_err(){std::process::exit(1)}}, Err(_) => std::process::exit(1)}
}
