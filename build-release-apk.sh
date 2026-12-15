#!/usr/bin/env bash
set -euo pipefail

# Zero-variable, update-safe release APK builder for boooqd
# Uses the repo's consistent upload keystore (release-upload-key.jks.base64) so every
# APK preserves com.aistudio.pdfforge.qrmxvt signing identity and updates cleanly in-place.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "${ROOT_DIR}"

OUT_DIR="${ROOT_DIR}/.build-outputs"
mkdir -p "${OUT_DIR}"

if [[ ! -f "${ROOT_DIR}/debug.keystore" && -f "${ROOT_DIR}/debug.keystore.base64" ]]; then
  tr -d '[:space:]' < "${ROOT_DIR}/debug.keystore.base64" | base64 --decode > "${ROOT_DIR}/debug.keystore"
fi

KEYSTORE_FILE="${KEYSTORE_PATH:-${OUT_DIR}/release-upload-key.jks}"
if [[ -z "${KEYSTORE_PATH:-}" ]]; then
  if [[ ! -f "${ROOT_DIR}/release-upload-key.jks.base64" ]]; then
    echo "Missing release-upload-key.jks.base64 at repo root." >&2
    exit 1
  fi
  tr -d '[:space:]' < "${ROOT_DIR}/release-upload-key.jks.base64" | base64 --decode > "${KEYSTORE_FILE}"
fi

STORE_PASS="${STORE_PASSWORD:-boooqd-upload-2026-x9K4mQ}"
KEY_PASS="${KEY_PASSWORD:-${STORE_PASS}}"

if [[ -n "${1:-}" ]]; then
  VC="${1}"
elif [[ -n "${VERSION_CODE:-}" ]]; then
  VC="${VERSION_CODE}"
elif command -v git >/dev/null 2>&1 && git rev-parse --git-dir >/dev/null 2>&1; then
  VC="$(git rev-list --count HEAD 2>/dev/null || echo 1)"
else
  VC="1"
fi

VN="${VERSION_NAME:-1.0.${VC}}"

export KEYSTORE_PATH="${KEYSTORE_FILE}"
export STORE_PASSWORD="${STORE_PASS}"
export KEY_PASSWORD="${KEY_PASS}"

echo "Building boooqd (com.aistudio.pdfforge.qrmxvt) v${VN} (versionCode=${VC})..."
chmod +x "${ROOT_DIR}/gradlew"
"${ROOT_DIR}/gradlew" :app:assembleRelease --no-daemon \
  -PVERSION_CODE="${VC}" \
  -PVERSION_NAME="${VN}"

APK_SRC="${ROOT_DIR}/app/build/outputs/apk/release/app-release.apk"
if [[ ! -f "${APK_SRC}" ]]; then
  echo "Release APK was not generated at ${APK_SRC}" >&2
  exit 1
fi

APK_DEST="${OUT_DIR}/boooqd-v${VN}-release.apk"
cp "${APK_SRC}" "${APK_DEST}"
echo "Release APK ready: ${APK_DEST}"
