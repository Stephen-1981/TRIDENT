# Asset and partner decisions

21 December 2026 · Evidence reviewed for product planning. Recheck before enabling any external route.

## One asset per transaction

| What the user sees | What TRIDENT can do first | What must stay unavailable |
|---|---|---|
| NPT · Neptune Cash | Receive and request on a clearly marked local test network. Use the wallet to verify a matching incoming payment. | Mainnet until recovery, permissions, sync and independent review pass. |
| NPT/USDT · SafeTrade | Explain where NPT trades. Provide network guidance before a user leaves TRIDENT. | Exchange login inside TRIDENT, API keys, automated orders and claims that withdrawals are live. |
| wNPT · Base · Public | Explain the difference if someone chooses Base or pastes an EVM address. | Native deposits, a combined balance, one-to-one conversion promises and automated bridging. |

**Wrong network message** — “This address is for Base. To receive NPT here, choose Neptune Cash on the sending platform. If it isn’t available, stop here.”

An arbitrary 0x address does not prove Base. For unknown EVM addresses use “This is an EVM address. It cannot receive native NPT.” Offer a way back without retaining the pasted address. Never offer the token contract as a user deposit address.

## Checks before enabling a route

1. **Native wallet.** Use the Neptune wallet’s full address parser and active network. Reject abbreviations, wrong networks, viewing keys and invalid amounts. Confirm both recipient and amount before signing. Never infer receipt from an overall balance increase. Distinguish pending, confirmed, time-locked and reverted outputs. Never grant a second reward or count a second receipt after rescanning the same output.
2. **SafeTrade.** [Exchange listing announcement](https://support.safetrade.com/hc/en-us/articles/38716544281101-Neptune-Cash-NPT-v0-3-is-live-on-Safetrade) and [NPT/USDT market](https://safetrade.com/exchange/NPT-USDT). Verify supported countries, native network names, withdrawal state, minimum, fees, address compatibility and restrictions before launch. Where status is unknown say so. Require a separately authorised small transfer before declaring interoperability. A listing alone establishes none of these. Never direct a user to XNT.
3. **Base.** [Token record](https://basescan.org/token/0x75356ed6af264c8725bc738b8d1ece871a52cbd0) for engineering reference only. Confirm issuer, contract control, backing, redemption terms, withdrawal routes, gas and liquidity independently. [Community FAQ](https://useneptune.org/faq/) and [developer response to a transfer error](https://talk.neptune.cash/t/recovery-of-npt-tokens-sent-to-npt-contract-address/209) explain why to separate it. Public Base activity does not inherit Neptune privacy. Avoid linking identities across networks. Keep each price feed distinct, with venue and timestamp. If unavailable show “Price unavailable”.
4. **Mining.** Evaluate [Clore marketplace API](https://docs.clore.ai/developers/cli-sdk) and [permitted workloads](https://docs.clore.ai/help/faq). [RentGPUPower](https://rentgpupower.com/guides/no-crypto-mining-on-rented-gpus) excludes mining from its Compute API. Only consider individually opted-in marketplace hosts and an explicitly permitted commercial arrangement. [Lentern](https://talk.neptune.cash/t/lentern-is-live-mine-neptune-without-a-traditional-pool/403) is a candidate to evaluate, with no partnership assumed. Verify miner integrity, payout destination, service fees, cancellation, reconnection and independent wallet evidence before any paid pilot.

## Mobile release checks

- [Google Play](https://support.google.com/googleplay/android-developer/answer/13607354?hl=en-GB) allows remote mining management and prohibits on-device mining. Check financial-feature declarations, [wallet rules by market](https://support.google.com/googleplay/android-developer/answer/16329703?hl=en) and billing treatment before submission.
- [Apple §3.1.5](https://developer.apple.com/app-store/review/guidelines/) requires organisational enrolment for wallet apps and off-device mining. Review exchange availability, licensing and purchase rules. No token rewards for tasks, referrals or social sharing.
- Disable features per territory if eligibility is uncertain. Obtain qualified review before enabling real funds or commercial promotions. A store rule permitting a category does not guarantee acceptance.

## TrustOTC review

22 December 2026 · Public page only. No account, deposit, trade or withdrawal tested.

[TrustOTC](https://trustotc.space/) shows a public NPT/USDT order book and requires sign-in to trade. It names BEP-20 USDT and matches NPT deposits by distinct amounts. The displayed fees were 0.50% on deposit, 0.50% on withdrawal and 0.00% on the buyer’s incoming NPT. Check the applicable asset, minimum and network cost for each leg. In one snapshot, the best displayed bid was 0.10 and the lowest ask 0.40 USDT per NPT. This is historical evidence of a wide spread. Never use the midpoint as an executable quote.

Treat this as an external venue candidate. The reviewed page did not establish integration rights, a supported API, audited custody, dispute terms, region coverage or native NFT settlement. Ask for written terms, depth and timestamp semantics, sandbox credentials, withdrawal limits, refunds and handling of late or duplicate equal deposits. Test outage and partial fills. Keep secrets and identifiers out of the public app. BEP-20 USDT is separate from Base and native Neptune. Do not route a user automatically or release funds on an amount match alone.

## GPU catalogue experiment · 0.4

[Adapter](../mining/market.cjs) · [Offline examples](../tests/mining.test.cjs) · [Clore API schema](https://docs.clore.ai/developers/cli-sdk)

Run `node --test tests/mining.test.cjs`. This uses a fabricated response and requires no account. The browser and APK have no access to this module. A future operator can call `readClore` from a separate Node process with a protected credential. It makes one authenticated marketplace GET, refuses redirects and limits the response to 4 MiB. There is no order or cancellation method.

The adapter keeps the GPU label, maximum rental hours and on-demand BTC price expressed in satoshis. It ignores spot bids, host identity and location. An available NVIDIA listing proves neither permission to mine nor compatibility with a Neptune guesser. The API example alone does not establish the time basis of that price. Never pass a raw listed price into the daily model.

**Example budget.** Suppose the confirmed daily rate is 1,001 sats, the chosen run is six hours and the total additional charge is 10 sats. Round the prorated amount up to 251 sats. The simulated total is 261 sats. A cap of 260 fails. This example assumes continuous proration. It says nothing about actual minimum charges, taxes or yield.

| Before a paid pilot | Evidence required |
|---|---|
| Permission | Provider and host allow this specific mining workload. Exclude RentGPUPower Compute under its [terms](https://rentgpupower.com/privacy). |
| Quote | Validate the authenticated response, rate period, billing increments, minimum, fees, expiry and refund rules against an invoice or sandbox. |
| Limit | Prove a provider-enforced deadline and spending cap with automatic renewal off, including during a client outage. Reconcile an ambiguous order before any retry. |
| Performance | Measure accepted work, rejected work, uptime and actual cost on a specific GPU. Never project guaranteed NPT from a timer. |
| Payout | Confirm the destination and match an independent native wallet receipt. If paid directly, show **View in wallet**. Only show **Send to wallet** for a confirmed, withdrawable provider balance. |
