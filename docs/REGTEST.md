# TRIDENT · Regtest feasibility and receipt matching

**v0.3.1 · 21 December 2026 · Preparatory work for v0.4**

The [demo](https://stephen-1981.github.io/TRIDENT/) runs synthetic receipt scenarios offline. The CLI probe is a separate Node.js program. The public website cannot reach a wallet through it. There is no production wallet, signing, live event feed or tested wallet recovery in this release.

## What was checked

Reviewed Neptune Core [CLI command handling](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core-cli/src/main.rs), [wallet command definitions](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core-cli/src/command/wallet.rs), [amount formatting](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-consensus/src/type_scripts/native_currency_amount.rs) and [wallet status fields](https://github.com/Neptune-Crypto/neptune-core/blob/ebfeacf388ebaae1b48bf5e71dc26595e70de749/neptune-core/src/state/wallet/wallet_status.rs) at revision `ebfeacf388ebaae1b48bf5e71dc26595e70de749`. This is a source review. The development environment has no installed Neptune node or CLI. The missing-CLI path was exercised locally. The successful CLI responses in the tests are fixtures.

## Local read-only check

Use a dedicated isolated regtest environment with matching Core and CLI builds. Never run this against a funded wallet. See the [existing setup and connector guide](../work/README.md). From the repository root run

```sh
node work/probe.cjs
```

The probe requires regtest before and after each read. It checks block height on both sides of a confirmed-available-balance query, rejects a change and validates the display format. It reports only network, height and whether the amount could be read. It creates no addresses, files or payments. A stable height cannot prove the wallet is synced, rule out same-height reorganisations or establish that an invoice was paid. The CLI displays eight decimal places. Never convert that rounded figure into signing units or match a payment from a balance delta.

Do not export raw wallet status for a bug report. It can contain private output data. Use synthetic input in public issues.

## What the matcher guarantees in tests

[The matcher](../work/receipts.js) rebuilds state from supplied events. Every request needs a unique destination. Each output has a stable identity and an ordered observation sequence. Repeated observations do not add another credit. A newer reversal supersedes an earlier confirmation. Partial, late, multiple or excessive active outputs go to review. An unrelated output does not settle the request. Amounts use integer strings. The six-decimal fixture scale is specific to the demo.

The example in [Pay](../work/voyage.html) is intentionally independent of the calculator. Its two requests each expect four NPT. A locked confirmation settles one request but contributes nothing to the example's available total. Here “available” means an unlocked matched amount in this exercise. It is not a wallet balance and does not account for subsequent spending.

## Next integration gate

1. Establish a supported wallet interface that can supply stable output identity, exact amounts, trusted network and destination mapping, confirmation, lock and spend information without handing the UI private wallet records.
2. Define how notifications are ordered across rescan and reversal. The fixture sequence is a local observer contract. Block height alone cannot implement it.
3. With two independent test wallets, make equal requests to separate destinations. Pay only B. Confirm A remains open after a restart, rescan and restoration on another device. Test a reversal and a delayed notification. Keep wallet files and payment records private.
4. Document reproducible results and the wallet version before enabling any real payment detection. Continue to block production signing.

## Regression checks

```sh
node build.cjs
node --test work/test.cjs work/receipts.test.cjs
```

The build also checks the Pay screen, expired timers, receipt replay, saved progress and reset behaviour. Follow with a manual check at 320 and 360 px and verify request B remains reachable above the bottom navigation.
