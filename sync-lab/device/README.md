# Disposable Android paired sync experiment

This CI-only variant is separate from the offline V6 Wallet Lab and the public TRIDENT demo. It is **not a usable mainnet wallet**. The workflow generates a distinct Android application ID in its disposable checkout and never uploads the APK or wallet records. No production source or existing APK is replaced.

- Two genuine Neptune regtest nodes run in a fresh, isolated network namespace. They confirm two payments to a new Android-generated disposable address. The first payment is verified before the second is initiated.
- Public wallet block RPC bytes must match exactly on both nodes. The relay runs only on host loopback and signs those raw bytes using an ephemeral paired key. Only its public key and first agreed checkpoint are provisioned independently to Android. The app requests only a challenge nonce and prior checkpoint, never a wallet address, seed or proof witness.
- Android remains in airplane mode with Wi-Fi and mobile data disabled. ADB reverse connects the hard-coded loopback endpoint. The test application has Internet permission solely for this experiment.
- The signed metadata binds the challenge, prior height/tip, expiry, current height/tip and raw hash. Rust scans the blocks, verifies block hashes and continuity including the previous accepted anchor, and reconstructs unspent test outputs. The app atomically commits the checkpoint and receipt only after validation, rescans the saved record on restart, and reports no fresh balance if a new response fails.
- Instrumentation tests fresh 0.1 test NPT, repeat/reopen, correctly signed forged tip, later 0.3 test NPT, wrong public key, signed rollback and recovery. Native prior-anchor rejection is exercised independently. The hardware-backed wallet vault is not exported or rewritten.
- The relay and pinned first checkpoint are trusted test fixtures, not an independent full consensus or reorg protocol. The app-private checkpoint record protects normal restart and failure cases, not root-level rollback or device compromise. The experiment does not perform real NPT sends, full transaction proofs, production network discovery, or live mainnet validation.

Run via the separate `TRIDENT Android authenticated regtest sync` GitHub Actions workflow. No real funds or private user wallet may be imported.
