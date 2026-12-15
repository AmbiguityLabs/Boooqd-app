#!/usr/bin/env bash
set -euo pipefail

# Builds `libboooqd_core.so` for all 4 Android ABIs using cargo-ndk
# Prerequisites:
#   rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android
#   cargo install cargo-ndk
#   export ANDROID_NDK_HOME=$ANDROID_SDK_ROOT/ndk/<version>

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="${SCRIPT_DIR}/../../app/src/main/jniLibs"

mkdir -p "${OUT_DIR}"

cargo ndk \
  -t arm64-v8a \
  -t armeabi-v7a \
  -t x86_64 \
  -t x86 \
  -o "${OUT_DIR}" \
  build --manifest-path "${SCRIPT_DIR}/Cargo.toml" --release

echo "Built libboooqd_core.so for all Android ABIs into ${OUT_DIR}"
