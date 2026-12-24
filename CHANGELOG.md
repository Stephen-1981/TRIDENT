# TRIDENT release notes

[Try the demo](https://stephen-1981.github.io/TRIDENT/) · [Mobile roadmap](docs/MOBILE-PLAN.md) · [How to contribute](CONTRIBUTING.md)

## Unreleased · 0.4.5 private wallet navigation · 24 December 2026

- Explicit creation confirmation, separate Receive and backup pages and a return to wallet control.
- Optional developer pairing explains the Android file picker. No pairing file is required to back up a wallet.
- Hide unavailable test payments. Keep screenshot protection and the approved v0.3.7 public shell.
- Separate test installation. Previous private app data stays in the previous build.

## Unreleased · 0.4.4 private Android setup · 23 December 2026

- Fresh installations offer **Create wallet** and **Restore wallet**. Returning users see **Open wallet**. Setup hides technical panels until the wallet opens.
- A backup shortcut leads to the existing protected test-word flow. Restore still requires the original full test address and all 18 words.
- Separate app ID for side-by-side tests. No migration or public APK. Public Voyage stays at v0.3.7.

## Unreleased · 0.4.3 private test clipboard · 23 December 2026

- Disposable test words can be copied after explicit reveal and pasted into backup verification or offline restoration. Manual entry stays available.
- The clipboard item is marked sensitive. TRIDENT attempts to clear its own item after paste or 60 seconds with focus, or on return to the app. Keyboard histories and other devices can retain copies. Never use a real recovery phrase.
- Separate installation ID `org.lionshare.trident.walletpilot043` preserves existing test vaults.

## Unreleased · 0.4.2 native test recovery · 23 December 2026

- Private installation uses `org.lionshare.trident.walletpilot042` (version code 42). The old pilot remains separate. Keep any existing test data intact. The test build uses an ephemeral signing identity and disposable regtest wallets only.

- [Android run 51310956910](https://github.com/Stephen-1981/TRIDENT/actions/runs/51310956910) passed all 12 phases including the native recovery form in a second emulator sandbox and isolated payment. All 29 local regression checks passed before the CI driver adjustments.
- Added [offline restoration](docs/REGTEST.md) before first wallet creation in the private Android source. The original disposable address anchors recovery. Opening and restoring are mutually exclusive while the form is active.
- Added cancellation, interrupted state, focus loss, wrong phrase, protected read-back and reopen checks. Existing vaults stay intact. Physical devices, balance rescan and live settlement remain open. No new APK distributed.

## Unreleased · 0.4.1 engineering checkpoint · 23 December 2026

- [Verification record](docs/REGTEST.md) · 12/12 Android emulator phases, genuine offline proof admission and 29 regression checks passed. Physical device and live test-network acceptance remain pending.
- Reconciled the [12-phase baseline](docs/REGTEST.md) and [verified APK identity](device-qa/README.md). The public v0.3.7 Voyage and its generated Android shell remain unchanged.
- The private pilot source removes app-provided recovery copy and paste, clears private text on focus loss and requires renewed consent. The cross-package fixture runs only under test instrumentation. Real keyboard behaviour still needs device testing.
- Added full typed wallet projection comparison to the standalone strict proof verifier, with a changed proof-leaf control. The verifier runs offline.
- Added a local APK checker, optional read-only USB evidence collection and [hardware test matrix](device-qa/README.md). No handset results are inferred from synthetic tests.

## Web maintenance · 22 December 2026

- Fixed offline reload of the versioned demo page reached from shared invitations. Open the app online once to install the updated worker. The short invitation redirect still needs a connection.
- Added two offline regression tests. All 19 Node tests and Voyage assertions passed locally. The demo HTML and Android Test 6 package are unchanged.

## 0.3.7 · 22 December 2026

[Android Test 6 ZIP](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534/artifacts/17508593026) · [Checks](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534) · [Sample card](docs/Golden-Shellback-invite.png)

- Android 15 emulator passed all four tab taps, decoded the public invitation from the rendered card and opened the system chooser without posting. Physical phone testing remains open.
- APK SHA-256 `b3f3a4346fd7a41cffdaadeb60b50db6fcf4b62881a167ee3b51418dc39d938c`.

- Share my voyage now celebrates the current demo milestone and shows compass progress after earning a badge. The ceremony uses the same share preview.
- The QR and invitation link lead to a one-tap demo start. The generic URL has no account or referral identifier. An existing saved session takes priority.
- Local build assertions cover milestone selection, achievements after transfer and new versus returning visitors. All 17 Node tests passed.

## 0.3.6 · 22 December 2026

[Android Test 5 archive](https://github.com/Stephen-1981/TRIDENT/actions/runs/50963541901/artifacts/17506474465) · [Build](https://github.com/Stephen-1981/TRIDENT/actions/runs/50963541901) · [Emulator screenshots](https://github.com/Stephen-1981/TRIDENT/actions/runs/50963541901/artifacts/17507184352)

- APK SHA-256 `d8fd9d9fe8cec0a90b29f0eb2b4c43ce7c5ccd93c7b105706b4f86214b7e0b45`.
- Android 15 passed tab navigation and opened the share sheet with the image, caption and URL. No post was sent. The emulator needed a second tap on the preview trigger. Check first-tap behaviour and cancellation on physical devices.

- Added the supplied Neptune token logo, an instrument dial, rolling estimate, speed, time left, rental cap and collected total. The estimated counter is fictional.
- Share my voyage previews a milestone image and the demo URL. Sharing never changes rewards. A supported browser can share the image or save it. Android Test 5 uses the system chooser with temporary read access to the public card.
- Browser inspection at 360 px, Voyage assertions and 17 Node tests passed. Test 5 installs separately from earlier builds.

## 0.3.5 · 22 December 2026

- Mine shows a rolling estimate, work speed, guesses, remaining time and cumulative payout totals. A simulated payout stays separate until **Collect to my wallet**.
- Added state checks for duplicate taps, restoring a saved uncollected payout, first-receipt locks, repeat sessions and zero outcomes. Voyage checks and the 17 Node tests passed. The mobile browser layout was inspected at 360 px.
- Android Test 4 installs separately. It does not import earlier test wallets.

## 0.3.4 · 22 December 2026

- Pay → Swap now lets you review and confirm simulated conversions. ETH uses a separate practice balance of wrapped NPT.
- Mine again after earning Shellback. Choose a simulated 1 NPT service payout or zero. The first reward example still locks half of 2 NPT.
- Mine or Swap → Sell NPT directly. Review a two-minute offer, then simulate acceptance or decline.
- Home after crossing and Profile feature Compass NFTs. Transfer, sell or buy back earned items and apply a one-use GPU credit. All ownership and perks are simulated.
- Build assertions cover expiry, double submission, overdrafts, repeat mining, transfers, perk use and restoration. All 17 Node tests passed. Android Test 3 uses separate storage.

## Android 0.3.3-demo.2 · 22 December 2026

- Fixed the WebView layout that allowed Android system controls to cover the tab labels. A native frame now sizes the page within the available screen area.
- Install **TRIDENT Test 2** alongside demo 1. The two apps have independent progress. The browser demo is unchanged.
- [Download Test 2](https://github.com/Stephen-1981/TRIDENT/actions/runs/50959693798/artifacts/17505986184) · [Screenshots](https://github.com/Stephen-1981/TRIDENT/actions/runs/50959693798/artifacts/17506316668) · [Verified build](https://github.com/Stephen-1981/TRIDENT/actions/runs/50959693798). All four label taps passed on Android 15 at 720 × 1536 with three-button navigation enabled. The 136 px tab row ended above the 96 px system bar. All 17 Node tests passed. Physical confirmation is pending.
- APK SHA-256 `22bcdcd1556c1a70fc7ee1c721e42a28b782a5afb284c2a99c5067bb9361a97c`.

## Android 0.3.3-demo.1 · 22 December 2026

- Added the [offline Android demo build](android/README.md) for device testing. It packages the 0.3.3 simulation, disables network access and previews cards locally. No wallet or signing keys are included.
- Voyage assertions and 17 Node tests passed locally. [Test archive](https://github.com/Stephen-1981/TRIDENT/actions/runs/50957642775/artifacts/17503419569) available until 5 January 2027. APK SHA-256 `ff550b79a04a33093af3b44f6585f543b64d57002c8793a50ea0fb924603d048`. The [Android build](https://github.com/Stephen-1981/TRIDENT/actions/runs/50957642775) compiled and verified the APK signature and permission list. A desktop browser check at 360 px exercised the mining quote and rank preview. Physical phone checks remain open.

## 0.3.3 · 21 December 2026

[Implementation on GitHub](https://github.com/Stephen-1981/TRIDENT/commit/697ee627dfe19b094a35e66e50e0824f1ba3dbd2)

### Neptune’s Court

The repeated portrait grids took up space on small screens. The daily tip could miss the task in front of the user. The **?** button now opens help for the current screen. **Profile → Neptune’s Court** lists all six questions and the story behind the ranks.

| Try it | Expected result |
|---|---|
| In Mine, switch between Single GPU and Faster GPU and tap **?** each time | Davy Jones shows the six-hour cost with zero payout. The examples cost $1.20 and $2.10 respectively. Actual charge is $0.00. |
| In Pay, preview a swap to ETH and tap **?** | Triton explains the Base route and gas. The preview cannot execute a trade. |
| Hide balances and open Queen Amphitrite’s guide | The guide keeps amounts hidden. |
| Confirm a first simulated native receipt and open Profile | Expand Golden Shellback to practise three safety checks. Badges expand separately. |

### Verification

The build passed its Voyage assertions and all 17 Node tests passed. Narrow browser layouts were inspected at 320 and 360 CSS pixels. GitHub Pages deployed successfully. Physical phone tests remain open.

### Scope carried forward from 0.3.2

Pay has three actions, **Send**, **Receive** and **Swap**. Transfers are simulated. Swap routes are previews. The older Split Pay experiment remains separate developer tooling. The web demo supports optional saved progress and offline caching. No funds, rental orders or NFTs move through the demo.
