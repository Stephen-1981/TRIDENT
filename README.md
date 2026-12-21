# TRIDENT • Neptune Cash

**[Try the mobile demo](https://stephen-1981.github.io/TRIDENT/) · [Read the whitepaper](WHITEPAPER.md) · [Release roadmap](WHITEPAPER.md#8-delivery-roadmap)**

An independent Lion’s Share Group prototype for exploring Neptune Cash. Receive simulated NPT, split a payment, try remote mining and earn your place in Neptune’s Court.

[Mobile product plan](docs/MOBILE-PLAN.md) · [Asset and partner checks](docs/ASSET-ROUTES.md)

**Offline version.** Download the [Voyage demo](outputs/Trident-Voyage.html) using GitHub’s Download raw file button and open it in a browser. It runs offline. You can also open [Split Pay](outputs/Trident.html) separately.

## Voyage • v0.2.8

Cross the Line with Neptune and six illustrated guides. Choose a portrait to explore mining costs, wallet safety, payment requests or sharing controls. The standalone build embeds both original illustrations from `work/hero.jpg` and `work/court.jpg`.

Create a demo wallet and try a transfer, SafeTrade withdrawal or simulated mining. Your first confirmed native NPT receipt earns Shellback regardless of source. Pending payments and Base wNPT do not qualify. Complete three Court checks to unlock Golden Shellback. The first 30 days are a goal without a deadline. Golden Shellback is the final rank. Collect six private badges, including three optional challenges after Gold. Save demo progress locally if desired. The social card leaves financial figures out unless you opt in.

All prices, mining activity, rewards and balances are simulated. No keys are generated, no GPU is booked and no funds are sent. Refreshing resets unsaved progress.

**New in this build.** Pass the third Court check to see the Golden Shellback ceremony. Replay it from Voyage. Share a rank-only card through the device share sheet where supported, or download the PNG. No wallet information is included.

## Compass NFTs • artwork preview

Each compass features an enamel dial, raised rose, fluted bezel and a reverse engraved with the equator and date line coordinates. Animation respects reduced motion. Open **Compass NFTs** on the first screen. Drag to spin, flip to read the coordinates and browse the seven editions. Earn a badge to simulate transferring it between two fictitious holders and redeeming a sample discount. No live token, wallet connection or active reward programme. Native Neptune issuance is pending.

Run `node build.cjs` to generate the individual interactive editions and draft metadata under `outputs/compasses/`. [Ownership and launch criteria](docs/MOBILE-PLAN.md#compass-collection--series-01).

## Development

Use Node.js 22 or 24 from the repository root. No package install is needed.

```sh
node work/test.cjs
node work/verify.cjs
```

The first command tests Split Pay. The second exercises Voyage in a simulated DOM and builds the combined HTML using the standalone Split Pay demo. To rebuild both after a source change, run `node build.cjs` first.

- [Voyage source](work/voyage.html) contains the onboarding, mining simulation, court and social card.
- [Split Pay guide](work/README.md) includes the regtest connector instructions, limitations and source references. Run its commands inside `work/`.
- [QR generator](work/qr.js) includes its MIT licence.

The optional Neptune connector is restricted to regtest. Live node operation and wallet scanning remain unverified. Keep generated request batches private. Never commit wallet data, credentials or rental keys.

## Series 01 artwork

Metal and gemstone names describe the artwork. The previews carry no physical assets.

| Edition | Metal | Gemstone | Engraving |
|---|---|---|---|
| Safe Harbour | Sterling silver | Emerald | Anchor |
| True North | Platinum | Aquamarine | Polaris |
| Silent Running | Black rhodium | Amethyst | Whale flukes |
| Fair Shares | Rose gold | Ruby | Merchant scales |
| Tide Watch | Palladium | Sapphire | Breaking wave |
| Steady Helm | Champagne gold | Citrine | Ship’s wheel |
| Golden Shellback | 24k gold | Diamond | Royal trident |
