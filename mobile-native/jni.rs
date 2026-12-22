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

#[no_mangle]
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
#[no_mangle]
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
#[no_mangle]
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
