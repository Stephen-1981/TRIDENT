#!/usr/bin/env bash
# Pinned local host verifier. Existing CI JNI build already prepared Tokio.
set -euo pipefail
cd "$(dirname "$0")/../.."
node sync-lab/owner-host-validation/marker-test.cjs
CORE=ebfeacf388ebaae1b48bf5e71dc26595e70de749
test "$(git -C upstream rev-parse HEAD)" = "$CORE"
if ! grep -Eq '^tokio[[:space:]]*=' upstream/neptune-rpc/api/Cargo.toml; then
  python3 sync-lab/chain-validation/prepare-deps.py
else
  grep -Fx 'tokio = { version = "=1.54.1", features = ["rt-multi-thread", "time"] }' upstream/neptune-rpc/api/Cargo.toml
fi
mkdir -p upstream/neptune-rpc/api/examples
cp sync-lab/owner-host-validation/verify.rs upstream/neptune-rpc/api/examples/trident_owner_full_block_verify.rs
lock="$(mktemp)";trap 'rm -f "$lock"' EXIT
cp upstream/Cargo.lock "$lock"
(cd upstream && cargo build --locked -j 3 -p neptune-rpc-api --example trident_owner_full_block_verify)
cmp "$lock" upstream/Cargo.lock
mkdir -p tools-bin
cp upstream/target/debug/examples/trident_owner_full_block_verify tools-bin/
test -x tools-bin/trident_owner_full_block_verify
echo TRIDENT_OWNER_PINNED_NATIVE_FULL_VERIFIER_BUILT
