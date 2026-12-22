# Contributing to TRIDENT

[Overview](README.md) · [Whitepaper](WHITEPAPER.md) · [Mobile specification](docs/MOBILE-PLAN.md) · [Integration checks](docs/ASSET-ROUTES.md)

The most valuable first pull request makes one part of the mobile payment journey reproducible. A failing test with a minimal synthetic example is useful. No real NPT, paid compute or exchange account is needed.

## Start with a clean checkout

```sh
git clone https://github.com/Stephen-1981/TRIDENT.git
cd TRIDENT
node --version
node build.cjs
node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs tests/mining.test.cjs lab/funding.test.cjs lab/payment.test.cjs lab/recovery.test.cjs
git status --short
```

Use Node.js 24 to reproduce the reviewed build. Use the supported wallet library’s exact units for any future settlement code. Do not turn a rounded screen value into an amount to sign.

Open `outputs/Trident-Voyage.html` directly. Try a simulated transfer, then complete the three checks. Open a fresh session without saving and test a failed mining run. The two paths should lead to different wallet states. Verify that an old receipt or a page redraw cannot replay the ceremony.

**Test coverage today.** The build runs [Voyage assertions](work/verify.cjs) in a simulated DOM. The [request tests](work/test.cjs) and [receipt tests](work/receipts.test.cjs) cover legacy request tools, synthetic receipt matching and the local probe. Neither proves a payment settled on Neptune. Inspect layouts, gestures, native sharing, camera scanning and device recovery separately.

## Pick a first contribution

