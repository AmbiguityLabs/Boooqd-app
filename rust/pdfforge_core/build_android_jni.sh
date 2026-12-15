#!/usr/bin/env bash
set -euo pipefail

# Cross-compiles libpdfforge_core.so for Android ABIs into app/src/main/jniLibs/
# Prerequisites:
#   1. rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
#   2. cargo install cargo-ndk
#   3. ANDROID_NDK_HOME set to your Android NDK installation path

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
JNILIBS_DIR="${PROJECT_ROOT}/app/src/main/jniLibs"

mkdir -p "${JNILIBS_DIR}"

echo "Building PdfForge Rust Native Core (release) for Android ABIs..."
cd "${SCRIPT_DIR}"
cargo ndk \
  -t arm64-v8a \
  -t armeabi-v7a \
  -t x86_64 \
  -o "${JNILIBS_DIR}" \
  build --release

echo "Done! Native libraries written to: ${JNILIBS_DIR}"
ls -lh "${JNILIBS_DIR}"/*/libpdfforge_core.so
