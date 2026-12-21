# TRIDENT
## A mobile home for Neptune Cash

**Product and engineering whitepaper · Edition 1.0 · 21 December 2026**  
Lion’s Share Group · Independent project · Public prototype v0.2.8

[Try the demo](https://stephen-1981.github.io/TRIDENT/) · [Build and tests](README.md#development) · [Mobile specification](docs/MOBILE-PLAN.md) · [Integration checks](docs/ASSET-ROUTES.md)

> **Cross the Line.** Receive your first Neptune Cash payment. Know what you can spend. Decide what you share.

### Abstract

A sailor remembers the first time they crossed the equator. We want people to remember their first Neptune Cash payment just as clearly. Can they tell who controls the wallet, whether the money arrived and how much they can safely spend? Those three questions shape TRIDENT.

TRIDENT brings a private wallet, payment requests, optional remote mining and personal portfolio tools into one mobile experience. Neptune’s Court gives the first month a story. A new user arrives as a Pollywog, becomes a Shellback on receiving native NPT and earns Golden Shellback by practising three skills that protect their money and privacy. A gold compass marks the occasion. A share card lets the user tell that story without publishing a balance.

Our first test of adoption is straightforward. Two people should be able to settle a real-world expense with test funds, understand the result and do it again a week later without help. Success here would give Neptune a practical route from curious newcomers to regular users, including people who will never rent a GPU.

**Scope.** This paper describes an independent application proposal. It does not represent the Neptune protocol roadmap, claim an endorsement or offer a token. The public demo simulates payments, mining and collectible ownership. Never enter a recovery phrase or send money to the demo. All later milestones depend on working integrations, security review and applicable market approvals.

## 1. The first useful payment

Imagine three crew members sharing a 12 NPT expense. One paid the bill. The organiser selects **Split Pay**, includes their own share and requests 4 NPT from each of the other two. In the proposed wallet, each request gets its own destination. The first payment confirms. One request stays open. When the second payment arrives, the organiser can see the bill is settled without publishing the crew’s names, balances or payment history.

That example defines our first engineering milestone for payments. Two equal amounts must settle the right requests. A duplicate notification must never settle both. A screenshot of a transfer cannot mark an invoice paid. The existing calculator generates shares and demo requests. The organiser workflow and independent payment matching are planned.

### What people can use

| Capability | Public browser demo | Product destination |
|---|---|---|
| Wallet | Simulated balances, receipt routes and locked rewards | Create or restore a user-controlled wallet, receive, send and review confirmations |
| Split Pay | Equal or custom shares and separate demo requests | Scan, review, pay and reconcile each request. Later add merchant invoices and expiry |
| Mining | Simulated work counter, capped example cost and zero-reward outcome | Compare eligible remote hosts, authorise a capped rental, monitor performance and verify payouts |
| Markets | Illustrative exchange withdrawal and wrong-network guidance | Verified funding routes and optional partner quotes for swaps |
| Portfolio | Sample wallet figures and optional demo P&L card | Time series, cost basis, net rental result, private export and explicit sharing controls |
| Court | Seven characters, three checks, optional challenges, ceremony and cards | Local learning history, contextual support and opt-in reminders |
| Collectibles | Seven interactive compass designs, mock transfers and one-use discounts | Opt-in native Neptune issuance and trading when support and verification are ready |

## 2. A phone-first wallet

The proposed bottom bar has four destinations. **Home** shows available NPT, a hide-balances control, sync status and Receive. **Pay** opens Scan, Send, Request and Split Pay. **Mine** starts with the simulator. **Profile** houses recovery, privacy, the Court and achievements. Portfolio detail opens from the balance. A swap shortcut appears only for eligible routes. Experienced users can skip the narrative.

1. **Set up.** Choose Demo, Create or Restore. Explain custody in plain language. Check recovery before allowing real deposits. If only an external wallet is supported, name that wallet and explain where authorisation happens.
2. **Receive.** Show the full network name above the address and QR. Give a copy fallback. Distinguish waiting, detected, confirmed, time-locked, available and reversed. Show when the wallet last synced.
3. **Send.** Parse the destination using the selected network’s wallet library. Preview recipient, amount, fee, total and remaining available funds. Require explicit approval. Recheck a stale quote or balance before signing.
4. **Recover.** Let the user rehearse restoration on a second device with test funds. Explain which local settings or achievements may need a separate backup. A recovery drill must succeed before any real-money pilot.

The interface must work with large text, one hand, reduced motion and a screen reader. An unreliable connection should show the age of the last verified state. Never turn a timeout into a payment confirmation.

## 3. Neptune’s Court and the first 30 days

The [naval Crossing the Line tradition](https://www.history.navy.mil/content/history/nhhc/news-and-events/news/2021/nhm-101221.html) gives the experience its vocabulary. At sea the crossing is geographic. TRIDENT adapts it to a wallet journey. The engraved position **00° 00′ latitude · 180° 00′ longitude** marks the equator and the 180th meridian. It never records the user’s location.

| Rank | Requirement | What changes |
|---|---|---|
| Pollywog | Start a voyage | Explore the wallet, receive guidance or try mining |
| Shellback | First confirmed positive native NPT receipt from any legitimate source | Open the three Court checks |
| Golden Shellback | Pass Safe Harbour, True North and Silent Running | Enter the Court ceremony, inspect the gold compass and unlock optional challenges |

Gifts, payments, native exchange withdrawals and mining payouts count on equal terms. No additional minimum applies. Pending entries, change, duplicate events, an exchange trade alone and wrapped NPT on Base do not qualify. Re-evaluate eligibility after a chain reversal. Keep demo, local test and production progress separate.

**Thirty days is a design target.** A user can complete all three checks on day one or return after a month. There is no streak to lose, purchase threshold, rental, referral quota or requirement to post. Retry a missed answer with an explanation. The final rank recognises learning and never proves that the user has actually backed up a wallet.

The Royal Bears guide first steps. The Royal Doctor explains recovery. Triton helps with payments and network selection. Proteus guards sharing choices. Queen Amphitrite explains locked balances. Davy Jones explains rental costs. Neptune presides over the crossing. Each guide answers a question at the point where the user needs help.

### Series 01 · The compass collection

| Achievement | Skill or milestone | Finish and stone | Engraving |
|---|---|---|---|
| Safe Harbour | Protect a recovery phrase | Sterling silver and emerald | Anchor |
| True North | Identify native NPT | Platinum and aquamarine | Polaris |
| Silent Running | Share without financial details | Black rhodium and amethyst | Whale flukes |
| Fair Shares | Divide a crew expense | Rose gold and ruby | Merchant scales |
| Tide Watch | Recognise available funds | Palladium and sapphire | Breaking wave |
| Steady Helm | Understand rental costs | Champagne gold and citrine | Ship’s wheel |
| Golden Shellback | Complete the three Court checks | 24k gold and diamond | Royal trident |

The three optional challenges follow Gold in any order. The metals and stones describe artwork. No physical backing or financial entitlement is implied.

**Earned rank and ownership are separate.** A sailor can sell the compass and keep the achievement. The buyer receives the collectible and any eligible unused perks. Buying a compass cannot pass a safety lesson. If the seller already redeemed a campaign discount, a transfer cannot refresh it.

**Native Neptune only.** Keep minting disabled until maintainers and working test transactions establish native issuance, ownership verification, transfer and wallet display. Before launch, test a sale between independent wallets, simultaneous redemption, loss of connectivity and chain reversal. Verify the current holder at redemption and record consumption once per asset and campaign. Do not issue from editable browser progress. An independently verifiable, privacy-preserving eligibility method remains an open engineering question. If it cannot be established, keep achievements local. No alternative-chain mint, promised payout or guaranteed resale value.

## 4. Remote mining with a spending limit

The phone is the control panel. The provider runs the workload. A user should be able to experiment for free, compare offers and walk away before committing money.

| Stage | User experience | Required control |
|---|---|---|
| Explore | Compare hardware, availability and an example run | Label sample data and the age of real quotes |
| Quote | See rate, duration, provider fees, TRIDENT commission, expiry and maximum charge | Reject incomplete or expired terms. No automatic renewal |
| Approve | Check the native payout destination and cost cap | Bind consent to one quote. A repeated tap must return the same booking |
| Monitor | Watch work rate, uptime, elapsed cost and estimated rewards | Mark stale provider data. Display confirmed payouts separately |
| Stop | Cancel or allow the spending limit to end the run | Enforce the cap at the provider even when the phone goes offline. Verify the final invoice |
| Reconcile | Compare the paid bill with actual receipts | Resolve discrepancies using the provider invoice and independent wallet records |

A six-hour rental at $0.20 per hour costs $1.20 before fees. If it pays nothing, the result is a $1.20 loss before fees. A rolling counter can animate measured work. It must never manufacture spendable NPT between confirmations. Show locked rewards, estimates and settled proceeds separately.

[RentGPUPower’s developer API](https://rentgpupower.com/developers) offers a useful model for capacity queries and job management. Its [mining policy](https://rentgpupower.com/guides/no-crypto-mining-on-rented-gpus) excludes mining through the Compute API and permits it only on explicitly opted-in marketplace hosts. A marketplace listing alone cannot support an automated TRIDENT booking. Investigate a permitted commercial interface or another provider. [Clore](https://docs.clore.ai/developers/cli-sdk) and [Lentern](https://talk.neptune.cash/t/lentern-is-live-mine-neptune-without-a-traditional-pool/403) are research leads. No partnership is assumed.

Before a paid trial, benchmark the specific Neptune workload on the offered hardware, check software provenance, validate the payout path and confirm support for provider outages, cancellation and disputes. A provider receives only the public payout information it requires. No signing material goes to a host.

## 5. Markets, swaps and personal performance

**Native NPT.** Keep Neptune Cash as the accounting unit for the wallet. [SafeTrade’s NPT/USDT market](https://safetrade.com/exchange/NPT-USDT) is a candidate external route. Check availability, fees, minimums, supported territories and native withdrawals before directing users there. An exchange balance cannot unlock Shellback. Verify the receipt in the wallet.

**Wrapped NPT.** Display wNPT on Base as a separate public-chain asset. An EVM address alone cannot establish which network the sender intends. Block incompatible destinations, verify the token contract and bridge independently, explain custody and exit risk and disclose any link between public and private activity. Never assume equal redemption value or combine native and wrapped spendable balances.

**Swap workflow.** Start with information and read-only quotes. An executable route must identify the provider, assets, networks, rate, price impact, fees, minimum received, expiry, settlement method and remedy for a failed order. Require a fresh review after expiry. Block execution where liquidity, licensing, custody or regional eligibility is unresolved. Never ask for exchange credentials in the demo.

**Portfolio.** Separate transfers from trading performance. Record acquisition cost, fees and the valuation source with a timestamp. Show realised and unrealised figures separately. Report missing cost basis as unknown. For mining, value confirmed rewards under a disclosed method, subtract actual rental and service costs and identify any locked portion. Suppress stale fiat totals when reliable pricing is unavailable. Keep reports local by default.

## 6. How we will build it

The [browser prototype](work/voyage.html) is a product test. Its [compass renderer](work/compass.js), [Split Pay logic](work/core.js) and [test connector](work/connect.cjs) can be reviewed independently. Run `node build.cjs` and `node work/test.cjs` from the repository root. The build exercises the voyage and generates offline HTML and collection previews. The [connector guide](work/README.md) describes the separate local test environment.

### Proposed production architecture

| Component | Responsibility | Failure behaviour |
|---|---|---|
| Mobile client | Accessible navigation, local preferences, request previews, Court and portfolio | Preserve drafts and show stale state after interruption |
| Wallet adapter | Create, restore, synchronise, validate, sign and observe native payments | Block signing on a network mismatch or unresolved balance |
| Local activity store | Match outputs to requests, track locks and update rank eligibility | Rebuild from wallet evidence after a rescan or reversal |
| Provider service | Isolate vendor credentials, quotes, authorised rentals and billing events | Reject duplicate orders and stop new bookings on inconsistent status |
| Market adapters | Source dated prices and eligible offers without unnecessary wallet metadata | Hide execution and flag incomplete data |
| Collectible verifier | Future native ownership, entitlement and campaign redemption | Withhold the benefit when proof is uncertain |

**Wallet feasibility first.** Compare a handoff to an existing wallet with an embedded integration using [Neptune Core](https://github.com/Neptune-Crypto/neptune-core). Evaluate [existing mobile work](https://github.com/zeokin/npt-mobile-wallet), licences and the [NIP-002 proposal](https://github.com/Neptune-Crypto/nips/blob/master/NIP-002.md) against pinned software versions. Record synchronisation time, peak memory, battery impact, proving requirements and data exposed to any remote node. If local execution is impractical, pilot a companion that clearly identifies the external signer. Keep control of keys with the user. TRIDENT inherits the properties and limitations of the supported protocol and wallet implementation. An app-wide post-quantum security claim requires separate evidence across every dependency.

**Payment state.** Create a local request with network, destination, amount in exact native units and optional expiry. Validate incoming data with the supported wallet parser. Match individual outputs, deduplicate rescans and reconcile confirmation depth and locks. Hold partial, late or excessive payments for review. A reversal reopens the affected request and triggers an eligibility review. Record how to handle an outstanding collectible claim before allowing irreversible issuance.

**Privacy and operations.** Separate simulation, local regression testing and mainnet builds and storage. Use platform-backed protection where supported. Exclude recovery data, full addresses and payment histories from diagnostics. Keep secrets out of client bundles. Explain what a provider or exchange can learn from a payout address, device connection or account. Let users decline notifications, clear local history and inspect any report before submitting it. Pause only the affected integration during an incident and preserve recovery access.

## 7. Adoption and commercial model

Adapt the [Hooked model](https://www.nirandfar.com/download/hooked-workbook.pdf) to useful, voluntary activity. A payment arrives. The user checks what is available. A Court guide explains a relevant detail, such as why part of a reward remains locked. Saving a preferred shortcut makes the next visit easier. Guidance varies with context. Financial terms and advancement criteria remain predictable.

**Distribution.** Start with ten volunteers in five pairs. Give each pair a small task and ask the recipient to initiate the next request. Publish short walkthroughs and a public demo link for community hosts. The Golden Shellback ceremony offers a rank card with a generic link, no identifiers and no automatic post. A separate wallet card can include sample P&L only by explicit choice. Test whether recipients understand the card and can start a voyage. Never reward fake volume or require referrals.

**Economics.** The proposed core wallet is free. The first commercial experiment is a disclosed commission on a permitted rental. Compare commission revenue with provider fees borne by TRIDENT, support, refunds and infrastructure per completed booking. Show the full cost before consent. Do not rank offers by commission. Consider merchant reconciliation tools and partner-funded discounts only after demonstrated demand. No new TRIDENT token, token sale or promised yield is required.

## 8. Delivery roadmap

Versions express sequence. Dates depend on evidence. Payments can advance while mining, trading and collectibles remain disabled.

| Stage | Deliverable | Exit test |
|---|---|---|
| **0.2.8 · Public prototype** | Browser voyage, simulator, Split Pay, Court, compass gallery, replayable induction and rank card | Run automated checks, inspect narrow layouts and collect voluntary feedback |
| **0.3 · Android demo** | Installable four-tab app with persistent demo labelling and accessible controls | Test two physical phones including one lower-spec model. Resume without duplicated activity |
| **0.4 · Wallet feasibility** | Compare embedded and external signing on an isolated local test network | Demonstrate create, restore and sync. Publish resource measurements and the trust model |
| **0.5 · Payments** | Two independent wallets, requests, QR fallback and payment reconciliation | Correctly settle equal payments to separate addresses. Pass lock, replay, offline, reversal and recovery scenarios |
| **0.6 · Funding** | Native receive guidance, exchange status and Base safeguards | Reject every wrong-network fixture. Disable uncertain or unavailable routes |
| **0.7 · Mining** | Read-only quotes, followed by mock bookings and invoice reconciliation | Test double taps, stale quotes, outages, cancellation, zero rewards and incorrect payouts. No automatic paid launch |
| **0.8 · Closed beta** | Android pilot, portfolio reporting, recovery drills and support procedures | Meet pilot thresholds and resolve independent review findings before real funds |
| **1.0 · Release decision** | Signed builds, market-specific approvals, incident response and rollback | Release only reviewed features. Evaluate iOS after the Android pilot |
| **Separate workstreams** | Executable swaps, paid rentals, merchant tools and native NFTs | Each requires its own integration, privacy, commercial and security review. No dependency on a speculative launch date |

### How the pilot will be judged

- At least eight of ten reach a valid receive screen unaided within two minutes. Measure sync and settlement time separately.
- At least four of five pairs complete a verified test payment without help. Ask them to repeat within seven days and document what stopped anyone returning.
- At least eight of ten can distinguish locked funds from spendable NPT and explain a rental that earns nothing. Measure Golden Shellback completion within 30 days separately from repeat use.
- Every scripted recovery must restore the expected test funds. Every wrong-network case must be blocked. Stop the affected pilot for exposed recovery information, a false paid state, duplicate billing or failed recovery.

Collect observations by consent. A wallet address is never an analytics identifier. Ten people can expose usability failures. They cannot establish market demand.

### Accountability and open decisions

Lion’s Share Group proposes to coordinate product design, community testing and partner evaluation. The build needs named leads for mobile engineering, Neptune integration, independent security review and operations before custody-sensitive work proceeds. Publish test results and unresolved risks alongside releases. A provider agreement, production wallet design, supported jurisdictions and native NFT mechanism remain open. The [mobile plan](docs/MOBILE-PLAN.md) and [asset review](docs/ASSET-ROUTES.md) carry the implementation checks.

**The next proof point is a payment.** Two phones, two independently recoverable test wallets and one correctly settled request. That is the foundation for everything else in TRIDENT.
