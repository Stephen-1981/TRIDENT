# TRIDENT development

Keep GitHub documentation current with each product change. Follow the [documentation checklist](CONTRIBUTING.md#keep-documentation-in-sync) and update [release notes](CHANGELOG.md) for user-visible changes. Distinguish the public simulation from proposed integrations and verified native behaviour.

For app changes, run `node build.cjs` and `node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs` from the repository root. Report what passed, what failed and what remains untested.

## Mobile UX

Keep everyday tasks short. Prefer one primary action per screen, explicit success and a clear next step. Count taps from the user's starting screen. Explain any added step in terms of user safety or a real dependency. Keep developer tools, file pickers and diagnostics out of normal onboarding. Hide unavailable controls and explain blockers in plain language. Preserve explicit consent, backup verification, payment review and protected wallet screens. See the [mobile plan](docs/MOBILE-PLAN.md#mobile-interaction-guidelines).
