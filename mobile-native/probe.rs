//! TRIDENT native Android compatibility probe. Only upstream's public,
//! deterministic devnet test entropy; never accept personal seeds or funds.
use neptune_primitives::network::Network;
use neptune_wallet::address::{KeyType, ReceivingAddress};
use neptune_wallet::secret_key_material::SecretKeyMaterial;
use neptune_wallet::wallet_entropy::WalletEntropy;

fn verify() -> bool {
    let entropy = WalletEntropy::devnet_wallet();
    let material: SecretKeyMaterial = WalletEntropy::devnet_wallet().into();
    let words = material.to_phrase();
    if words.len() != 18 {
        return false;
    }
    let Ok(restored) = WalletEntropy::from_phrase(words.iter()) else {
        return false;
    };
    let address = entropy.nth_receiving_address(0, KeyType::Generation);
    let next = entropy.nth_receiving_address(7, KeyType::Generation);
    let Ok(display) = address.to_display_bech32m(Network::RegTest) else {
        return false;
    };
    address != next
        && restored.nth_receiving_address(0, KeyType::Generation) == address
        && restored.nth_receiving_address(7, KeyType::Generation) == next
        && ReceivingAddress::from_bech32m(&display, Network::RegTest).is_ok_and(|a| a == address)
        && ReceivingAddress::from_bech32m(&display, Network::Main).is_err()
}

fn main() {
    if !cfg!(target_os = "android") || !verify() {
        eprintln!("TRIDENT Android native wallet compatibility probe failed");
        std::process::exit(1);
    }
    println!("TRIDENT_ANDROID_NATIVE_REGTEST_ADDRESS_RECOVERY_OK");
}
