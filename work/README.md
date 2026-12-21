# TRIDENT Split Pay · Legacy developer experiment

For the current mobile demo, start with the [project README](../README.md) and [release notes](../CHANGELOG.md). The instructions below apply only to the separate local request tool.

Create a separate Neptune Cash request for each payer. For instance, three people sharing a 12.50 NPT equipment rental owe 4.166667, 4.166667 and 4.166666 NPT, plus their own network fees. Use one request for a single invoice. This is a local prototype. It has no hosted service, contract, payment tracking or signing capabilities.

## Run locally

Use Node.js 22 or 24. No npm install required. From the extracted directory run these commands.

    node test.cjs
    node connect.cjs demo

Open the newly generated Trident.html locally. Use a fresh folder for another build. The demo deliberately has no addresses. The HTML is standalone and works without a network.

## Connect a dedicated test wallet

1. Follow the [Core setup and local test instructions](https://github.com/Neptune-Crypto/neptune-core#local-integration-test-strategy) and [Neptune guides](https://docs.neptune.cash/user-guides.html). Use matching Core and CLI builds, a separate test data directory and a dedicated regtest node at the default local CLI port. Check that neptune-cli network prints regtest and neptune-cli block-height prints Block height followed by a colon and number. Do not use a funded wallet.
2. Run `node connect.cjs 3` to allocate three receiving addresses. This advances the local wallet's address index. An interrupted run can leave unused addresses. Use 1–12 requests. The connector reads the node network, block height and next-receiving-address. It does not load wallet files or send money.
3. Open the generated regtest HTML privately. Enter the amount once. Export only individual SVG cards or copy each request. Never distribute the batch page. It contains all addresses and links the requests together. Reloading reuses those addresses. Generate a new batch for each bill.
4. Select NIP-002 for a payment URI or legacy for an address-only QR. The latter needs manual amount entry. Regtest support varies. Use the full copied address when a camera cannot scan the dense code. Verify the destination independently. Cards and links are unsigned. Anyone holding one can read its contents.
5. For the first end-to-end trial, use a second, funded regtest wallet. Check one request in each format against the full address and intended amount. Authorise a test payment only in the wallet. Mine a test block, verify the output in the recipient wallet and check that the other request remains unpaid. Repeat with identical amounts to different addresses. Do not use aggregate balance changes to match payments.

## What was tested

Node tests cover exact integer arithmetic at six decimal places, invalid entries, network refusal, duplicate and damaged addresses, the demo and both QR rendering paths with synthetic checksummed strings in a simulated DOM. No Core process, real wallet, camera scan, independent QR decoding or settlement was tested. A checksum and length check cannot establish ownership or validate the full cryptographic payload. Only use trusted local CLI output. No mainnet support.

## Source review and design decisions

- [Alan Szepieniec](https://github.com/aszepieniec) tests altered claims in [STARK Anatomy](https://github.com/aszepieniec/stark-anatomy/blob/master/code/test_stark.py). Apply that testing habit to corrupted addresses and invalid amounts. No custom proofs here.
- [Thorkil Værge](https://github.com/Sword-Smith) pins [Neptune Core](https://github.com/Neptune-Crypto/neptune-core) and [TASM Lib](https://github.com/TritonVM/tasm-lib). The Core CLI source in neptune-core-cli/src/main.rs defines the three commands. The network and generation address modules define regtest and the nolgar prefix. The [desktop wallet](https://github.com/Neptune-Crypto/neptune-wallet-app) uses uppercase NPT address QR payloads in src/pages/addresses/index.tsx.
- [Cassandra Heart](https://github.com/CassOnMars) pins [Quorum Desktop](https://github.com/QuilibriumNetwork/quorum-desktop) and the [Quilibrium monorepo](https://github.com/QuilibriumNetwork/monorepo). Quorum's src/App.tsx scopes identity to the active context. In Trident the shared card carries only one request. This does not guarantee anonymity.
- [Filippo Valsorda and the age contributors](https://github.com/FiloSottile/age/blob/main/age.go) separate recipients from secret identities. Here the UI receives public addresses only. [Zcash wallet interfaces](https://github.com/zcash/librustzcash/blob/main/zcash_client_backend/src/data_api.rs) distinguish read and write capabilities and support chain rollback. A future receipt monitor should use a restricted wallet interface and handle reorgs.
- [NIP-002](https://github.com/Neptune-Crypto/nips/blob/master/NIP-002.md), reviewed blob a6b7b6b86d5923f2260dfee5594217ee21fe34cf, is accepted. It specifies the neptunecash scheme. The QR uses an uppercase alphanumeric prefix and address plus a byte-mode amount query to stay within capacity. This is a generator for a subset of the standard. Wallet interoperability remains to be tested.
- [Kazuhiko Arase's QR generator](https://github.com/kazuhikoarase/qrcode-generator) is included in qr.js with its MIT licence. Other projects were consulted as references. Attribution to team repositories does not imply individual authorship or endorsement.

## Pilot decision

Test with five small groups on regtest. Measure successful scans, amount errors, time to verified receipt and whether organisers request a second split. Prioritise reliable per-address receipt detection before adding rewards or mining. A request alone generates no chain activity.
