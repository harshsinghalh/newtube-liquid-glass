#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to the NDK r27d directory}"
case "$(uname -s)" in
    Linux) host=linux-x86_64 ;;
    Darwin) host=darwin-x86_64 ;;
    *) echo 'Use a Linux or macOS build host.' >&2; exit 1 ;;
esac
export RUSTFLAGS="${RUSTFLAGS:-} -C link-arg=-Wl,-z,max-page-size=16384"
build() {
    local target=$1 abi=$2 clang=$3
    local key="CARGO_TARGET_$(echo "$target" | tr '[:lower:]-' '[:upper:]_')_LINKER"
    export "$key=$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$host/bin/${clang}24-clang"
    cargo build --release --locked --target "$target"
    mkdir -p "libs/$abi"
    cp "target/$target/release/libyuno_core.so" "libs/$abi/"
}
build aarch64-linux-android arm64-v8a aarch64-linux-android
build armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi
build x86_64-linux-android x86_64 x86_64-linux-android
build i686-linux-android x86 i686-linux-android
