# TRIDENT
## A mobile home for Neptune Cash

**Product and engineering whitepaper · Edition 1.3 · 23 December 2026**  
Lion’s Share Group · Independent project · [Public prototype v0.3.7](CHANGELOG.md)

[Try the demo](https://stephen-1981.github.io/TRIDENT/) · [Build and tests](README.md#development) · [Mobile specification](docs/MOBILE-PLAN.md) · [Integration checks](docs/ASSET-ROUTES.md)

> **Cross the Line.** Receive your first Neptune Cash payment. Know what you can spend. Decide what you share.

[Developer work packages](CONTRIBUTING.md) · [Protocol and wallet](#6-how-we-will-build-it) · [Commercial model](#7-adoption-and-commercial-model) · [Delivery roadmap](#8-delivery-roadmap)

![Neptune and a sailor at the crossing](work/hero.jpg)

### Abstract

A sailor remembers the first time they crossed the equator. We want people to remember their first Neptune Cash payment just as clearly. Can they tell who controls the wallet, whether the money arrived and how much they can safely spend? Those three questions shape TRIDENT.

TRIDENT brings a private wallet, payment requests, optional remote mining and personal portfolio tools into one mobile experience. Neptune’s Court gives the first month a story. A new user arrives as a Pollywog, becomes a Shellback on receiving native NPT and earns Golden Shellback by practising three skills that protect their money and privacy. A gold compass marks the occasion. A share card lets the user tell that story without publishing a balance.

Our first test of adoption is straightforward. Two people should be able to settle a real-world expense with test funds, understand the result and do it again a week later without help. Success here would give Neptune a practical route from curious newcomers to regular users, including people who will never rent a GPU.

**Scope.** This paper describes an independent application proposal. It does not represent the Neptune protocol roadmap, claim an endorsement or offer a token. The public demo simulates payments, mining and collectible ownership. Never enter a recovery phrase or send money to the demo. All later milestones depend on working integrations, security review and applicable market approvals.

### Why Neptune needs a flagship consumer application

A privacy protocol can protect a transaction while the surrounding experience still reveals the user. A public screenshot can connect a social account to a balance. A rental form can give an operator more information than it needs. A wrapped token can move activity onto a public network. A person who understands none of those distinctions should still be able to make a first payment safely.

TRIDENT treats the phone as the place where those choices become visible. We want to give Neptune’s private, post-quantum payment vision a familiar daily use. The application must tell users when an action leaves the native wallet, what the recipient or service will see and what can be undone. A public rank card, a mining invoice and a native receipt each reveal different information. They should never be assembled into one public profile by default.

Three entry points matter. A new user may arrive through a friend’s request, a holder may want to withdraw from an exchange, and a prospective miner may want to participate without buying hardware. Each should end up at the same simple wallet. A partner outage should leave a user able to inspect their funds and recover their keys. A badge should remain optional for every financial action.

| What we expect to learn | Evidence that supports the idea | What would change the design |
|---|---|---|
| Private payment requests can bring a second person into Neptune | Recipients can settle the right request, then initiate one themselves | If setup or sync blocks the second person, simplify handoff before recruiting more users |
| Guided rental can lower the hardware barrier | A novice can state the maximum loss, stop the session and verify a payout | If the provider cannot enforce the cap or demonstrate payout integrity, keep the simulator |
| A naval identity can make privacy education memorable | People can explain the three skills a week later without prompting | If the ceremony obscures the wallet, move it behind a voluntary invitation |

## 1. The first useful payment

A friend sends 2 NPT. The recipient checks that it arrived on Neptune Cash, waits for confirmation and sends 0.5 NPT back. With a simulated fee of zero, 1.5 NPT remains. A second tap must never repeat the transfer. If part of a mining reward is locked, the review must exclude it from the spendable amount.

The design has three actions. **Send** reviews the recipient, amount, fee and remaining funds. **Receive** identifies the native network and tracks confirmation. **Swap** distinguishes native NPT from wrapped assets before showing a route. The public build uses fictional recipients and simulated receipts. Its swap screens change local practice balances at fictional rates. No order leaves the device. Bill splitting and reconciliation examples stay outside the wallet as engineering tests.

### What people can use

| Capability | Public browser demo | Product destination |
|---|---|---|
| Wallet | Simulated balances, receipt routes and locked rewards | Create or restore a user-controlled wallet, receive, send and review confirmations |
| Pay | Send to demo contacts, confirm simulated receipts and inspect routes | Scan, validate, review and authorise wallet actions |
| Mining | Simulated work counter, capped example cost and zero-reward outcome | Compare eligible remote hosts, authorise a capped rental, monitor performance and verify payouts |
| Markets | Practice swaps, direct offers and network guidance | Verified funding routes and optional partner quotes for swaps |
| Portfolio | Sample wallet figures and optional demo P&L card | Time series, cost basis, net rental result, private export and explicit sharing controls |
| Court | Contextual help, seven characters, three checks, optional challenges, ceremony and cards | Local learning history and opt-in reminders |
| Collectibles | Seven interactive compass designs, mock transfers and one-use discounts | Opt-in native Neptune issuance and trading when support and verification are ready |

## 2. A phone-first wallet

**December 2026 engineering checkpoint.** A private Android pilot uses the approved Voyage interface to open native wallet screens. Two isolated nodes observed a 0.09 test NPT payment under mock consensus. Fresh recovery in a separate CI package reproduced the historical receipt and spend. A different experiment admitted a genuine proof collection offline against disposable state. [The evidence record](docs/REGTEST.md) keeps these results separate. No public-network settlement follows from combining them.

The new [private recovery flow](docs/REGTEST.md) asks for a previously retained test address and disposable words. It checks the address again after writing encrypted storage. Recovering an identity does not establish its balance. The private pilot permits explicit clipboard transfer of disposable test words. Clipboard history can persist outside the app. Production recovery requires its own security review. The next milestone is recovery on a second physical handset without relying on the original device. The receiving phone must verify chain data independently, recover the correct spendable balance and preserve payment status after an interruption. Until then, the public experience stays simulated.

The proposed bottom bar has four destinations. **Home** shows available NPT, a hide-balances control, sync status and Receive. **Pay** opens Send, Receive and Swap. **Mine** starts with the simulator. **Profile** houses recovery, privacy, the Court and achievements. Portfolio detail opens from the balance. Swap execution requires an eligible route. Experienced users can skip the narrative.

1. **Set up.** Choose Demo, Create or Restore. Explain custody in plain language. Check recovery before allowing real deposits. If only an external wallet is supported, name that wallet and explain where authorisation happens.
2. **Receive.** Show the full network name above the address and QR. Give a copy fallback. Distinguish waiting, detected, confirmed, time-locked, available and reversed. Show when the wallet last synced.
3. **Send.** Parse the destination using the selected network’s wallet library. Preview recipient, amount, fee, total and remaining available funds. Require explicit approval. Recheck a stale quote or balance before signing.
4. **Recover.** Let the user rehearse restoration on a second device with test funds. Explain which local settings or achievements may need a separate backup. A recovery drill must succeed before any real-money pilot.

The interface must work with large text, one hand, reduced motion and a screen reader. An unreliable connection should show the age of the last verified state. Never turn a timeout into a payment confirmation.

### From first receipt to everyday use

**A newcomer** opens a shared demonstration from a friend. They can practise with synthetic funds before creating or restoring a real wallet. A production payment request must survive the setup detour. When the user returns, TRIDENT should revalidate the request, display the destination and fee and ask for approval. A link can never initiate signing by itself.

**A holder** chooses Receive, checks the network and copies a native address into the sending service. If the service reports a successful withdrawal while the wallet is still syncing, the app shows the last checked time and a route to help. The exchange status is useful context. The wallet determines when to show a confirmed receipt.

**A merchant** can eventually display a single-use invoice at a counter. The proposed invoice has an amount, network, expiry and private local reference. A cashier sees only the status needed to release goods. The business owner can reconcile invoices locally without giving staff a recovery phrase or a view of all balances. Merchant access controls, refunds and accounting exports require a separate design review.

### Simplicity as a release requirement

Keep one prominent action per screen. A new wallet opens on Receive. A returning user sees spendable NPT first. A current rental adds one compact status row. An upcoming unlock opens an explanation only when selected. Market charts, address details and performance calculations stay a tap away. Give users a plain-language mode that omits character dialogue. Measure the extra taps and errors caused by each feature before keeping it on Home.

## 3. Neptune’s Court and the first 30 days

The Court answers one question at a time. Tap **?** in Mine to see the cost of a run with zero payout, or in the wallet to understand which funds are available. Profile holds the full directory, optional checks and badges. Essential warnings stay in the transaction flow even if the user never opens a guide.

The [naval Crossing the Line tradition](https://www.history.navy.mil/content/history/nhhc/news-and-events/news/2021/nhm-101221.html) gives the experience its vocabulary. At sea the crossing is geographic. TRIDENT adapts it to a wallet journey. The engraved position **00° 00′ latitude · 180° 00′ longitude** marks the equator and the 180th meridian. It never records the user’s location.

| Rank | Requirement | What changes |
|---|---|---|
| Pollywog | Start a voyage | Explore the wallet, receive guidance or try mining |
| Shellback | First confirmed positive native NPT receipt from any legitimate source | Open the three Court checks |
| Golden Shellback | Pass Safe Harbour, True North and Silent Running | Enter the Court ceremony, inspect the gold compass and unlock optional challenges |

Gifts, payments, native exchange withdrawals and mining payouts count on equal terms. No additional minimum applies. Pending entries, change, duplicate events, an exchange trade alone and wrapped NPT on Base do not qualify. Re-evaluate eligibility after a chain reversal. Keep demo, local test and production progress separate.

**Thirty days is a design target.** A user can complete all three checks on day one or return after a month. There is no streak to lose, purchase threshold, rental, referral quota or requirement to post. Retry a missed answer with an explanation. The final rank recognises learning and never proves that the user has actually backed up a wallet.

The Royal Bears guide first steps. The Royal Doctor explains recovery. Triton helps with payments and network selection. Proteus guards sharing choices. Queen Amphitrite explains locked balances. Davy Jones explains rental costs. Neptune presides over the crossing. Each guide answers a question at the point where the user needs help.

### The first month

| Moment | Proposed experience | Reason to return |
|---|---|---|
| First visit | Choose a demo, restore or create. Royal Bears show one task at a time | Finish setup without pressure to deposit |
| First confirmed receipt | A short crossing marks Shellback. Show the actual available amount immediately | Understand what arrived and what is locked |
| First week | Three optional lessons, a practice request and a replayable ceremony | Learn recovery, network selection and privacy |
| Weeks two to four | Review a transfer, review a lock or compare a hypothetical rental | Put a skill to use with a second person |
| After Gold | Keep the final rank, revisit saved guides or pursue three optional badges | Return for useful tools without rank inflation |

A completion record and a collectible are different records. If a device is lost, the user may recover wallet funds without recovering local history. The app must state what a backup includes. A future portable achievement record would need a privacy review, an opt-in backup design and a way to recover it without creating a public identity directory.

### Series 01 · The compass collection

![The seven maritime compasses of Series 01](docs/Trident-Series-01.png)

| Achievement | Skill or milestone | Finish and stone | Engraving |
|---|---|---|---|
| Safe Harbour | Protect a recovery phrase | Sterling silver and emerald | Anchor |
| True North | Identify native NPT | Platinum and aquamarine | Polaris |
| Silent Running | Share without financial details | Black rhodium and amethyst | Whale flukes |
| Fair Shares | Identify the spendable amount | Rose gold and ruby | Merchant scales |
| Tide Watch | Recognise available funds | Palladium and sapphire | Breaking wave |
| Steady Helm | Understand rental costs | Champagne gold and citrine | Ship’s wheel |
| Golden Shellback | Complete the three Court checks | 24k gold and diamond | Royal trident |

The three optional challenges follow Gold in any order. The metals and stones describe artwork. No physical backing or financial entitlement is implied.

**Earned rank and ownership are separate.** A sailor can sell the compass and keep the achievement. The buyer receives the collectible and any eligible unused perks. Buying a compass cannot pass a safety lesson. If the seller already redeemed a campaign discount, a transfer cannot refresh it.

**Native Neptune only.** Keep minting disabled until maintainers and working test transactions establish native issuance, ownership verification, transfer and wallet display. Before launch, test a sale between independent wallets, simultaneous redemption, loss of connectivity and chain reversal. Verify the current holder at redemption and record consumption once per asset and campaign. Do not issue from editable browser progress. An independently verifiable, privacy-preserving eligibility method remains an open engineering question. If it cannot be established, keep achievements local. No alternative-chain mint, promised payout or guaranteed resale value.

## 4. Remote mining with a spending limit

The [catalogue experiment](docs/ASSET-ROUTES.md) filters sample offers and checks hypothetical costs. Before booking, verify workload permission, billing units, fees, expiry and provider-enforced shutdown. Accepted work and expected rewards are separate from confirmed wallet receipts. A direct payout opens **View in wallet**. A provider-held balance can offer **Send to wallet** only after withdrawal eligibility and destination are verified.

### A reason to return

A session begins with a visible cost limit and end time. The dashboard gives a reason to check back by showing the session clock, guess rate, live estimate and confirmed collections. Its aqua arc compares the selected GPU speed with the faster example. The thin progress bar measures elapsed time. Financial outcomes come from the payout state alone.

The voluntary habit loop starts when a payout is ready. A single tap collects it. The user sees what became available, can keep local progress and can mark the milestone with a branded social card. There is no reward for posting. The invitation asks “Can you earn your first compass?” A running session shows a snapshot of simulated work. A payout can be celebrated before collection. After crossing, the card shows the rank, the earned compass design and progress towards seven achievements. These are historical accomplishments. Selling a compass does not change what a user earned.

A QR code and [plain invitation link](https://stephen-1981.github.io/TRIDENT/join/) both lead to **Try mining NPT**. The visitor can start a free simulation in one tap, collect the example payout and pass a Court check to earn the first compass. Existing saved sessions retain their progress. No balance, asset ID, address, profit or hardware identifier enters the public artwork. Measure comprehension, successful collection and voluntary return in consented pilots. No tracking is embedded in the card.

### One tap to collect

Mine distinguishes estimated production, confirmed payouts ready for collection and cumulative wallet receipts. The practice estimate advances with elapsed time and the selected GPU. It is fictional and may end at zero. A service payout moves into **Ready to collect**. Tap **Collect to my wallet** once to credit the linked demo wallet. No address entry is needed. The first example credits 2 NPT with half locked. Repeat sessions illustrate a 1 NPT service payout. Spending the balance leaves the historical mining total unchanged.

For a real service, bind the user's verified native destination before starting a rental. Prefer direct payout to that wallet where available. A provider that holds a claimable balance must return a unique payout ID, amount, destination, fees and minimum before offering collection. Reuse the same ID on retries. Record a pending request on the device and reconcile after interruption. A successful provider response alone cannot increase the wallet balance. Wait for the wallet to identify the matching receipt and verify spendability before allowing a sale. If the provider already paid the wallet, show the receipt and suppress the claim button.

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

### What a Neptune GPU rental actually supplies

The [Neptune mining FAQ](https://talk.neptune.cash/t/faq-frequently-asked-questions/16) distinguishes composing a block and proving its contents from guessing a valid nonce. A GPU listing says nothing about which role is supported. The first adapter should identify the miner implementation, version, role, supported device, work unit, counterparty, reward split and settlement method. Compare like workloads on a common test fixture. Do not combine proofs per second with guesses per second or market a generic GPU benchmark as expected NPT.

A second distinction is **block reward versus service payout**. The FAQ describes a native mining reward split between an immediately liquid half and a half locked for three years. That explains the demo’s 2 NPT example. A third-party operator could account for its own payouts differently. Verify the applicable network rules, operator contract and actual outputs for each integration. Use the wallet’s lock information for a real spendable balance and unlock schedule. Never apply the illustrative split to an ordinary transfer.

### A proposed provider contract

| Operation | Required response | Behaviour when evidence is missing |
|---|---|---|
| Discover | Supported workload, explicit mining permission, location, capacity and price unit | Suppress incompatible hosts |
| Quote | Currency, all fees, maximum charge, expiry, cancellation and payout terms | Block approval and request a new quote |
| Reserve | One booking ID for the approved quote and client request ID | Look up the booking before retrying |
| Observe | Monotonic event sequence, measurement time, work unit and cumulative charge | Retain last known data with a stale indicator |
| Stop | Provider-enforced cutoff, stop acknowledgement and final charge | Escalate an uncertain stop. Never describe the machine as stopped on a phone timeout |
| Settle | Itemised invoice and a reference to the proposed payout | Keep provider accounting separate from verified wallet receipts |

For example, at the six-hour cap the phone could be in flight mode. A server-side control must still terminate the job. On reconnect, the app retrieves the same booking, checks the invoice and displays any unresolved payout independently. An operator unable to demonstrate this sequence cannot enter a paid pilot.

The partnership proposal is a limited trial with approved hosts, a published fee schedule and a named incident contact. Begin with a synthetic booking and a signed-off workload benchmark. Agree who handles overbilling, compromised images, hardware failure, payout errors and refunds before a paid test. Evaluate a distributed provider network by the same criteria as a single operator. Extra supply is useful only if each host can honour the same safeguards.

## 5. Markets, swaps and personal performance

### Direct offers and settlement

A miner with an available payout can choose **Sell NPT directly**, enter an amount and a total USDT price, and send a time-limited offer to one buyer. A compass holder can offer a particular collectible for native NPT. Keep Pay focused on Send, Receive and Swap. Offer creation belongs beside the asset being sold.

The 0.3.7 simulator plays both wallets on one device. A two-minute offer reserves nothing. Acceptance rechecks ownership, available funds, benefit status and expiry. A decline, cancellation or expired quote moves nothing. A local update cannot prove settlement across two independent wallets. Neither party deposits funds with TRIDENT.

| Proposed route | Proof required before release |
|---|---|
| Native compass for NPT | Using two independent test wallets, demonstrate one transaction exchanging the unique asset and payment together. Reject changed prices, reused offers and substituted assets. Test rollback and recovery. |
| NPT for USDT | The assets settle on separate networks. Require a verified provider or independently reviewed protocol with explicit finality, timeout, refund and dispute handling. Never release against a screenshot or a buyer's acknowledgement. |
| External order book | Start with licensed read-only price and depth data. Compare total proceeds after fees, limits and withdrawals. Expose who holds funds and what identifiers leave the wallet. |

We will build the offer and review screens. We will assess outside venues before operating any settlement service. [TrustOTC assessment](docs/ASSET-ROUTES.md#trustotc-review) covers a possible NPT market. TRIDENT has no live escrow. An operator holding deposits or resolving disputes would need separate custody, security, jurisdiction and support reviews. A private invitation can still disclose terms to the other party. Keep addresses, requests and trading history out of public achievement cards.

### What a compass could unlock

All seven editions have a one-use example GPU rental credit, ranging from five cents to twenty-five cents. Golden Shellback carries the largest. The demo spends the entitlement when the holder applies it. The next practice session uses the credit even if the miner earns nothing. The seller keeps their achievement, while the buyer receives the item with its remaining use status. A gift or resale never resets a spent benefit.

For a pilot, negotiate a fixed partner budget and show the expiry, eligible hardware and remaining uses before purchase. Test priority booking and limited compass finishes as optional benefits. Keep basic wallet access, security guidance and all ranks free. No discount is funded today. There is no yield or price guarantee.

A native pilot needs a unique issuance rule, recovery after wallet restoration and a way to verify current ownership without revealing unrelated holdings. Bind each redemption to the item and campaign. Competing claims must have one winner. Restore eligibility if a booking fails before service begins. [Neptune type scripts](https://docs.neptune.cash/consensus/utxo.html) describe state transitions. We still need a working mint, transfer and redemption example on Neptune before issuing anything. No substitute collection on Base.

**Native NPT.** Keep Neptune Cash as the accounting unit for the wallet. [SafeTrade’s NPT/USDT market](https://safetrade.com/exchange/NPT-USDT) is a candidate external route. Check availability, fees, minimums, supported territories and native withdrawals before directing users there. An exchange balance cannot unlock Shellback. Verify the receipt in the wallet.

**Wrapped NPT.** Display wNPT on Base as a separate public-chain asset. An EVM address alone cannot establish which network the sender intends. Block incompatible destinations, verify the token contract and bridge independently, explain custody and exit risk and disclose any link between public and private activity. Never assume equal redemption value or combine native and wrapped spendable balances.

**Route priority.** First evaluate SafeTrade’s [market and API](https://safetrade.com/Api) for native NPT/USDT. Start with public order-book depth and stale-price detection. An exchange order, deposit and withdrawal are separate operations. Resolve account authorisation, custody, fees, limits and withdrawal networks before attempting execution. Do not embed exchange keys in the app.

Treat [wNPT/ETH on Base](https://dexscreener.com/base/0x0dacf76284b8e0767004a881116f4b12ab0f38cc5ae40665214ee7fcc748d6ca) as a route for existing wrapped-token holders. Check contract identity, pool depth, price impact and gas independently. ETH on Base is distinct from ETH on Ethereum mainnet. A pool listing does not prove that native NPT can be wrapped or redeemed. Offer no automatic conversion between the two balances.

**Swap workflow.** Start with information and read-only quotes. An executable route must identify the provider, assets, networks, rate, price impact, fees, minimum received, expiry, settlement method and remedy for a failed order. Require a fresh review after expiry. Block execution where liquidity, licensing, custody or regional eligibility is unresolved. Never ask for exchange credentials in the demo.

**Portfolio.** Separate transfers from trading performance. Record acquisition cost, fees and the valuation source with a timestamp. Show realised and unrealised figures separately. Report missing cost basis as unknown. For mining, value confirmed rewards under a disclosed method, subtract actual rental and service costs and identify any locked portion. Suppress stale fiat totals when reliable pricing is unavailable. Keep reports local by default.

### Worked example · a portfolio that tells the truth

Suppose a simulated session costs $1.20 including fees and the wallet confirms 2 NPT. One is spendable and one is locked. For illustration only, use a reference value of $0.80 per NPT. This is a teaching example, not a market quotation.

| Item | Calculation | Display |
|---|---|---|
| Gross reference value | 2 × $0.80 | $1.60 |
| Value currently available | 1 × $0.80 | $0.80 before selling costs |
| Locked reference value | 1 × $0.80 | $0.80 unavailable today |
| Estimated net result | $1.60 less $1.20 | +$0.40 unrealised |
| Available value less cost | $0.80 less $1.20 | −$0.40 before selling costs |

A single green profit number would conceal the shortfall. The proposed portfolio shows both views and makes the price timestamp visible. A withdrawal of the user’s own NPT from an exchange should appear as a transfer, with acquisition cost unknown until supplied. A period return should exclude deposits and withdrawals and state the method. Show a gap when the data cannot support a reliable figure.

### Social cards and the privacy boundary

The default card answers one question, “What did I achieve?” It may use a public artwork design, rank and generic demo link. A future performance card would let a user explicitly choose a period and percentage, then separately opt into currency amounts. A preview must show the exact exported pixels. Explain that even a percentage can disclose information in a small community. Never add the receiving address, QR, customer invoice, transaction reference, unique NFT identifier, contact list or location. Keep the financial toggle off for a new export.

An example invitation is “I earned Golden Shellback. Can you earn your first compass?” The user decides whether to share. A forwarded card is neither evidence of funds nor proof of current NFT ownership. An opt-in merchant receipt has a different audience and must use a separate export path.

## 6. How we will build it

The [browser prototype](work/voyage.html) is a product test. Its [compass renderer](work/compass.js), [synthetic receipt matcher](work/receipts.js) and [test connector](work/connect.cjs) can be reviewed independently. Run `node build.cjs` and `node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs` from the repository root. The build exercises the voyage and generates offline HTML and collection previews. The [connector guide](work/README.md) describes the separate local test environment.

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

### Implementation boundaries and first integration test

The current JavaScript prototype and a future production wallet have different responsibilities. The prototype can teach state transitions without a key. A production adapter must expose only the minimum capabilities a screen needs. The following names describe proposed internal interfaces, not claims about existing Neptune RPCs.

| Proposed call | Source of truth | Required invariant |
|---|---|---|
| `walletStatus()` | Selected wallet and chain view | Include network, freshness and sync progress with each balance |
| `newRequest(amount)` | Local request store and receiving address allocator | Isolate destinations and keep batch relationships private |
| `observeReceipt(request)` | Wallet output history | Match destination, network and exact amount. Track lock state separately |
| `reviewPayment(intent)` | Wallet fee calculation and available funds | Show the amount, fee and destination that will actually be authorised |
| `authorisePayment(review)` | User-controlled signer | Reject a changed review. Reconcile uncertain submission before retrying |
| `rebuildActivity()` | Restored wallet plus available local records | Restore verified outputs without inventing missing labels or double-counting |

The proposed [PAY-01 fixture](CONTRIBUTING.md#pay-01) deliberately gives A and B identical amounts. A confirmed, locked output to B closes B alone. A second observation changes neither balance. Unlocking increases spendability once. A chain reversal reopens B and flags any dependent entitlement for review. A local simulation can prove the application logic before the same test is repeated with independent wallets.

**What the existing connector does.** It calls a local CLI to check the network, capture height and allocate unique receiving addresses. It restricts operation to regtest. The resulting standalone batch groups multiple addresses and should never be published. There is no active wallet listener in the public prototype. A live integration must handle address discovery after restore, device interruption and the rules for the selected payment notification method.

### Who can see what?

| Observer | Potential exposure | Design response |
|---|---|---|
| Someone looking at the phone | Balance, transaction details, notifications | Hide amounts, obscure app previews and keep alerts generic by default |
| A person receiving a payment request | Destination, amount and any included memo | Issue an individual request. Omit other payers and private labels |
| Remote infrastructure | Connection metadata and timing | Document the sync model and do not promise anonymity from the service |
| Rental operator | Booking account, public payout destination and usage | Minimise and isolate booking data. Never provide a signing or recovery secret |
| Exchange or Base service | Account records and potentially linkable public transactions | Separate network views and warn before leaving the native wallet |
| Social audience or perk partner | Chosen card contents or evidence of ownership | Preview exports, avoid permanent tracking IDs and request only needed proof |

Before production, publish the exact wallet and dependency versions, the signing boundary and the results of independent review. Review transaction construction, recovery, device storage, software distribution and partner authentication separately. Protocol security alone cannot protect a compromised phone, misleading quote or leaked backup.

## 7. Adoption and commercial model

Adapt the [Hooked model](https://www.nirandfar.com/download/hooked-workbook.pdf) to useful, voluntary activity. A payment arrives. The user checks what is available. A Court guide explains a relevant detail, such as why part of a reward remains locked. Saving a preferred shortcut makes the next visit easier. Guidance varies with context. Financial terms and advancement criteria remain predictable.

**Distribution.** Start with ten volunteers in five pairs. Give each pair a small task and ask the recipient to initiate the next request. Publish short walkthroughs and a public demo link for community hosts. The Golden Shellback ceremony offers a rank card with a generic link, no identifiers and no automatic post. A separate wallet card can include sample P&L only by explicit choice. Test whether recipients understand the card and can start a voyage. Never reward fake volume or require referrals.

**Economics.** The proposed core wallet is free. The first commercial experiment is a disclosed commission on a permitted rental. Compare commission revenue with provider fees borne by TRIDENT, support, refunds and infrastructure per completed booking. Show the full cost before consent. Do not rank offers by commission. Consider merchant reconciliation tools and partner-funded discounts only after demonstrated demand. No new TRIDENT token, token sale or promised yield is required.

### How a single user can bring in a second one

1. **Discovery.** A community member shares a branded rank card with the public demo link. The recipient can explore without buying NPT or connecting a wallet.
2. **Activation.** The newcomer selects a route and learns the difference between detected, confirmed and spendable. Only a separately verified native payment can count towards production activation.
3. **Practical use.** The new recipient originates a request to a second person. Either participant can decline public sharing. The task still succeeds if the bill is settled privately.
4. **Retention.** A pending request, updated unlock or saved shortcut gives the owner a reason to return. Offer a discreet alert only after explicit consent. Never require a daily check-in.
5. **Advocacy.** A user can show their achievement, offer feedback or demonstrate the same task to another pair. No contact scraping, referral payment or public balance leaderboard.

### Experiments for Lion’s Share Group

| Pilot | Question | Evidence and decision |
|---|---|---|
| Five pairs | Can a newcomer understand and repeat a payment? | Observe setup separately from network wait time. Remove the most common failure before widening recruitment |
| Community walkthrough | Does a three-minute wallet demonstration explain the product better than a mining-first introduction? | Compare volunteers’ ability to identify the correct network and begin a request. Keep both routes if they serve different audiences |
| Court versus plain mode | Do users remember safety guidance seven days later? | Ask the same three practical questions without revealing answers. Keep essential guidance accessible in both modes |
| Social card review | Can an unfamiliar viewer tell this is a demo and explain what the card discloses? | Revise the card if viewers mistake it for investment performance or a minted asset |
| Provider rehearsal | Can a user distinguish cost, work and verified payout? | Test an outage, a locked reward and a zero-reward run before considering a paid session |

The proposed primary measure is **30-day repeat payment use**. Among consenting first-time recipients with a complete 30-day observation period, count the share who initiate a new genuine payment or request that settles with another person on a later day. Exclude rescan duplicates, self-transfers, staged reward farming and demonstrations. Report the cohort size and unknown outcomes. A voluntary pilot can use interviews and observed tasks without a production address database. Never pool simulated activity with real adoption figures.

Track first receipt completion, seven-day return, Golden Shellback completion, voluntary sharing and support requests separately. High badge completion alongside low repeat payment use would point to a wallet usability or utility problem. A low public share rate on its own is compatible with a successful privacy product.

### Partnership economics and accountability

The proposed free wallet is the starting point. An optional rental can generate a disclosed referral fee or service commission. Calculate contribution per completed booking as commission actually retained less attributable support, refunds, payment processing and infrastructure costs. Measure disputes and unresolved stops as carefully as revenue.

For illustration, a 5% commission included in a $1.20 booking yields $0.06. If attributable service costs are $0.08, the booking loses $0.02. Neither number is an agreed commercial term. Small rentals could attract users while costing more to support than they earn. Test this before relying on rentals to fund wallet development.

| Participant | Proposed contribution | Evidence required before launch |
|---|---|---|
| Lion’s Share Group | Product direction, maritime identity, volunteer recruitment and plain-language education | Named delivery owners, support routes and disclosure of commercial interests |
| Neptune contributors | Optional technical feedback on wallet and protocol assumptions | Reproducible interoperation results. No implied endorsement |
| GPU provider | Permitted hardware, cap enforcement, billing and support | Written terms, sample invoices, interruption tests and dispute ownership |
| Merchant pilot | A real use case for request and reconciliation design | Consent, a test-funds workflow and a clear exception procedure |
| Perk sponsor | A funded benefit with eligibility and expiry terms | Verified entitlement, redemption controls and a limit on total liability |
| Independent reviewers | Wallet, privacy, platform and operational review | Findings, fixes and retest evidence before affected features launch |

A potential benefit could be one discount on a future permitted rental. If an eligible holder transfers the compass before redemption, the next holder may use it under the published terms. If the discount has already been consumed, the next holder receives no second discount. A transfer during redemption requires a consistent ownership check and a single recorded decision. A sponsor withdrawal or expired campaign must never prevent wallet use. No future benefit is promised.

## 8. Delivery roadmap

Versions express sequence. Dates depend on evidence. Payments can advance while mining, trading and collectibles remain disabled.

| Stage | Deliverable | Exit test |
|---|---|---|
| **0.3.7 · Public prototype** | Browser voyage, simulator, Send, Receive, simulated swaps and private offers, Court, compass gallery, replayable induction and rank card | Run automated checks, inspect narrow layouts and collect voluntary feedback |
| **0.3 · Android demo** | [Offline demo APK](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534) built from the web simulation. Wallet integration remains separate | Test two physical phones including one lower-spec model. Resume without duplicated activity |
| **0.4 · Wallet feasibility** | Check [version compatibility](docs/REGTEST.md#android-wallet-compatibility), then compare embedded and external signing on an isolated local test network | Demonstrate create, restore and sync. Publish resource measurements and the trust model |
| **0.5 · Payments** | Two independent wallets, requests, QR fallback and payment reconciliation | Correctly settle equal payments to separate addresses. Pass lock, replay, offline, reversal and recovery scenarios |
| **0.6 · Funding** | Native receive guidance, exchange status and Base safeguards | Reject every wrong-network fixture. Disable uncertain or unavailable routes |
| **0.7 · Mining** | Read-only quotes, followed by mock bookings and invoice reconciliation | Test double taps, stale quotes, outages, cancellation, zero rewards and incorrect payouts. No automatic paid launch |
| **0.8 · Closed beta** | Android pilot, portfolio reporting, recovery drills and support procedures | Meet pilot thresholds and resolve independent review findings before real funds |
| **1.0 · Release decision** | Signed builds, market-specific approvals, incident response and rollback | Release only reviewed features. Evaluate iOS after the Android pilot |
| **Separate workstreams** | Executable swaps, paid rentals, merchant tools and native NFTs | Each requires its own integration, privacy, commercial and security review. No dependency on a speculative launch date |

### First build sequence for contributors

**In parallel**, prototype Home and Receive with synthetic data, evaluate wallet feasibility and implement isolated receipt matching. The remote mining team can develop a mock provider without vendor credentials. The [contribution guide](CONTRIBUTING.md) defines proposed work IDs, acceptance tests and a fixture.

**Integration checkpoint.** Connect the chosen wallet adapter to the request matcher on a dedicated regression-test network. Capture two equal requests, interrupt the app, restore the wallet, then rescan. Record which outputs are spendable and why. Repeat on two physical devices. Publish sanitised evidence and unresolved problems. If the embedded approach fails, document the external wallet experience and its limitations before proceeding.

**Production checkpoint.** Assign incident, release and support owners. Rehearse disabling a partner while preserving wallet recovery, payment history and access to funds. Establish a disclosure channel, signed release process, dependency review and rollback plan. Recheck regional eligibility, platform rules and all external routes. No stage advances merely because the next version number has been assigned.

### How the pilot will be judged

- At least eight of ten reach a valid receive screen unaided within two minutes. Measure sync and settlement time separately.
- At least four of five pairs complete a verified test payment without help. Ask them to repeat within seven days and document what stopped anyone returning.
- At least eight of ten can distinguish locked funds from spendable NPT and explain a rental that earns nothing. Measure Golden Shellback completion within 30 days separately from repeat use.
- Every scripted recovery must restore the expected test funds. Every wrong-network case must be blocked. Stop the affected pilot for exposed recovery information, a false paid state, duplicate billing or failed recovery.

Collect observations by consent. A wallet address is never an analytics identifier. Ten people can expose usability failures. They cannot establish market demand.

### Accountability and open decisions

Lion’s Share Group proposes to coordinate product design, community testing and partner evaluation. The build needs named leads for mobile engineering, Neptune integration, independent security review and operations before custody-sensitive work proceeds. Publish test results and unresolved risks alongside releases. A provider agreement, production wallet design, supported jurisdictions and native NFT mechanism remain open. The [mobile plan](docs/MOBILE-PLAN.md) and [asset review](docs/ASSET-ROUTES.md) carry the implementation checks.

**The next proof point is a payment.** Two phones, two independently recoverable test wallets and one correctly settled request. That is the foundation for everything else in TRIDENT.

### Mobile recovery contract · private pilot 0.4.4

A newcomer chooses Create wallet or Restore wallet. After creation, the next task is backup. Returning owners open their existing wallet. No account or pairing is required to create a local test wallet.

Neptune’s [Managing Secret Seeds](https://docs.neptune.cash/user-guides/managing-secret-seeds.html) describes how 18 English words reproduce keys and addresses. TRIDENT additionally checks the original test receiving address before saving a restored wallet. Address recovery alone cannot establish a balance. Production recovery requires historical chain data and a plan for off-chain payment notifications that may require additional records. These remain release requirements.
