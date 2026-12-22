# On-device full proof collection feasibility

This isolated benchmark reuses the existing independently confirmed native regtest input and its real transaction VM witness. Both test nodes are shut down before proving. The device creates **all** proof-collection components using pinned upstream witness/claim APIs and real Triton VM STARK generation, with no external prover or private material export.

The initial collection is populated with invalid mock placeholders; every required slot must be replaced with a standard proof. Each real proof is checked against its exact claim and an altered claim. The full assembled collection must pass the pinned transaction verifier with the non-mock testnet verification mode selected locally; omitted lock proofs and mixed mock proofs must fail. No public testnet, mainnet, node connection, transaction broadcast, or real funds are involved. The offline test deliberately uses the regtest witness, not live network state.

The first experiment bounds each padded trace to 16,384 and caps elapsed device processing at 600 seconds. Only numeric trace heights, per-stage elapsed time, proof element count and process peak memory are emitted. The trace cap is a test limit, not a demonstrated physical phone capability. Result is explicitly either a verified genuine collection, resource-bound partial work, or failure. A genuine collection is **not** a recursively aggregated SingleProof and is not evidence of production mainnet readiness.

Only the existing wallet's public regtest address and confirmed public test blocks move between the isolated host and device. No private seed, witness, proof bytes, or transaction is pulled from the device or uploaded. Existing wallet APK, V6 mock send gate and public demo remain unchanged.