These work IDs describe proposed tasks. They are not assigned GitHub issue numbers. Check [existing issues](https://github.com/Stephen-1981/TRIDENT/issues) before starting a larger change. To coordinate, open a short proposal naming the ID, what you intend to test and any dependency you need.

### MOB-01

**Build one phone journey.** Use the [screen specification](docs/MOBILE-PLAN.md#phone-experience) and [Voyage](work/voyage.html) as the reference. Prototype Welcome → Home → Receive → Activity. Use an obviously synthetic address placeholder. Keep a persistent demo label and a direct way to receive without the story.

- First PR: one navigable flow with waiting, detected, locked, available and stale states. Include screenshots at 320 and 390 px.
- Acceptance: system back preserves context. Resume neither duplicates a receipt nor turns a timer into confirmation. A fresh demo never displays a saved production balance.
- MOB-02 · Use [Android Test 6](android/README.md) on two physical phones. Verify system back, keyboard clearance, first-tap sharing, resume and explicit reset. Record device and WebView versions. Production wallet architecture remains open.

### NPT-01

**Choose a wallet boundary.** Start with the [Neptune Core repository](https://github.com/Neptune-Crypto/neptune-core) and the [existing regtest notes](work/README.md). Compare a handoff to an external wallet against local Rust integration. Do not import a production wallet.

- First PR: a decision record with exact dependency revisions, licence checks, build steps, supported calls, wallet custody, sync and proving requirements, and fallback behaviour.
- Measure: device class, OS, cold and warm startup, time to usable receive address, sync duration, peak memory, battery impact and network traffic categories. Mark anything unmeasured.
- Acceptance: a second developer can reproduce the experiment or identify a precise blocker. Reject any approach that requires handing signing keys to a provider.
- Follow-up NPT-02: two independently created regtest wallets. Restore one on a second device and verify the same expected test outputs. Report counts and outcomes without addresses or wallet files.

### PAY-01

**Review the [synthetic matcher](work/receipts.js) and specify a native event adapter.** Start with the [receipt tests](work/receipts.test.cjs) and [regtest notes](docs/REGTEST.md). Use invented identifiers. The fixture below describes expected behaviour independently of wallet RPC field names.

```json
{
  "network": "regtest",
  "requests": [
    {"id": "A", "destination": "fixture-a", "amountUnits": "4000000"},
    {"id": "B", "destination": "fixture-b", "amountUnits": "4000000"}
  ],
  "event": {
    "network": "regtest",
    "outputId": "fixture-output-1",
    "destination": "fixture-b",
    "amountUnits": "4000000",
    "state": "confirmed",
    "locked": true
  }
}
```

Use the example scale of one million units per NPT only in this fixture. Store the original amount as a string and compare as integers. These identifiers cannot receive a payment.

| Apply in order | Request A | Request B | Available from this output |
|---|---|---|---|
| Create both | Open | Open | 0 |
| Observe event as pending | Open | Detected | 0 |
| Apply confirmed event above | Open | Confirmed, locked | 0 |
| Replay identical event | Open | Confirmed, locked | 0 |
| Receive verified unlock | Open | Confirmed, available | 4000000 units |
| Reverse the output | Open | Reopened, show reversal | 0 |

Also test a wrong network, same amount to a third destination, partial payment, overpayment, late payment, out-of-order events and a restart followed by a rescan. A duplicate should never double-credit. Keep receipt state separate from spendability. A reversal may require review of already delivered goods. No automatic refund.

### GPU-01

**Build a fake rental adapter.** Use an in-memory fixture with a provider ID, quote ID, workload, device, hourly price, maximum charge, expiry, cancellation conditions and payout destination reference. Work only with mocks. Read [provider constraints](docs/ASSET-ROUTES.md) first.

- First PR: tests that reject an expired quote, refuse an unapproved workload, return one booking for repeated approval and recover an existing booking after a timeout.
- Acceptance: a provider outage marks data stale. The simulated provider stops at the cap without a connected phone. A successful job with no reward still shows its full cost. A provider event alone never credits a wallet.
- Evidence: show the sequence of synthetic events and final invoice. Do not include keys, host identifiers or payment details.

### UX-01

**Test a newcomer’s first voyage.** Follow the [pilot scorecard](docs/MOBILE-PLAN.md#pilot-scorecard). For a first PR, provide one reproducible accessibility issue and a focused fix. Test at 320, 360, 390 and 430 px with reduced motion and large text. Check keyboard focus, screen reader labels and button alternatives to spinning a compass. Test cancellation of a share operation. Do not post on behalf of a tester.

## Submit a change

1. Fork the project or use an authorised branch. Keep one behavioural change per pull request. State which of the tasks above it advances.
2. Edit the relevant source under `work/`, `android/` or `tests/`. The offline worker lives in `outputs/sw.js`. Run `node build.cjs` followed by `node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs tests/mining.test.cjs lab/funding.test.cjs lab/payment.test.cjs`. Report the actual commands and results, including anything skipped.
3. Review `git status --short` and the diff. Include the rebuilt public HTML when its source changes. Keep private regtest output, local profiles, logs, generated address batches and screenshots of real activity out of the commit.
4. Describe visible changes, failure cases, privacy impact and rollback. For a new dependency, explain why it is needed, its licence, and the exact version tested. For documentation, check links and distinguish proposed behaviour from verified behaviour.
5. Submit against `main`. Flag changes affecting signing, settlement, recovery, external providers or data collection for dedicated review. A passing demo test does not authorise production use.

## Keep documentation in sync

Include relevant documentation in the same change as the feature or fix.

- [Release notes](CHANGELOG.md) — record visible changes, why they matter, how to try them, test results and outstanding checks. Group pending changes under **Unreleased** until the build ships.
- [README](README.md) — keep the demo link, supported actions, build commands and contributor priorities current.
- [Mobile plan](docs/MOBILE-PLAN.md) — update navigation, acceptance criteria and remaining work when a flow changes.
- [Whitepaper](WHITEPAPER.md) — update product decisions, architecture, milestones and limits when they change. Separate simulations, verified integrations and proposals.
- [Asset routes](docs/ASSET-ROUTES.md) and [regtest notes](docs/REGTEST.md) — document provider evidence, network boundaries and reproducible checks when integrations change.

Before publishing, check version references, relative links and the actual labels in the app. Record physical device results separately from browser simulations.

## Sensitive findings

Do not publish secrets, real payment data or exploitable security details in a public issue. Use GitHub private vulnerability reporting if the repository offers it. Otherwise ask the maintainer for a private channel without disclosing the finding. A dedicated security contact and release-signing owner remain prerequisites for a real-funds release.
