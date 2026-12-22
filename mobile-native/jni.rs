//! Test-only JNI interface. Returns status, never addresses or secret material.
use std::ffi::c_void;
use neptune_primitives::network::Network;
use neptune_wallet::address::{KeyType, ReceivingAddress};
use neptune_wallet::secret_key_material::SecretKeyMaterial;
use neptune_wallet::wallet_entropy::WalletEntropy;
use rand::RngExt;
use zeroize::Zeroize;

fn ephemeral_check() -> Option<ReceivingAddress> {
    // Disposable native entropy. Not registered on any chain, not persisted,
    // no user-provided phrase and no promise of production secret handling.
    let mut material = SecretKeyMaterial(rand::rng().random());
    let entropy = WalletEntropy::new(material);
    let mut words = material.to_phrase();
    material.zeroize();
    let correct_len = words.len() == 18;
    let recovered = WalletEntropy::from_phrase(words.iter()).ok();
    words.zeroize();
    if !correct_len { return None; }
    let restored = recovered?;
    let first = entropy.nth_receiving_address(0, KeyType::Generation);
    let later = entropy.nth_receiving_address(7, KeyType::Generation);
    let display = first.to_display_bech32m(Network::RegTest).ok()?;
    if first == later
        || restored.nth_receiving_address(0, KeyType::Generation) != first
        || restored.nth_receiving_address(7, KeyType::Generation) != later
        || ReceivingAddress::from_bech32m(&display, Network::RegTest).ok()? != first
        || ReceivingAddress::from_bech32m(&display, Network::Main).is_ok() {
        return None;
    }
    Some(first)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeSelfTest(
    _env: *mut c_void, _class: *mut c_void
) -> i32 {
    if !cfg!(target_os = "android") { return 0; }
    match (ephemeral_check(), ephemeral_check()) {
        (Some(a), Some(b)) if a != b => 1,
        _ => 0,
    }
}

// Lab-only: the caller supplies freshly generated disposable regtest entropy.
// No mainnet address, spending capability, or seed phrase is exposed. This
// primitive-only bridge is NOT the production secret-handling boundary.
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeFingerprint(
    _env: *mut c_void, _class: *mut c_void,
    a: i64, b: i64, c: i64, part: i32,
) -> i64 {
    use sha3::{Digest, Sha3_256};
    use tasm_lib::triton_vm::prelude::{BFieldElement, XFieldElement};
    if !cfg!(target_os = "android") || !(0..=1).contains(&part) { return 0; }
    let mut coefficients = [a as u64, b as u64, c as u64];
    const MODULUS: u64 = 0xffff_ffff_0000_0001;
    if coefficients.iter().any(|&x| x >= MODULUS) || coefficients == [0; 3] {
        coefficients.zeroize();
        return 0;
    }
    let mut material = SecretKeyMaterial(XFieldElement::new(coefficients.map(BFieldElement::new)));
    coefficients.zeroize();
    let entropy = WalletEntropy::new(material);
    material.zeroize();
    let first = entropy.nth_receiving_address(0, KeyType::Generation);
    let later = entropy.nth_receiving_address(7, KeyType::Generation);
    if first == later { return 0; }
    let Ok(first) = first.to_display_bech32m(Network::RegTest) else { return 0 };
    let Ok(later) = later.to_display_bech32m(Network::RegTest) else { return 0 };
    if ReceivingAddress::from_bech32m(&first, Network::RegTest).is_err()
        || ReceivingAddress::from_bech32m(&later, Network::RegTest).is_err()
        || ReceivingAddress::from_bech32m(&first, Network::Main).is_ok()
        || ReceivingAddress::from_bech32m(&later, Network::Main).is_ok() { return 0; }
    let mut hasher = Sha3_256::new();
    hasher.update(b"TRIDENT-LAB-REGTEST-IDENTITY-v1\0");
    hasher.update(first.as_bytes());
    hasher.update(b"\0");
    hasher.update(later.as_bytes());
    let digest = hasher.finalize();
    let offset = part as usize * 8;
    i64::from_le_bytes(digest[offset..offset+8].try_into().unwrap())
}

// Typed JNI byte-array boundary for a public regtest receiving address only.
// The Java caller wipes its disposable entropy copy after this returns.
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeReceiveAddress<'local>(
    mut unowned: jni::EnvUnowned<'local>,
    _class: jni::objects::JClass<'local>,
    input: jni::objects::JByteArray<'local>,
) -> jni::objects::JString<'local> {
    use jni::objects::JString;
    use tasm_lib::triton_vm::prelude::{BFieldElement, XFieldElement};
    use zeroize::Zeroizing;
    unowned.with_env(|env| -> jni::errors::Result<_> {
        if !cfg!(target_os = "android") || input.len(env)? != 24 {
            return JString::from_str(env, "");
        }
        let mut data = Zeroizing::new([0i8; 24]);
        input.get_region(env, 0, &mut data[..])?;
        let mut coefficients = Zeroizing::new([0u64; 3]);
        for (index, word) in coefficients.iter_mut().enumerate() {
            let mut bytes = Zeroizing::new([0u8; 8]);
            for (i, b) in bytes.iter_mut().enumerate() {
                *b = data[index * 8 + i] as u8;
            }
            *word = u64::from_le_bytes(*bytes);
        }
        const MODULUS: u64 = 0xffff_ffff_0000_0001;
        if coefficients.iter().any(|&x| x >= MODULUS) || *coefficients == [0; 3] {
            return JString::from_str(env, "");
        }
        let mut material = SecretKeyMaterial(XFieldElement::new((*coefficients).map(BFieldElement::new)));
        let entropy = WalletEntropy::new(material);
        material.zeroize();
        let receive = entropy.nth_receiving_address(0, KeyType::Generation);
        let Ok(encoded) = receive.to_display_bech32m(Network::RegTest) else {
            return JString::from_str(env, "");
        };
        if !encoded.starts_with("nolgar1")
            || ReceivingAddress::from_bech32m(&encoded, Network::RegTest).ok().as_ref() != Some(&receive)
            || ReceivingAddress::from_bech32m(&encoded, Network::Main).is_ok() {
            return JString::from_str(env, "");
        }
        JString::from_str(env, encoded)
    }).resolve::<jni::errors::ThrowRuntimeExAndDefault>()
}


