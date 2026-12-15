#!/usr/bin/env bash
set -euo pipefail

# Optional helper: syncs .env.defaults to GitHub Actions Variables
# and optionally uploads your permanent Android signing keystore to GitHub Secrets.
# Requires GitHub CLI (`gh auth login`).

REPO="${1:-}"
KEYSTORE_FILE="${2:-}"

if [[ -z "${REPO}" ]]; then
  echo "Usage: $0 <owner/repo> [path/to/my-upload-key.jks]"
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "Syncing public variables from ${SCRIPT_DIR}/.env.defaults to ${REPO}..."
while IFS='=' read -r key value; do
  [[ -z "${key}" || "${key}" =~ ^# ]] && continue
  gh variable set "${key}" --repo "${REPO}" --body "${value}"
done < "${SCRIPT_DIR}/.env.defaults"

if [[ -n "${KEYSTORE_FILE}" ]]; then
  if [[ ! -f "${KEYSTORE_FILE}" ]]; then
    echo "Keystore file not found: ${KEYSTORE_FILE}" >&2
    exit 1
  fi
  read -rsp "Enter STORE_PASSWORD: " STORE_PASS; echo
  read -rsp "Enter KEY_PASSWORD (press Enter if same as STORE_PASSWORD): " KEY_PASS; echo
  KEY_PASS="${KEY_PASS:-${STORE_PASS}}"

  base64 < "${KEYSTORE_FILE}" | tr -d '\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo "${REPO}"
  printf '%s' "${STORE_PASS}" | gh secret set STORE_PASSWORD --repo "${REPO}"
  printf '%s' "${KEY_PASS}" | gh secret set KEY_PASSWORD --repo "${REPO}"
  echo "Signing keystore secrets uploaded to ${REPO}."
else
  echo "No keystore provided; GitHub Actions will auto-generate an ephemeral upload key per release build."
fi

echo "Done!"
