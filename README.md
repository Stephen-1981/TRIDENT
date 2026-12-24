# TRIDENT · Build the mobile experience for Neptune Cash

**[Try the demo](https://stephen-1981.github.io/TRIDENT/outputs/Trident-Voyage.html?v=0.3.7) · [Invite a friend](https://stephen-1981.github.io/TRIDENT/join/) · [Release notes](CHANGELOG.md) · [Whitepaper](WHITEPAPER.md) · [Pick a first contribution](CONTRIBUTING.md#pick-a-first-contribution) · [Roadmap](WHITEPAPER.md#8-delivery-roadmap)**

TRIDENT is an independent Lion’s Share Group project to bring **private payments, remote mining and portfolio management** into one mobile app. Our first engineering target is a native NPT payment between two independently recoverable test wallets. The recipient should know what arrived, which request it settles and how much they can spend.

**Private engineering checkpoint · 23 December 2026.** The [integrated Android pilot](docs/REGTEST.md) completed a two-node isolated payment and CI recovery. A separate verifier checked genuine component proofs offline. Private 0.4.3 adds explicit copy and paste for disposable backup tests and paste for offline recovery on a blank installation. Private 0.4.4 separates Create wallet, Restore wallet and returning access. See the [setup checklist](docs/MOBILE-PLAN.md#private-044-wallet-setup). Private 0.4.5 isolates developer pairing from the [everyday wallet flow](docs/MOBILE-PLAN.md#private-045--first-use-acceptance). Physical phone recovery, handset block verification and a non-mock network payment remain open. The public demo is unchanged.

**Start contributing** · [Device QA](device-qa/README.md) · [Next engineering milestones](docs/MOBILE-PLAN.md#active-engineering-milestones--private-pilot) · [Wallet and protocol plan](sync-lab/PRIVATE-BETA-PLAN.md) · [Contribution guide](CONTRIBUTING.md)

[Android Test 6 ZIP](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534/artifacts/17508593026) · [Build the Android offline demo](android/README.md) · [Wallet integration checks](docs/REGTEST.md)

The Test 6 archive requires GitHub sign-in and expires on 5 January 2027. The [build instructions](android/README.md#build) remain available. The browser demo works without a GitHub account.

<p align="center">
  <img width="29%" src="docs/android-running.png" alt="Mining simulation">
  <img width="29%" src="docs/android-ready.png" alt="Payout ready for collection">
  <img width="29%" src="docs/Golden-Shellback-invite.png" alt="Golden Shellback invitation with a QR code">
</p>

## Run it locally

```sh
git clone https://github.com/Stephen-1981/TRIDENT.git
cd TRIDENT
node build.cjs
node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs tests/mining.test.cjs
python3 -B device-qa/test_check.py
```

Open `outputs/Trident-Voyage.html` in your browser. No package install, node sync, GPU rental or wallet is needed. Tested with Node.js 24. The build runs the Voyage checks and generates the offline demo and seven interactive compasses. The Node suite runs 24 checks across offline access, legacy requests, receipt matching, mining estimates and the CLI probe. Python 3.10+ runs five synthetic device checks without an APK or handset.

| Start here | First useful change | How to prove it works |
|---|---|---|
| [Mobile · MOB-01](CONTRIBUTING.md#mob-01) | Test the simulated Home → Receive → Activity journey across restarts | Resume a pending request without duplicating it |
| [Neptune · NPT-01](CONTRIBUTING.md#npt-01) | Compare a wallet handoff with an embedded Rust integration | Document a reproducible create, restore and sync experiment on regtest |
| [Payments · PAY-01](CONTRIBUTING.md#pay-01) | Review the synthetic matcher and specify the native event adapter | Two equal requests, one confirmed payment, exactly one settled request |
| [Mining · GPU-01](CONTRIBUTING.md#gpu-01) | Model expiring quotes and spending caps | An offline phone or a second tap cannot start another paid session |
| [Accessibility · UX-01](CONTRIBUTING.md#ux-01) | Test the voyage at narrow widths and large text | A tester can finish without a drag gesture or compulsory animation |

## Pay · Send, Receive, Swap

**Receive** a simulated 2 NPT payment. Confirm it, then **Send** a portion to a demo recipient. Review the amount and remaining balance before confirming. **Swap** adjusts demo balances for NPT ↔ USDT or a separate wNPT → ETH exercise. All rates are fictional. No live provider is connected.

**Mine → Start mining demo** opens the live practice dashboard. **Share my voyage** previews the current demo milestone, including earned compass artwork and collection progress when available. Scan the QR code or [try the invitation](https://stephen-1981.github.io/TRIDENT/join/) to start a practice run. [See the Golden Shellback card](docs/Golden-Shellback-invite.png). Choose a social app or cancel. Sharing is optional.

**Mine** separates estimated work, confirmed payouts and lifetime collections. Mining runs again after the crossing. Use **Sell NPT directly** to negotiate a two-minute simulated offer with Triton. **Profile → Compass NFTs** lets you inspect, send, sell and buy back earned items. Apply an unused credit and compare the next rental quote. See [settlement and utility](WHITEPAPER.md#direct-offers-and-settlement).

The [receipt matcher](work/receipts.js) remains a developer test tool. The wallet UI contains no bill splitting or reconciliation workflow. See [regtest feasibility](docs/REGTEST.md).

## Install the mobile web demo

Open [TRIDENT](https://stephen-1981.github.io/TRIDENT/) in your phone browser. On Android, use Chrome’s menu and choose **Add to Home screen** or **Install app**. On iPhone, use Safari’s Share menu and **Add to Home Screen**. Options depend on the browser. Profile also shows installation guidance.

**Offline use.** Open the app online once and let the offline cache finish. The versioned app URL and the unversioned shortcut share the same cached page. Launch the installed shortcut or bookmark the [app page](https://stephen-1981.github.io/TRIDENT/outputs/Trident-Voyage.html) for offline access. The root and invitation redirects require a connection. External documentation and private regtest batches are outside the cache. Use **Save my progress** to remember a pending transfer, active mining timer or earned rank on this device. **Profile → Reset demo** clears the local journey. A mining timer continues to age while the app is closed and expires without inventing a reward.

**Current boundary** · v0.3.7 is an installable web prototype. The [offline Android package](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534) passed build checks and all four tab taps on an Android 15 emulator. Physical device testing remains open. The separate local connector can request regtest addresses. Live payment detection, signing, production recovery, exchange execution, paid rentals and NFT issuance remain unverified or unbuilt. Never enter a seed phrase or send money to the demo.

## Architecture at a glance

```mermaid
flowchart TD
    A["Voyage and Court"] --> B["Local demo state"]
    A --> C["Compass renderer"]
    A --> D["Pay"]
    D --> E["Simulated sends and receipts"]
    D --> F["Local swaps and offers"]
    E --> B
```

The [web app manifest](outputs/manifest.webmanifest) and [offline worker](outputs/sw.js) live next to the public demo. Serve over HTTPS or localhost for installation and caching. The [icon generator](work/icon.cjs) runs during the build. Bump the worker cache version when changing the offline file list.

The browser never calls a wallet node. The optional CLI flow generates a separate HTML file locally. Keep that file private. See the [connector guide](work/README.md), [proposed production architecture](WHITEPAPER.md#proposed-production-architecture) and [contribution workflow](CONTRIBUTING.md).

![A sailor facing Neptune at the equator](work/hero.jpg)

## Cross the Line

Imagine opening one app on your phone, creating a wallet and choosing how to receive your first Neptune Cash payment. A friend could send it. You could withdraw it from an exchange. Or you could rent a remote miner, watch it work and see exactly what the session cost.

**The first time native NPT arrives, you become a Shellback.** From then on, the question that matters is what you can do with it. Pay a friend. Track a mining payout as it unlocks. Swap when a suitable route is available. Share a milestone while keeping your financial life private.

TRIDENT is Lion’s Share Group’s independent proposal for a flagship consumer app on Neptune Cash. Our aim is to make private, post-quantum digital cash approachable for people who have never run a node, operated a miner or held their own keys.

> **Public prototype v0.3.7** · Try the journey without an account, installation or deposit. The browser demo simulates the wallet, mining and collectible ownership. Never enter a seed phrase or send funds to it. The native app and production services are proposed work.

## Why build this for Neptune?

A first payment teaches a new user what Neptune can do. A second payment tells us whether we built something worth keeping. TRIDENT gives both sides of that payment a reason to use the app.

- **For a newcomer**, one clear receive screen explains which network to choose and when money is spendable.
- **For a miner**, one session record connects remote hardware, the actual bill and wallet-confirmed payouts.
- **For a group or merchant**, each payment request can be reconciled separately, even when two people owe the same amount.
- **For the community**, a recognisable compass and a voluntary share card give people a way to introduce Neptune without displaying their holdings.

Our proposed measure of adoption is how many first-time recipients return to make or request another genuine payment within 30 days. We’ll test that through voluntary pilots.

## One app, four destinations

| On your phone | What the full product should do | What you can try today |
|---|---|---|
| **Home** | Create or restore a wallet. Receive native NPT. See spendable, pending and time-locked funds, performance and upcoming unlocks. | Create a demo wallet and compare transfer, withdrawal and mining outcomes. |
| **Pay** | Send and receive native NPT. Swap through verified routes. | Review a transfer, swap practice balances or try a private sale. |
| **Mine** | Compare permitted GPU rentals, set a maximum spend, monitor work and reconcile payouts. | Run the simulator. Try both a confirmed reward and a session that earns zero. |
| **Profile** | Manage recovery, privacy, notifications, Neptune’s Court, the collection and optional benefits. | Meet the guides, complete checks, inspect the compasses and export a rank card. |

The mobile bottom bar now opens **Home, Pay, Mine and Profile**. Pay shows Send, Receive and Swap. Mine offers a simulated first payout or repeat rentals and direct offers after the crossing. Profile includes the Court, saved progress and the compass collection.

### Try the two journeys

1. **Receive from a friend.** [Start your voyage](https://stephen-1981.github.io/TRIDENT/), choose a wallet transfer and confirm the simulated receipt. Complete three Court checks to reveal the Golden Shellback compass. Share the rank card or keep it private.
2. **Explore mining.** Start a fresh, unsaved session and choose mining. Compare the six-hour example cost with the result. Try ending with zero rewards. Then simulate a payout, tap **Collect to my wallet** and compare the available amount with the locked portion.

## The Kingdom of Neptune

In the naval Crossing the Line tradition, a sailor’s first equator crossing is a rite of passage. TRIDENT brings that sense of belonging to a first payment. You can skip the story and still use the financial tools.

| Rank | How to earn it |
|---|---|
| **Pollywog** | Begin a voyage. Explore without spending. |
| **Shellback** | Receive any positive, confirmed native NPT payment from a legitimate source. A gift, payment, exchange withdrawal or mining payout counts. |
| **Golden Shellback** | Protect a recovery phrase in a learning exercise, recognise native NPT and choose a private way to share. |

**Gold is achievable in the first 30 days, even on day one.** No purchase, balance threshold, daily streak, referral or mining rental is required. There is no expiry. Pending transfers, change and Base wNPT do not count as a native receipt.

### Try contextual help on mobile

Select the faster GPU in **Mine** and tap **?**. Davy Jones shows the six-hour cost if the miner earns nothing. Change the GPU and compare. Open **Profile → Neptune’s Court** to browse all six questions and the story behind the ranks.

| Guide | Where they help |
|---|---|
| Royal Bears | First steps, wallet setup and optional challenges |
| Royal Doctor | Practise spotting a recovery phrase scam |
| Davy Jones | Hourly cost and six-hour exposure with no payout |
| Neptune | Crossing the Line and the Golden Shellback ceremony |
| Queen Amphitrite | Available, pending and locked NPT |
| Triton | Sending, receiving and choosing the correct network |
| Proteus | Private sharing and protection against accidental disclosure |

### Seven compasses, one crossing

![Series 01 showing the seven TRIDENT compass finishes, stones and maritime engravings](docs/Trident-Series-01.png)

The reverse of each compass carries **00° 00′ latitude · 180° 00′ longitude**, the ceremonial meeting of the equator and the 180th meridian. No GPS location is collected. Open **Compass collection** in the demo to spin and flip all seven editions.

**The achievement stays with the sailor. The collectible can change hands.** The proposed native Neptune NFT carries eligible unused benefits to its new owner. A buyer cannot acquire someone else’s earned rank or redeem a spent discount twice. The current collection is interactive artwork with simulated transfers. We will wait for verified native Neptune support. There is no substitute mint on Base.

## Mining, markets and privacy

A rolling counter should tell you what the hardware is doing. Only the wallet can tell you what arrived. A paid session could end with zero rewards. Before booking, the proposed app will show the hourly rate, full spending limit, fees, cancellation terms and payout destination. The phone manages the remote machine. It never gives the provider wallet keys.

SafeTrade is a candidate external NPT trading route. Wrapped NPT on Base requires a separate network label, balance and risk explanation. TRIDENT will show a swap only where the route, costs and settlement can be verified. No provider partnership, live exchange integration or backing guarantee is implied.

The Golden Shellback card contains the artwork, demo rank and a common project link. The separate portfolio card can include sample profit or loss by choice. No wallet address, balance or payment history is needed to tell someone you crossed the Line.

## From prototype to release

| Version | Deliverable | Test that matters |
|---|---|---|
| **0.2.8** | Browser experience and compass ceremony | Can a first-time visitor explain their balance and share safely? |
| **0.3.7 · Live web demo** | Android Test 6, simulated payments and mining, collectible offers and QR invitations. Physical phone testing pending | Can it resume on two physical phones without duplicate activity? |
| **0.4–0.5** | Wallet feasibility and two-device test payments | Can a restored wallet identify one payment out of two equal requests? |
| **0.6–0.7** | Funding safeguards and remote rental trials | Can it block a wrong network, stale quote or duplicate booking? |
| **0.8** | Closed beta and independent review | Can volunteer pairs repeat a payment without help? |
| **1.0** | Release decision by market | Have recovery, security, support and store requirements passed? |

These are proposed milestones. Paid mining, swaps, merchant services and native NFTs each have independent launch criteria. A delay in one should leave the wallet usable.

## Where we need collaborators

- **Neptune engineers** — review the wallet assumptions, supported interfaces, mobile proving requirements and test-payment plan.
- **Mining operators** — demonstrate an expressly permitted Neptune workload, verifiable payouts, reliable cancellation and an enforceable cost ceiling.
- **Community testers** — try the demo with someone new to Neptune. Tell us which step needed an explanation. Never publish wallet details, recovery information or private payment requests.

[Full product and engineering whitepaper](WHITEPAPER.md) · [Mobile product plan](docs/MOBILE-PLAN.md) · [Asset and provider checks](docs/ASSET-ROUTES.md) · [Developer guide](work/README.md)

## Development

| Source | What to change here |
|---|---|
| [build.cjs](build.cjs) | Generate the offline demo from source |
| [work/voyage.html](work/voyage.html) | Onboarding, mining simulation, ranks, Court, ceremony and social cards |
| [work/market.js](work/market.js) | Simulated swaps, private offers, rental credits, mining payouts and milestone cards |
| [Android build](android/README.md) | Offline APK, system navigation and sharing checks |
| [Offline tests](tests/offline.test.cjs) | Public demo caching and private request exclusions |
| [work/compass.js](work/compass.js) and [work/editions.cjs](work/editions.cjs) | Canvas rendering, finishes, engravings and preview metadata |
| [work/receipts.js](work/receipts.js) and [work/receipts.test.cjs](work/receipts.test.cjs) | Synthetic output matching, replay, locking, reversals and local probe tests |
| [work/probe.cjs](work/probe.cjs) | Read-only CLI feasibility check for a dedicated regtest node |
| [work/core.js](work/core.js) and [work/template.html](work/template.html) | Split arithmetic, address validation and payment request UI |
| [work/connect.cjs](work/connect.cjs) | Optional local regtest integration |
| [work/verify.cjs](work/verify.cjs) and [work/test.cjs](work/test.cjs) | Voyage regression checks and legacy request tests |
| [work/qr.js](work/qr.js) | QR generator with its MIT licence |

The [standalone Voyage build](outputs/Trident-Voyage.html) can also be downloaded for offline testing. The public site points to the committed Voyage build. Include updated public demo output when changing the interface. Review every generated file before committing. Never commit a regtest batch, wallet data or credentials.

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
