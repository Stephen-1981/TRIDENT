#!/usr/bin/env bash
# Standalone developer compatibility probe, not an APK, no user inputs.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
test "$(git -C upstream rev-parse HEAD)" = ebfeacf388ebaae1b48bf5e71dc26595e70de749
sdk="${ANDROID_HOME:?Android SDK required}"
ndk="$sdk/ndk/27.2.12479018"
toolchain="$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin"
target=x86_64-linux-android
test -x "$toolchain/x86_64-linux-android26-clang"
export CC_x86_64_linux_android="$toolchain/x86_64-linux-android26-clang"
export CXX_x86_64_linux_android="$toolchain/x86_64-linux-android26-clang++"
export AR_x86_64_linux_android="$toolchain/llvm-ar"
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$CC_x86_64_linux_android"
rustup target add "$target"
mkdir -p upstream/neptune-wallet/examples
cp mobile-native/probe.rs upstream/neptune-wallet/examples/trident_android_probe.rs
cd upstream
cargo build --locked -p neptune-wallet --example trident_android_probe --target "$target"
test -x "target/$target/debug/examples/trident_android_probe"
"$toolchain/llvm-readelf" -h "target/$target/debug/examples/trident_android_probe"
