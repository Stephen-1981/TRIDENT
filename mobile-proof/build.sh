#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test "$(git -C upstream rev-parse HEAD)" = ebfeacf388ebaae1b48bf5e71dc26595e70de749
sdk="${ANDROID_HOME:?}"
"$sdk/cmdline-tools/latest/bin/sdkmanager" "ndk;27.2.12479018"
toolchain="$sdk/ndk/27.2.12479018/toolchains/llvm/prebuilt/linux-x86_64/bin"
rustup target add x86_64-linux-android
export CC_x86_64_linux_android="$toolchain/x86_64-linux-android26-clang"
export CXX_x86_64_linux_android="$toolchain/x86_64-linux-android26-clang++"
export AR_x86_64_linux_android="$toolchain/llvm-ar"
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$CC_x86_64_linux_android"
mkdir -p upstream/neptune-rpc/api/examples
cp mobile-proof/proof.rs upstream/neptune-rpc/api/examples/trident_mobile_proof.rs
(cd upstream && cargo build --locked -p neptune-rpc-api --example trident_mobile_proof --target x86_64-linux-android)
test -z "$(git -C upstream diff --name-only -- Cargo.lock)"
"$toolchain/llvm-readelf" -h upstream/target/x86_64-linux-android/debug/examples/trident_mobile_proof
