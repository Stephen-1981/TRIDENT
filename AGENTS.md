# TRIDENT development

Keep GitHub documentation current with each product change. Follow the [documentation checklist](CONTRIBUTING.md#keep-documentation-in-sync) and update [release notes](CHANGELOG.md) for user-visible changes. Distinguish the public simulation from proposed integrations and verified native behaviour.

For app changes, run `node build.cjs` and `node --test work/test.cjs work/receipts.test.cjs tests/offline.test.cjs` from the repository root. Report what passed, what failed and what remains untested.