// Test-only receipt scan. The trusted tip is a CI-provided checkpoint, not a
// standalone consensus proof; no live node, spending claim or exported seed.
#[derive(serde::Deserialize)]
struct ReceiptCheckpoint { network:String, address:String, first:String, tip:String, height:u64 }
#[derive(serde::Deserialize)]
struct ReceiptEnvelope { jsonrpc:String, id:u64, result:neptune_rpc_api::model::message::GetBlocksResponse }
fn scan_ci_receipt(entropy_bytes: &[i8;24], raw: &[i8], checkpoint: &[i8]) -> Option<String> {
    use neptune_consensus::transaction::transaction_kernel::TransactionKernel;
    use neptune_consensus::type_scripts::native_currency_amount::NativeCurrencyAmount;
    use neptune_wallet::address::SpendingKey;
    use tasm_lib::triton_vm::prelude::{BFieldElement,XFieldElement};
    use std::collections::HashMap;
    use zeroize::Zeroizing;
    let mut coeffs=Zeroizing::new([0u64;3]);
    for (i,word) in coeffs.iter_mut().enumerate(){
        let mut bytes=Zeroizing::new([0u8;8]);
        for (n,b) in bytes.iter_mut().enumerate(){*b=entropy_bytes[i*8+n] as u8;}
        *word=u64::from_le_bytes(*bytes);
    }
    if *coeffs==[0;3] || coeffs.iter().any(|&v|v>=0xffff_ffff_0000_0001){return None}
    let mut material=SecretKeyMaterial(XFieldElement::new((*coeffs).map(BFieldElement::new)));
    let entropy=WalletEntropy::new(material);material.zeroize();
    let key=entropy.nth_spending_key(KeyType::Generation,0);
    let address=key.to_address();
    let cp:ReceiptCheckpoint=serde_json::from_slice(&checkpoint.iter().map(|&b|b as u8).collect::<Vec<_>>()).ok()?;
    if cp.network!="regtest" || address.to_display_bech32m(Network::RegTest).ok()?!=cp.address ||
        ReceivingAddress::from_bech32m(&cp.address,Network::Main).is_ok(){return None}
    let response:ReceiptEnvelope=serde_json::from_slice(&raw.iter().map(|&b|b as u8).collect::<Vec<_>>()).ok()?;
    if response.jsonrpc!="2.0"||response.id!=73{return None}
    use neptune_consensus::block::block_kernel::BlockKernel;
    use neptune_mutator_set::ms_membership_proof::MsMembershipProof;
    use neptune_mutator_set::mutator_set_accumulator::MutatorSetAccumulator;
    use neptune_mutator_set::removal_record::RemovalRecord;
    use neptune_wallet::incoming_utxo::IncomingUtxo;
    use neptune_rpc_api::model::wallet::block::RpcWalletBlock;
    use tasm_lib::prelude::{Digest,Tip5};
    if !(2..=3).contains(&cp.height)||response.result.blocks.len()!=cp.height as usize{return None}
    let blocks=&response.result.blocks;
    if format!("{:x}",blocks[0].hash())!=cp.first||
        format!("{:x}",blocks.last()?.hash())!=cp.tip{return None}
    for (i,block) in blocks.iter().enumerate(){
        if block.kernel.header.height.value()!=(i as u64+1)||
            (i>0&&block.kernel.header.prev_block_digest!=blocks[i-1].hash()){return None}
    }
    let post=|block:&RpcWalletBlock| -> Option<MutatorSetAccumulator>{
        let kernel:BlockKernel=block.kernel.clone().into();
        Some(kernel.body.mutator_set_accumulator_after(kernel.guesser_fee_addition_records(block.hash()).ok()?))
    };
    let first:TransactionKernel=blocks[0].kernel.body.transaction_kernel.clone().into();
    // New disposable device wallet only; do not claim genesis or older wallet recovery.
    if SpendingKey::scan_announcements_for_keys(&first.announcements,[key.clone()]).into_iter().any(|u|first.outputs.contains(&u.addition_record())){return None}
    struct Tracked{incoming:IncomingUtxo,item:Digest,proof:MsMembershipProof,spent:bool}
    let mut tracked=Vec::<Tracked>::new();
    let mut msa=post(&blocks[0])?;
    for block in &blocks[1..]{
        let kernel:BlockKernel=block.kernel.clone().into();
        let update=kernel.mutator_set_update(block.hash(),Network::RegTest).ok()?;
        let expected=post(block)?;
        let mut independently=msa.clone();
        update.apply_to_accumulator(&mut independently).ok()?;
        if independently.hash()!=expected.hash(){return None}
        let txn=&kernel.body.transaction_kernel;
        let mut own=HashMap::new();
        for incoming in SpendingKey::scan_announcements_for_keys(&txn.announcements,[key.clone()]){
            let record=incoming.addition_record();
            if !txn.outputs.contains(&record){continue}
            if !incoming.utxo.all_type_script_states_are_valid(){return None}
            if let Some(previous)=own.insert(record,incoming.clone()){if previous!=incoming{return None}}
        }
        let mut removals=update.removals.clone();
        for addition in &update.additions{
            let items:Vec<_>=tracked.iter().map(|t|t.item).collect();
            let mut proofs:Vec<_>=tracked.iter_mut().map(|t|&mut t.proof).collect();
            MsMembershipProof::batch_update_from_addition(&mut proofs,&items,&msa,addition).ok()?;
            RemovalRecord::batch_update_from_addition(&mut removals.iter_mut().collect::<Vec<_>>(),&msa);
            if let Some(incoming)=own.remove(addition){
                let item=Tip5::hash(&incoming.utxo);
                let proof=msa.prove(item,incoming.sender_randomness,incoming.receiver_preimage);
                tracked.push(Tracked{incoming,item,proof,spent:false});
            }
            msa.add(addition);
        }
        if !own.is_empty(){return None}
        removals.reverse();
        while let Some(removal)=removals.pop(){
            if !msa.can_remove(&removal){return None}
            for t in &mut tracked{
                if t.proof.compute_indices(t.item)==removal.absolute_indices{
                    if t.spent{return None}
                    t.spent=true;
                }
            }
            let mut proofs:Vec<_>=tracked.iter_mut().map(|t|&mut t.proof).collect();
            MsMembershipProof::batch_update_from_remove(&mut proofs,&removal).ok()?;
            RemovalRecord::batch_update_from_remove(&mut removals.iter_mut().collect::<Vec<_>>(),&removal);
            msa.remove(&removal);
        }
        if msa.hash()!=expected.hash(){return None}
        // An unexpected membership failure is unavailable, never a silent zero.
        for t in &tracked {
            if msa.verify(t.item,&t.proof)==t.spent{return None}
        }
    }
    let timestamp=blocks.last()?.kernel.header.timestamp;
    let available:Vec<_>=tracked.iter().filter(|t|!t.spent&&t.incoming.utxo.release_date().is_none_or(|date|date<=timestamp)).collect();
    let amount:NativeCurrencyAmount=available.iter().map(|t|t.incoming.utxo.get_native_currency_amount()).sum();
    Some(format!("{}|{}|{}",cp.height,amount.display_n_decimals(8),available.len()))
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_lionshare_trident_walletlab_WalletLab_nativeScanReceipt<'local>(
    mut unowned: jni::EnvUnowned<'local>, _class:jni::objects::JClass<'local>,
    seed:jni::objects::JByteArray<'local>, raw:jni::objects::JByteArray<'local>,
    checkpoint:jni::objects::JByteArray<'local>
)->jni::objects::JString<'local>{
    use jni::objects::JString;
    use zeroize::Zeroizing;
    unowned.with_env(|env| -> jni::errors::Result<_>{
        if !cfg!(target_os="android") || seed.len(env)?!=24 || raw.len(env)?>16*1024*1024 ||
            checkpoint.len(env)?>64*1024{return JString::from_str(env,"")}
        let mut entropy=Zeroizing::new([0i8;24]);
        seed.get_region(env,0,&mut entropy[..])?;
        let mut blocks=vec![0i8;raw.len(env)?];
        let mut cp=vec![0i8;checkpoint.len(env)?];
        raw.get_region(env,0,&mut blocks)?;
        checkpoint.get_region(env,0,&mut cp)?;
        // Never include parsed test fixture or decrypted data in native panic logs.
        std::panic::set_hook(Box::new(|_| eprintln!("Native test receipt scan failed")));
        // Native scanning may require more stack than the Android UI thread.
        let result=std::thread::Builder::new().stack_size(32*1024*1024).spawn(move||
            scan_ci_receipt(&entropy,&blocks,&cp)
        ).ok().and_then(|handle|handle.join().ok()).flatten();
        JString::from_str(env,result.as_deref().unwrap_or(""))
    }).resolve::<jni::errors::ThrowRuntimeExAndDefault>()
}
