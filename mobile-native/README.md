# TRIDENT native Android wallet engineering

## Evidence and boundary

The separate Linux regtest lab verified native sending, receiving and funded seed-only recovery, including two rescans and a restart. See [native evidence](../docs/REGTEST.md). The existing Android demo is deliberately offline and has no wallet bridge. Do not give its WebView wallet seeds, spending keys, authentication material, network access, or a general-purpose RPC bridge.

At Core revision `ebfeacf388ebaae1b48bf5e71dc26595e70de749`, the [Apache-2.0 neptune-wallet crate](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-wallet/Cargo.toml) exposes storage-agnostic key derivation, output construction, change and coin selection. Its [public API](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-wallet/src/lib.rs) explicitly leaves UTXO persistence to consumers. Core includes heavier database, native proving, networking and process dependencies. This is not a ready-made mobile wallet SDK.

## Initial compatibility gate

Run the example in the pinned upstream workspace using its Cargo.lock and Android NDK 27.2.12479018. Use the fixed public upstream test entropy only; derive and restore two generation addresses; encode and decode a regtest address and verify mainnet decoding is rejected. Run the native executable on an offline x86_64 Android 15 emulator. Log only the single success marker, no address or seed. No binary is uploaded or included in an APK. This is a native API compatibility check, not payment, sync, key protection, ARM64 performance, or handset readiness.

[CI 50989154131](https://github.com/Stephen-1981/TRIDENT/actions/runs/50989154131) passed the pinned x86_64 Android build and offline emulator shell execution: `TRIDENT_ANDROID_NATIVE_REGTEST_ADDRESS_RECOVERY_OK`. This verifies native derivation and phrase round-trip from public test entropy on Android, not mobile funds or key security.

[CI 50991705313](https://github.com/Stephen-1981/TRIDENT/actions/runs/50991705313) built both x86_64 and AArch64 JNI shared libraries and verified their method exports. Java compilation reported a deprecation note, but D8 received an unexpanded class glob and failed with NoSuchFileException; the APK was not built and the UI was not tested. The next build packages classes into a JAR, explicitly verifies the expected entry, and passes that JAR to D8.

The next developer-only checkpoint builds a separate, no-permission, no-WebView Wallet Lab APK containing both x86_64 and ARM64 native libraries. A single JNI method with no user arguments returns only a pass/fail integer; it generates two disposable random test entropies, derives distinct receiving addresses, reconstructs two indices from each in-memory phrase, verifies the regtest address codec and rejects mainnet decoding. No address/seed is displayed, exported or persisted. Android UI invokes the native check off its main thread. The emulator must pass on launch and after a force-stop/relaunch before the disposable APK is made available. ARM64 hardware execution, permanent key storage and actual network functions remain separate gates. Do not deposit funds or use a real seed in this lab.

## Architecture roadmap

1. **Native Android service module**, separate app/package from demo: vetted Rust wallet crate, small typed JNI boundary, and native screens for setup/recovery, authorisation, permissions and errors. No public WebView bridge; no shell commands taking untrusted arguments. Start offline and close capabilities until explicitly authorized.
2. **Key protection**: use unique OS randomness and reviewed native derivation, encrypt wallet secret at rest with an Android Keystore-protected key; never store a recovery phrase in browser data, logs, clipboard, backup or screenshots. Test backup and recovery with disposable secrets, then hardware and lifecycle behaviour. A public receiving address is not a secret but must not be put into analytics or share cards.
3. **Sync and proving**: compare full Core ARM64 feasibility against locally controlled wallet and a supporting public-data node. A remote provider must never receive spending keys, seeds or trusted authority over balances. Measure peak memory, latency, power, data use and verification of chain and UTXO state. Invalid or stale state disables spending. No real endpoint until approved.
4. **Typed contact with UI**: expose bounded public status and receive intents only in early regtest builds; native review before any eventual signing; amount represented in exact native integer units. Separate demo/regtest/mainnet builds and data. Never derive a real payment state from a simulation, timer, unverified balance delta or remote service response.
5. **Release gates**: Android ARM64 test, funded regtest round-trip using native UI, incorrect-network and restore/reorg tests on physical handset, independent wallet security review, and separately approved mainnet or public release. If embedded local proving is not feasible, consider a companion workflow using a separately reviewed wallet instead of a custodial shortcut.

