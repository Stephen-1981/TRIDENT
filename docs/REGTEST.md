# TRIDENT · Regtest feasibility and receipt matching

**23 December 2026 · v0.4 wallet feasibility lab**

The public demo remains v0.3.7. The separate developer receipt matcher and CLI probe cannot be reached by the website. No production wallet, live event feed or signing is enabled.

## 0.4.3 · private clipboard controls

**Owner report · 23 December 2026.** Both local wallet checks passed (2/2). The exact checks and device configuration were not recorded. Cross-device recovery and network payments remain separate acceptance tests.

[Run 51387171324](https://github.com/Stephen-1981/TRIDENT/actions/runs/51387171324) passed all 12 emulator phases including sensitive metadata, backup paste, clearing an owned clip, preserving replacement text and restoring via paste. The exact private APK matched the CI digest. Physical clipboard history and timing on Samsung remain unverified.

After selecting the disposable-wallet checkbox, show and copy the test words, then hide them. Choose Paste test recovery words to fill the masked entry and verify separately. For a blank installation, transfer the original regtest address first. Select disposable restore, use Paste recovery words and explicitly verify. The older 0.4.2 APK requires manual entry.

Only paste on request. Reject non-text, multi-item, linked or malformed input. A pasted phrase must still pass the wallet checks. The app marks its own copy as sensitive and attempts to remove it after paste or 60 seconds while foregrounded. Background access, process death, keyboard history and synced clipboards prevent guaranteed removal. Use disposable test words only.

## 0.4.2 · native offline recovery · private source

**Verified on the Android emulator.** [Run 51310956910](https://github.com/Stephen-1981/TRIDENT/actions/runs/51310956910) passed 12/12 phases at `1da3464`. Both architectures compiled. The owner package exercised cancellation before creation. The second Android sandbox used the native restore controls for incorrect and correct words, verified the same address after restart and checked the historical 0.09 test NPT spend with disposable snapshots. The test also checked partial-file rejection, focus redaction, consent reset and refusal to overwrite an existing vault. Physical input, the owner package without fixture snapshots and live network recovery remain unverified.

[First attempt](https://github.com/Stephen-1981/TRIDENT/actions/runs/51304757559) stopped at emulator focus. The driver allows one new launch solely for the specific pre-wallet Home focus error. [Second attempt](https://github.com/Stephen-1981/TRIDENT/actions/runs/51307218829) completed payment but crashed at fresh restore. The driver now checks the actual consent state and enabled action. The subsequent full run passed. No wallet operation is retried automatically by this change.

The new native wallet offers **Restore test wallet** on a blank installation after checking local storage. **Open test wallet** creates a new identity there. Preserve the original device. Use an empty, separate test installation for restoration. The older handover APK has no restore control.

1. From the original disposable test wallet, retain its complete regtest receive address privately and record its 18 test words on paper. A public address can still link activity. Do not send either to the project or paste recovery words into any app.
2. On the blank target choose Restore test wallet before opening. Supply the original address, confirm disposable use and manually enter the 18 lowercase words in order with single spaces. The form clears on lost focus. Use a trusted keyboard. Never use an existing real wallet.
3. **Verify and restore** runs the native self-test, validates the regtest address, checks the canonical phrase against that address, checks the empty vault again, encrypts locally and reopens the saved record. Confirm the same address on both screens privately. The balance remains unknown until independently verified.
4. An incorrect entry must leave the target empty. If a key, vault, partial file or dependent state already exists, stop. Never remove it to force recovery. Key creation and file commit are separate operations. A crash can leave a key without its record. Safe resolution of partial states remains open.

The native form uses the same regtest derivation as the earlier CI sandbox. The alternate package additionally checks historical snapshots. No snapshots, payment history, balance, pairing or transaction status are imported by the owner form. A valid phrase has no inherent network label. A matching test address is a consistency check, not proof that a phrase has never been used elsewhere. Keep this experiment strictly disposable.

## Checkpoint 0.4.1 · private engineering evidence · 23 December 2026

- [Integrated owner run 51298927449](https://github.com/Stephen-1981/TRIDENT/actions/runs/51298927449) passed all 12 emulator phases at `db2cabb`. The manual-entry driver rejected incorrect words, verified the correct disposable backup, checked focus redaction and confirmed the 0.09 test NPT payment. The host validated mock-regtest heights 2 and 3. The separate CI target restored and reopened the historical wallet. Programmatic text entry and a focus callback still require a real handset follow-up.
- [Proof run 51297566398](https://github.com/Stephen-1981/TRIDENT/actions/runs/51297566398) passed at `2b65112`. The verifier matched the full typed wallet projection and rejected an altered proof leaf. The genuine collection passed offline. Mock proofs, wrong state, duplicate and regtest policy were rejected by the strict gate.
- [Regression run 51299877448](https://github.com/Stephen-1981/TRIDENT/actions/runs/51299877448) passed both shell identity checks, 24 Node tests and five synthetic device checks. The prior APK contains the earlier recovery flow. No updated APK was distributed.

## Android evidence by environment

| Evidence | What passed | What remains open |
|---|---|---|
| [Handover pilot](https://github.com/Stephen-1981/TRIDENT/actions/runs/51291566263), Android emulator | All 12 instrumentation phases. A 0.10 input paid 0.09 test NPT with a 0.01 fee. Both isolated nodes observed settlement. Fresh disposable restore in a second package reproduced historical receipt and spend through restart. | Owner-facing import on a blank physical device, arbitrary amounts and live settlement |
| Same run, Linux host | Two nodes agreed on full block bytes at checkpoints 2 and 3. The host checked pinned genesis, ancestry, mock consensus and wallet projection before serving data. | Independent phone validation, non-mock PoW, competing branches and rescan |
| [Genuine proof admission](https://github.com/Stephen-1981/TRIDENT/actions/runs/51286719642), offline | A genuine six-component proof collection passed a strict admission check using Testnet(1) policy against an isolated RegTest accumulator. Mixed mock proofs, wrong state and duplicate admission were rejected. | Current public testnet, mempool acceptance, inclusion and a recipient on that network |
| [APK identity](../device-qa/README.md), local | Attached private APK matches the recorded digest. The embedded Voyage asset is byte-identical to the generated pilot shell. | Actual hardware, Android keyboard and lifecycle, memory, thermal performance and hardware-backed authentication |

The [tested source](https://github.com/Stephen-1981/TRIDENT/commit/ca35047540924cb1540086129873bb0634e9d355) and [handover HEAD](https://github.com/Stephen-1981/TRIDENT/commit/acbde847213d8a639695494cef2410bdb612b7f5) differ only by removal of the one-time delivery certificate. The historical APK is distinct from subsequent source changes. Do not distribute it.

### Reproduction and acceptance

Use the [owner workflow](../.github/workflows/mobile-owner-pilot.yml) on a disposable runner for the integrated journey. Use the [admission workflow](../.github/workflows/mobile-proof-admission.yml) separately for proof validation. Both pin Core at `ebfeacf388ebaae1b48bf5e71dc26595e70de749`. Never combine these two runs into a claim that a genuine proof settled on a network. The public demo has no connection to these jobs.

The [network definitions](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-primitives/src/network.rs) distinguish RegTest, TestnetMock and numbered test networks. Before external testing, establish the current numbered test network, exact genesis, compatible software, independent nodes and a source of valueless test funds. Stop on missing identity, any mock policy or mainnet selection. A network flag in a local verifier alone proves no peer connection.

## Verified native lab checkpoint

[CI run 50970316871](https://github.com/Stephen-1981/TRIDENT/actions/runs/50970316871) verified two fresh isolated regtest wallets, distinct generation addresses, copied-wallet restoration, and seed import reproducing two distinct address indices. Both native addresses passed the TRIDENT format check; a real Core process at height zero also returned a readable balance and a node-backed receive address. These are Linux lab results, not Android wallet integration, proof of payment, or funded-wallet recovery.

[CI run 50974169589](https://github.com/Stephen-1981/TRIDENT/actions/runs/50974169589) repeated the native recovery and receiving checks and passed all three funding fixture tests, but stopped at native funding. It did not establish an available balance. The stage-only error did not establish a cause.

[CI run 50978532803](https://github.com/Stephen-1981/TRIDENT/actions/runs/50978532803) reproduced the failure after the initial zero balance at genesis was confirmed. The mock-block CLI returned an error after about ten seconds; subsequent read-only probes did not establish chain state. The node lifetime and reason for that error were not captured. The updated lab binds peers explicitly to loopback, classifies CLI connectivity errors, and captures private native diagnostics in a disposable local file, reporting only fixed error categories and a validated source location if present. No raw native output is published.

[CI run 50978867681](https://github.com/Stephen-1981/TRIDENT/actions/runs/50978867681) classified the CLI result as RPC deadline and proved that the native node exited on SIGABRT. No block or available balance was established. The launcher omitted the 32 MiB Rust thread stack configured in [upstream .cargo/config.toml](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/.cargo/config.toml). The next run restores that setting in the isolated child environment and checks for a stack-overflow category. This is a candidate fix, not yet a confirmed root cause.\n\n[CI run 50979239141](https://github.com/Stephen-1981/TRIDENT/actions/runs/50979239141) passed after reinstating the upstream Rust thread stack. Native Core advanced from height zero to one and reported a positive confirmed available test balance. The mock-block CLI still reached its RPC deadline; the read-only observation verified the resulting chain state without sending a duplicate request. This proves the isolated funding path, not a mainnet reward.

[CI run 50979705632](https://github.com/Stephen-1981/TRIDENT/actions/runs/50979705632) confirmed the funded sender again, but the payment stopped before sending at the recipient network guard. The recipient had just started; the pinned CLI can return success with empty stdout if RPC connection fails. The actual response was not captured, so this remains a candidate explanation. Empty responses are now retried only during bounded read-only synchronization; unexpected nonempty networks still fail immediately. Both nodes must confirm regtest immediately before sending or mining. Fixtures test temporary and persistent missing network responses and interruption before mutation.

[CI run 50985076808](https://github.com/Stephen-1981/TRIDENT/actions/runs/50985076808) passed all 12 lab fixtures but stopped earlier at native funding: RPC deadline, process still running, height zero after 15 observations. It did not reach the payment readiness change. The pinned Core [mock block implementation](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core/src/api/regtest/regtest_impl.rs) performs a randomized mock proof-of-work guessing loop before it announces the block. The unoptimized CI build may need longer; the cause of this particular delay is not established. The lab now permits 120 read-only observations without retrying the command, and checks that a deadline followed by late funding is still handled exactly once.

[CI run 50986554769](https://github.com/Stephen-1981/TRIDENT/actions/runs/50986554769) verified native funding, an acknowledged send of 0.1 test NPT between two independent loopback wallets, exact unconfirmed recipient amount, and both nodes at height two with the exact confirmed recipient amount and all captured transaction output commitments present in both canonical blocks. The confirmation block RPC exceeded its deadline, but the block was observed without reissuing the mutation. All 13 lab fixtures passed. This is a mock-proof regtest transaction with no monetary value, not a mainnet or mobile payment.

[CI run 50987651230](https://github.com/Stephen-1981/TRIDENT/actions/runs/50987651230) passed all 17 lab fixtures and the three-node native test. The fresh recipient seed reproduced the actual paid address, the fresh node synchronized and already recovered the exact 0.1 test NPT before the first rescan, each of two historical announced UTXO rescans retained the exact confirmed amount without double credit, and a restart again verified the expected confirmed balance. This establishes seed-only recovery on an isolated mock-proof native chain, not a mobile or mainnet wallet.

The recovery lab imports only the funded recipient's disposable seed into a fresh third data directory, checks the actual paid generation address, synchronizes a third loopback node, runs the pinned native [announced UTXO rescan](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/docs/src/user-guides/wallet-rescan.md) twice with completion markers and exact confirmed amount on the same chain, then restarts that wallet and rechecks the balance. It records whether sync had recovered the balance before rescan. No private wallet material leaves the isolated process; fixtures cannot establish native recovery.

The updated lab brings up an independent recipient node with distinct ports on loopback. It requires both nodes to agree on the funded tip, an empty recipient and mempools, one on-chain test payment of 0.1 NPT, an exact unconfirmed recipient balance, then a second mock block and a shared tip with exact confirmed recipient balance. The transaction output commitments captured privately from the sender mempool must appear in both nodes’ confirmed block. The fixture tests exercise failure gates and the no-repeat rule; only native CI can verify the payment. The public mobile demo is unchanged.

The updated lab adds a bounded funding check and reports only predefined diagnostic categories. If the CLI reports a deadline or another error, it observes the chain for a bounded interval rather than issuing another mock-block mutation. Funding requires both height one and a positive confirmed available balance; CLI acknowledgment is recorded separately. Only a fresh empty regtest wallet at genesis is eligible. The official mock-block command must advance the height to one and produce a positive confirmed available test balance. The guard tests use fixtures; the native result must come from the isolated CI run, not the fixture assertions. No balance, address, seed or wallet file is logged. Regtest blocks use mock proofs and have no monetary value. This is preparation for a two-wallet payment test, not proof of mining performance or a settled transfer.

## What was checked

Reviewed Neptune Core [CLI command handling](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core-cli/src/main.rs), [wallet command definitions](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core-cli/src/command/wallet.rs), [amount formatting](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-consensus/src/type_scripts/native_currency_amount.rs) and [wallet status fields](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core/src/state/wallet/wallet_status.rs) at revision `ebfeacf388ebaae1b48bf5e71dc26595e70de749`. This is a source review. The original CLI fixture tests and missing-CLI path were exercised locally. The native CI lab separately builds the pinned Core and CLI (or uses its matching cached binaries) and runs on an isolated loopback network.

## Local read-only check

Use a dedicated isolated regtest environment with matching Core and CLI builds. Never run this against a funded wallet. See the [existing setup and connector guide](../work/README.md). From the repository root run

```sh
node work/probe.cjs
```

The probe requires regtest before and after each read. It checks block height on both sides of a confirmed-available-balance query, rejects a change and validates the display format. It reports only network, height and whether the amount could be read. It creates no addresses, files or payments. A stable height cannot prove the wallet is synced, rule out same-height reorganisations or establish that an invoice was paid. The CLI displays eight decimal places. Never convert that rounded figure into signing units or match a payment from a balance delta.

Do not export raw wallet status for a bug report. It can contain private output data. Use synthetic input in public issues.

## What the matcher guarantees in tests

[The matcher](../work/receipts.js) rebuilds state from supplied events. Every request needs a unique destination. Each output has a stable identity and an ordered observation sequence. Repeated observations do not add another credit. A newer reversal supersedes an earlier confirmation. Partial, late, multiple or excessive active outputs go to review. An unrelated output does not settle the request. Amounts use integer strings. The six-decimal fixture scale is specific to the demo.

The [test fixture](../work/receipts.test.cjs) is independent of the wallet. Its two requests each expect four NPT. A locked confirmation settles one request but contributes nothing to the example's available total. Here “available” means an unlocked matched amount in this exercise. It is not a wallet balance and does not account for subsequent spending.

## Next integration gate

1. Establish a supported wallet interface that can supply stable output identity, exact amounts, trusted network and destination mapping, confirmation, lock and spend information without handing the UI private wallet records.
2. Define how notifications are ordered across rescan and reversal. The fixture sequence is a local observer contract. Block height alone cannot implement it.
3. With two independent test wallets, make equal requests to separate destinations. Pay only B. Confirm A remains open after a restart, rescan and restoration on another device. Test a reversal and a delayed notification. Keep wallet files and payment records private.
4. Document reproducible results and the wallet version before enabling any real payment detection. Continue to block production signing.

## Regression checks

```sh
node build.cjs
node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs tests/mining.test.cjs lab/funding.test.cjs lab/payment.test.cjs lab/recovery.test.cjs
```

The build also checks the Pay screen, expired timers, receipt replay, saved progress and reset behaviour. Follow with a manual check at 320 and 360 px and verify Send, Receive and Swap are reachable above the bottom navigation.

## Android wallet compatibility

22 December 2026 · Source review only

The [mobile lockfile](https://github.com/zeokin/npt-mobile-wallet/blob/b9758b89dfd75827f6a78df997dafbb69562cd0b/src-tauri/Cargo.lock) resolves neptune-cash 0.11.0. The [Core manifest](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core/Cargo.toml) declares 0.21.0. The gap requires testing. It does not prove incompatibility.

The [mobile implementation](https://github.com/zeokin/npt-mobile-wallet/blob/b9758b89dfd75827f6a78df997dafbb69562cd0b/src-tauri/src/lib.rs) includes mainnet defaults. Its [README](https://github.com/zeokin/npt-mobile-wallet/tree/b9758b89dfd75827f6a78df997dafbb69562cd0b) describes local keys, local proving and a supporting node. Treat it as a reference until reuse rights and compatibility are established. No wallet code was imported into the demo.

1. Require explicit regtest selection and verify the node network before wallet creation. Refuse missing, unexpected or changed networks. Keep the native test process separate from WebView.
2. Compare the node, chain, wallet, archival and utxoindex calls used by the mobile client against the pinned node. Check request types, response decoding, proof acceptance and data visible to the node.
3. Demonstrate create, restore, sync and the two-wallet receipt test above. Measure proof latency, peak memory and interrupted sends before committing to embedded signing.
4. Keep collectibles local until a distinct native test proves unique issuance, transfer and current ownership. [Type scripts](https://docs.neptune.cash/consensus/utxo.html) describe state transitions. They alone do not establish mobile NFT support. Verify that transferring a badge moves its perk once while the earned rank stays with the original user.

## 0.4.4 · private wallet setup evidence

[Android run 51416424033](https://github.com/Stephen-1981/TRIDENT/actions/runs/51416424033) passed all 12 emulator phases at 5f67d5c, including shell navigation, create, backup reopen, enrollment, isolated payment, tamper handling, fresh restore and reopen. [Web and evidence checks](https://github.com/Stephen-1981/TRIDENT/actions/runs/51416423849) passed. The earlier [Profile navigation failure](https://github.com/Stephen-1981/TRIDENT/actions/runs/51412205835) prompted a stable-bounds wait before a single tap. Confirm that route on physical phones.

Verified private APK SHA-256 `511b0f8ef2f4ebf678e4a56592a628b5fbb3ade8172a3227af0c5e868830fc9f`. Side-by-side debug build only. Device checks, public network validation and production recovery remain open. See [setup checklist](MOBILE-PLAN.md#private-044-wallet-setup).
