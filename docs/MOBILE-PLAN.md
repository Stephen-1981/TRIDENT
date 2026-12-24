# TRIDENT | Mobile product plan

**Working draft 0.8 · 23 December 2026 · Lion’s Share Group**

**Cross the Line.** Give someone new to Neptune Cash a way to receive private digital cash, see what they can spend and make their first payment from a phone. Let them explore mining without committing money.

**Starting position.** [v0.3.7](../CHANGELOG.md) is an installable mobile web prototype. Pay has three actions, Send, Receive and Swap. Transfers, repeat mining runs, swaps and two-wallet offers are simulations. The [offline Android demo](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534) compiled and passed package verification. It requires physical phone testing. No production signing, exchange access, paid compute or app store build.

**Proposed first audience.** Existing NPT community members willing to test with a second person, including someone who has never used Neptune. The first useful action should work without an exchange account, a GPU or knowledge of naval tradition.

[Whitepaper](../WHITEPAPER.md) · [Public prototype](https://stephen-1981.github.io/TRIDENT/)

## Active engineering milestones · private pilot

Keep v0.3.7 as the design baseline. Work on the [integrated pilot](../sync-lab/PRIVATE-BETA-PLAN.md) with [evidence by environment](REGTEST.md). No public wallet release is authorised.

| Order | Owner | Exit criterion |
|---|---|---|
| 1 · Physical baseline | Android and QA | [Owner smoke test](../device-qa/README.md) on an S25, mid-range 4–6 GB ARM64 device and verified 16 KiB runtime. Separate device results from emulator results. |
| 2 · Owner recovery | Wallet and security | Test the [offline recovery flow](REGTEST.md) across two physical devices with explicit consent. Reject incorrect input and occupied or partial state before writing. Recover the same address, rescan and survive restart. Verify fresh device authentication, cancellation, key invalidation and interruptions. |
| 3 · Independent chain checks | Protocol and mobile | Verify full blocks on the phone from the pinned genesis, consensus rules, ancestry, accumulated work and exact wallet projection. Reject malformed, stale and conflicting data. Test a heavier valid fork with atomic rollback, rescan and pending payment reconciliation. |
| 4 · Genuine test network | Protocol and QA | Establish a current non-mock test network with independent peers and disposable test funds. Require genuine proof verification, mempool admission, inclusion and independent recipient confirmation through restart and recovery. |
| 5 · Wider pilot | Product and security | Profile proof latency, peak memory, heat and cancellation. Review native custody, permissions, privacy, release signing and recovery independently. Require separate release approval. |

**Parallel product work** stays isolated. A confirmed native receipt can trigger Shellback once. Test reversal, replay and duplicate sources before connecting rewards. The mining counter must distinguish work from confirmed payouts. Keep Pay limited to Send, Receive and Swap. Portfolio sharing stays opt-in. Native collectible ownership and transfer of holder perks require separate chain evidence. Earned rank stays with the original sailor.

## Product decisions

| Decision | Working choice pending feedback | Why it matters |
|---|---|---|
| First success | Receive a native test payment | Tests the wallet foundation shared by mining and payments |
| Platform | Android closed pilot, then iOS | Lets us test one native integration before paying for a second release path |
| Shellback milestone · agreed | First confirmed positive receipt of native NPT from any legitimate source | Wallet transfers, gifts, merchant payments, exchange withdrawals and mining payouts qualify equally. No minimum beyond a positive amount. |
| Business model | Free core wallet. Evaluate disclosed rental commission later | No speculative token, paid rank or forced rental |
| Delivery | No paid services or real funds in the initial build | Any spending, partner outreach or production release is a separate decision |

**Receipt rule.** Use wallet-confirmed incoming native NPT, independent of sender identity. No exchange purchase alone, pending payment, change output, duplicate event or Base wNPT counts. Keep demo and test ranks separate from real activity. Recompute eligibility after chain reversals.

## Golden Shellback and repeat use

**Agreed goal.** Every active Shellback should be able to reach Golden Shellback within the first 30 days. Unlock immediately on completion. No deadline, streak, minimum balance, further payment, mining, invitation or public post. The badge has no cash value.

**Current prototype.** After the first simulated receipt, complete three retryable Court checks. Royal Doctor covers recovery phrase safety, Triton covers native NPT versus Base wNPT and Proteus covers sharing a rank without financial details. These are learning checks, not verification of a real wallet backup. Show progress, allow optional local saving and offer deletion. Daily guidance rotates independently of visits. Demo progress cannot confer real wallet privileges.

**Rank ceiling agreed.** Pollywog → Shellback → Golden Shellback. Further achievements stay in the personal log. The corresponding NFT is intended to be transferable. [Naval tradition](https://www.history.navy.mil/content/history/nhhc/news-and-events/news/2021/nhm-101221.html) associates Golden Shellback with the equator and International Date Line. The checks and badges are TRIDENT adaptations.

| Milestone | Badge | Requirement |
|---|---|---|
| Court check | Safe Harbour | Protect the recovery phrase |
| Court check | True North | Identify native NPT |
| Court check | Silent Running | Choose private sharing |
| Optional after Gold | Fair Shares | Identify spendable NPT |
| Optional after Gold | Tide Watch | Identify available funds |
| Optional after Gold | Steady Helm | Calculate a rental cost |

Collect in any order after Gold. No fees, time limit, public ledger, real transactions or purchases. Opt-in storage remembers progress on this device. Badge information stays off shared cards.

## Compass collection • Series 01

**Decision.** Native Neptune only. Wait for supported minting and transfer. No Base, wrapped token or external wallet workaround. Six badge editions plus the Golden Shellback compass. The artwork marks 0° latitude and 180° longitude, the equator and date line crossing. A coordinate denotes the ceremony, never a user's GPS location.

**Ownership.** A wallet keeps its earned rank and learning progress. A holder may trade a collectible without selling the underlying achievement. The NFT holder is eligible for future unredeemed rewards, bonuses and discounts. No payments, financial value or commercial benefits are promised. A previous owner cannot use a sold token. A buyer cannot repeat an already used benefit. Acquiring a badge never certifies the buyer completed a safety check.

**Prototype.** The transfer and one-use discount controls simulate both sides in one browser. Storage can be reset or edited, so never rely on it for eligibility, ownership or redemption. JSON files use local artwork links for review. These files do not define a Neptune standard.

**Release gates.** Confirm native issuance, unique asset identity, wallet display, current ownership verification and trading support with maintainers. Require explicit opt-in before minting. Review privacy before attaching wallet-linked metadata. Verify eligibility independently from the demo. Prevent duplicate issuance using a stable entitlement, with no wallet or activity data in public artwork. Confirm ownership at redemption and record usage atomically per asset and campaign. Handle concurrent transfers, chain reversals, duplicate requests and recovery. Establish partner terms and review the implementation independently before real benefits. Run two-wallet test-network mint, sale, transfer, redemption and replay tests before mainnet.

**Habit design.** Adapted from Nir Eyal’s [Hooked Model](https://www.nirandfar.com/download/hooked-workbook.pdf).

| Phase | Implemented in the demo | Mobile pilot |
|---|---|---|
| Trigger | First receipt unlocks optional checks in Profile. Home offers a shortcut. | User-initiated receipt review. Offer optional discreet notifications only after consent. |
| Action | Answer one short question or revisit a guide. | Try one useful task such as reviewing locked funds or previewing a request. |
| Variable reward | Help follows the current task, selected miner and wallet state. Badge requirements stay predictable. | Vary advice by relevant wallet state, never randomise monetary rewards. |
| Investment | Save progress on this device and resume. | Let users choose a favourite shortcut and privacy settings. Keep the data local. |

**Growth experiment.** Offer the milestone card after completion. No automatic posting, referral payout or forced contact access. Test whether a recipient understands how to try the demo using a generic project link to the [public demo](https://stephen-1981.github.io/TRIDENT/). Never embed wallet identifiers. No external tracking added.

**Pilot measures.** Of testers who reach Shellback, record how many complete the checks within 30 days, how many return for a useful task on days 7 and 30, and where people stop. Use voluntary feedback. Proposed target is at least 8 of 10 completing without assistance. A one-session completion is valid. Track repeat use separately.

## Phone experience

Use one primary action per screen. Design at 360 × 800 first, then check 320, 390 and 430 px widths, large text, screen readers, offline recovery and one-handed use. Respect system insets, target at least 48 dp on Android and 44 pt on iOS. No essential action should depend on a swipe, colour or motion.

| Screen | Primary action | Behaviour |
|---|---|---|
| Welcome | Start your voyage | Neptune artwork, one sentence and a visible demo choice. Existing users can restore. Keep the ceremony in an optional story. |
| Wallet setup | Protect my wallet | Explain who controls funds. Use the reviewed wallet recovery method. Confirm backup before mainnet deposits. No seed in logs or analytics. Clipboard controls are limited to the disposable test pilot. |
| Home | Receive NPT | Spendable amount first. Separate locked and pending figures. Show sync age, privacy toggle and the next action. Collapse the hero after onboarding. |
| Receive | Show QR or copy address | Display asset and network above the QR. Offer a fresh address. Provide a text fallback and a separate SafeTrade guide. |
| Activity | Check receipt | Show the origin of the status and distinguish waiting, detected, confirmed, locked, failed and reversed. Never show success from a timer. |
| Pay | Review payment | Scan or paste. Show amount, destination, fee, total and remaining spendable balance. Keep Send, Receive and Swap as the only Pay actions. Provide a review step before authorisation. |
| Mine | Try a free simulation | Show work rate, runtime and cost separately from earned NPT. Explain that a run can cost money and earn zero. Keep real rentals disabled until tested. |
| Profile | View rank | Optional Court guidance, wallet security, recovery and a preview of the share card. Show the rank and earned progress by default. No address, balances, identifying metadata or automatic posting. |

**Navigation.** Home, Pay, Mine, Profile on the bottom bar. Keep Receive visible on Home. Use a 44 px help button for the current task. Keep the directory in Profile and collapse checks and badges until requested. Royal Bears explain first steps, Royal Doctor handles wallet safety, Davy Jones explains rental costs, Amphitrite explains locked rewards, Triton helps with requests and Proteus previews sharing. Neptune appears at the crossing. Let people skip the story entirely.

**First-run copy**

> **Cross the Line.**  
> Receive Neptune Cash, see what’s yours to spend and explore mining at your own pace.
>
> **Start your voyage** · Restore wallet · Try the demo

The isolated Linux regtest lab has now verified two-wallet payment and funded seed-only recovery. See [native evidence](REGTEST.md) and the new [Android native compatibility gate](../mobile-native/README.md) before selecting a wallet stack. The existing APK tests interface behaviour only. The separate x86_64 Android probe has now executed the pinned official wallet crate offline in the emulator. The next separate Wallet Lab APK tests native JNI compatibility without real accounts, funds or networking; ARM64 build and physical phone execution are different milestones.

## Payout acceptance checks

Check the running meter and one-tap wallet transfer at 360 px. Preview a public card before and after crossing. Verify the live guess snapshot, payout milestone, Shellback and Golden Shellback designs. Decode the QR on an exported or forwarded card. A new visitor should reach the simulator in one tap while a saved session should resume unchanged. Cancel sharing without losing progress. Test the Android share sheet and browser download fallback.

Mine → Start mining demo → Simulate confirmed payout → Collect to my wallet. Verify the estimate never changes available funds. Restart with a saved uncollected payout. Collect twice and check a single receipt. Repeat after crossing and verify no repeated ceremony. A zero-result run leaves collected totals unchanged. Compare [production requirements](../WHITEPAPER.md#one-tap-to-collect).

## Trading and collectibles

- Pay → Swap. Use a fictional quote. Confirm one balance change. Keep wNPT separate from native funds.
- Mine → Sell NPT directly. Permit only spendable funds. Test expiry, rejection, repeated taps and cancellation. A second mining session must preserve the rank.
- Profile → Compass NFTs. Send or sell an earned item and inspect the benefit before buying it back. A used discount stays spent.
- Before any live implementation follow the [settlement tests](../WHITEPAPER.md#direct-offers-and-settlement) and [venue review](ASSET-ROUTES.md#trustotc-review).

## Build sequence

Use exit tests to decide when to advance. These are proposed milestones, with no promised release dates.

| Milestone | Deliverable | Evidence needed to move on |
|---|---|---|
| **0.3 · Mobile shell** | Installable Android demo with the four tabs, a simulated receipt and accessible Court guides | Test on two physical phones, including a lower-spec device. No horizontal scrolling. App resumes without duplicating events. Demo balances never appear as real. |
| **0.4 · Wallet feasibility** | Evaluate [existing mobile wallet](https://github.com/zeokin/npt-mobile-wallet) and [Neptune Core](https://github.com/Neptune-Crypto/neptune-core). Compare an external wallet handoff with an embedded Rust/Tauri integration. | Check licences and dependency versions. Demonstrate create, restore and sync on regtest. Record initial sync time, memory, battery use, proving requirements and what leaves the device. If embedded support fails, ship a clearly labelled companion pilot. |
| **0.5 · Payment round trip** | Two independent regtest wallets, [NIP-002](https://github.com/Neptune-Crypto/nips/blob/master/NIP-002.md) request, legacy QR fallback and receipt matching | Verify two equal payments to different addresses, locking, chain reorganisation, interrupted sync, offline resumption, duplicate scans and restoration on a second device. No mainnet. |
| **0.6 · Funding** | Native NPT receive instructions, SafeTrade route guidance, Base warnings | Pass every wrong-network test. Record live service checks and unsupported territories. Gate all exchange actions independently. |
| **0.7 · Remote mining** | Read-only provider quotes first, then a mock rental lifecycle | Show maximum cost, expiry and cancellation. Test stale quotes, double taps, provider outage, zero rewards and payout mismatch. No spend without approval. |
| **0.8 · Private beta** | Small opt-in trial, privacy-safe support and recovery drills | Meet the pilot targets. Obtain independent wallet security review and resolve blocking findings before real funds. |
| **1.0 · Release decision** | Market-by-market store submission and support plan | Confirm publisher eligibility, privacy disclosures, incident response, rollback, release signing and independent review. Ship only the features that passed. |

**Engineering boundary.** Keep demo, regtest and future mainnet wallets in separate storage and builds. Keep signing on the user device. Rental hosts receive only the public information they require. No vendor credentials in the app bundle. Use integer native units with the official amount parser. Preserve the existing demo’s six-decimal display limit only as a UI choice. Avoid treating a stored balance as current when sync is behind.

## Current engineering backlog

| ID | Lead role | Work and acceptance |
|---|---|---|
| MOB-01 | Product / design | Check Welcome → Home → Receive → Activity across restarts. Let the user finish with or without reading the story. |
| MOB-02 | Mobile engineering | Test the existing [Android package](../android/README.md) on two phones. Check keyboard and navigation insets, first-tap sharing, resume and reset. |
| NPT-01 | Wallet engineering | Record supported wallet interfaces, licensing, regtest availability, key recovery, local storage and proof requirements. Produce a go/no-go note. |
| NPT-02 | QA | Repeat the two-wallet lifecycle on physical phones. Record height, payment status and recovery outcome. Keep identifiers, addresses and recovery data out of the repo. |
| UX-01 | User research | Observe five pairs using test funds. Record where they hesitate and fix the most common blocker before recruiting more testers. |

## Pilot scorecard

Start with ten testers. These are directional targets for a small trial. Measure through opt-in observation, not wallet surveillance.

- At least 8 of 10 reach a valid receive screen in two minutes without assistance. Record sync time separately.
- At least 4 of 5 pairs complete a verified payment with no moderator intervention. Record confirmation time separately.
- Every wrong-network test is blocked before signing. Every scripted backup restores the expected regtest funds.
- At least 8 of 10 can explain the difference between spendable and locked rewards, and why a paid rental might earn nothing.
- Ask each pair to repeat the task within seven days. Count repeats and reasons for dropping out. Do not incentivise artificial transactions.

**Stop conditions.** Pause the affected feature immediately for exposure of recovery data, incorrect network acceptance, an incorrect paid state, a duplicate charge or failed recovery. Preserve the ability to recover funds while the issue is investigated.

[Asset and partner checks](ASSET-ROUTES.md) · [Existing prototype](../outputs/Trident-Voyage.html) · [Legacy request tool notes](../work/README.md)

## Private 0.4.4 wallet setup

Use Neptune’s [Managing Secret Seeds](https://docs.neptune.cash/user-guides/managing-secret-seeds.html) as the recovery reference. Preserve the 18 English words in order. The original full test address is an additional TRIDENT cross-check. Never use real credentials in this pilot.

1. On an empty installation verify Create wallet and Restore wallet appear, with no balance, pairing or checks. Enter restore and cancel. Confirm no wallet was created.
2. Create once. Save the entire receiving address separately and follow Back up wallet. Verify the words, then close and reopen. Check that Open wallet returns the same address. Keep words and addresses out of test reports.
3. On a separate fresh installation, check a mismatch is rejected. Restore the disposable wallet, open it and compare the address privately. Check that no verified balance appears before pairing and validation.
4. Repeat with large text, keyboard visible, gesture and three-button navigation on Galaxy S25 and a mid-range handset. Record device, OS, build, action and pass/fail only.

Release gate remains open for real device evidence, historical scanning, off-chain recovery data, proof validation, independent review and network testing.

## Private 0.4.5 · first-use acceptance

The 0.4.4 phone report described an address appearing without a clear success message, an unexpected file chooser and inactive payment buttons. Treat the first-use flow as incomplete until a physical retest.

1. Start your voyage and create once. Confirm **Wallet created** appears without a file prompt or inactive payment controls.
2. Open **Receive**, then **Back to wallet**. Open **Back up wallet**. Save the original test address and verify 18 disposable words. Never record these in feedback.
3. Close and reopen. Check **Wallet open**, **Manage backup** and the same address. Test Profile → My wallet separately.
4. The developer pairing file is optional. Android Files should appear only after an explicit selection inside Developer tools. No wallet backup belongs in that picker.
5. Check the protected screen blocks screenshots. Report screen title, tapped button, expected outcome and actual outcome only.

No general-purpose payment, public testnet or mainnet access is implied.

## Mobile interaction guidelines

- From the wallet choice, one tap creates a local wallet. Show success immediately after storage and address checks pass. No node, account or pairing form.
- From wallet home, one tap opens backup. Users can copy the original test address there without a detour through Receive. One tap opens Receive from home, then one copies the address.
- Keep the restore route for existing users. Retain recovery verification and payment review. Remove duplicate prompts and explain the remaining checks where they occur.
- Before a consumer pilot, move the separate Developer tools entry out of wallet home. In 0.4.5 it remains visible to support controlled tests.
- Test each task from its actual entry point with large text and one-handed navigation. Record taps, unexpected screens and unclear wording without screenshots or wallet material.
