# Disposable integrated wallet experiment

This test combines the independently verified V6 protected send gate and V7 authenticated checkpoint receiver in one distinct Android package. It does not change the existing labs or the public demo, and does not upload an APK or wallet records.

A fresh disposable protected wallet receives 0.1 test NPT from two agreeing isolated nodes. Independently provisioned pairing public key, first checkpoint and test recipient bind the source and send review. The Android UI refreshes the signed checkpoint; the user must explicitly accept the disposable privacy disclosure and confirm the exact 0.09 test NPT plus 0.01 fee. Preparing the transaction requires another fresh authenticated checkpoint matching the reviewed recipient and tip. One app-private pending record prevents repeating preparation across restarts.

The isolated CI harness submits only that public mock-proof transaction once (the separate genuine proof benchmark is independent), then two nodes confirm the exact destination amount. Signed raw block updates must match byte-for-byte on both nodes, pass native prior-anchor, wallet and exact pending transaction inclusion checks before durable balance/cursor advancement. Wrong tip, wrong key and signed rollback leave the previous record unchanged and display unavailable, never a fabricated balance. A valid fresh checkpoint restores the confirmed zero balance without enabling another send.

No user seed, witness, real funds, mainnet, public testnet or public service. The test is not actual production consensus validation, autonomous app-network submission, recursive proof generation or a production release.
