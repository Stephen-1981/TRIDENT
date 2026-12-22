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
pub extern "system" fn Java_org_lionsshare_trident_walletlab_WalletLab_nativeSelfTest(
    _env: *mut c_void, _class: *mut c_void
) -> i32 {
    if !cfg!(target_os = "android") { return 0; }
    match (ephemeral_check(), ephemeral_check()) {
        (Some(a), Some(b)) if a != b => 1,
        _ => 0,
    }
}
