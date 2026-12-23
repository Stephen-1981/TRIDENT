#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test "$(git -C upstream rev-parse HEAD)" = ebfeacf388ebaae1b48bf5e71dc26595e70de749
sdk="${ANDROID_HOME:?}"
toolchain="$sdk/ndk/27.2.12479018/toolchains/llvm/prebuilt/linux-x86_64/bin"
export CC_x86_64_linux_android="$toolchain/x86_64-linux-android26-clang"
export CXX_x86_64_linux_android="$toolchain/x86_64-linux-android26-clang++"
export AR_x86_64_linux_android="$toolchain/llvm-ar"
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$CC_x86_64_linux_android"
# The preceding protected wallet build already added pinned JNI/Tokio/Rayon
# dependencies. This is a separate executable; do not edit dependencies again.
printf '\n[[example]]\nname = "trident_public_verify"\n' >> upstream/neptune-rpc/api/Cargo.toml
cp mobile-proof-transfer/verify.rs upstream/neptune-rpc/api/examples/trident_public_verify.rs
lock="$(mktemp)"; trap 'rm -f "$lock"' EXIT
cp upstream/Cargo.lock "$lock"
(cd upstream && cargo build --locked -p neptune-rpc-api --example trident_public_verify --target x86_64-linux-android)
cmp "$lock" upstream/Cargo.lock
"$toolchain/llvm-readelf" -h upstream/target/x86_64-linux-android/debug/examples/trident_public_verify
