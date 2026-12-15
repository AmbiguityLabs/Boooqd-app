#!/usr/bin/env bash
set -euo pipefail

# One-shot environment setup for GitHub Actions release APK builds.
# Uses GH_TOKEN or GITHUB_TOKEN from your environment (never hardcode tokens in files),
# or an existing `gh auth login` session.

REPO="${1:-}"
MODE="${2:-}"
EXTRA_FLAG="${3:-}"

if [[ -z "${REPO}" ]]; then
  echo "Usage:"
  echo "  GH_TOKEN=<your_new_pat> $0 <owner/repo> --generate-keystore [--trigger]"
  echo "  GH_TOKEN=<your_new_pat> $0 <owner/repo> path/to/my-upload-key.jks [--trigger]"
  echo "  GH_TOKEN=<your_new_pat> $0 <owner/repo> [--trigger]"
  exit 1
fi

if ! command -v gh >/dev/null 2>&1; then
  echo "GitHub CLI (gh) is required. Install from https://cli.github.com/" >&2
  exit 1
fi

if [[ -z "${GH_TOKEN:-}" && -n "${GITHUB_TOKEN:-}" ]]; then
  export GH_TOKEN="${GITHUB_TOKEN}"
fi

if [[ -z "${GH_TOKEN:-}" ]] && ! gh auth status >/dev/null 2>&1; then
  echo "Set GH_TOKEN (or GITHUB_TOKEN) in your environment, or run 'gh auth login' first." >&2
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "Syncing public variables from ${SCRIPT_DIR}/.env.defaults to ${REPO}..."
while IFS='=' read -r key value; do
  [[ -z "${key}" || "${key}" =~ ^# ]] && continue
  gh variable set "${key}" --repo "${REPO}" --body "${value}"
done < "${SCRIPT_DIR}/.env.defaults"

TRIGGER_WORKFLOW="false"
if [[ "${MODE}" == "--trigger" || "${EXTRA_FLAG}" == "--trigger" ]]; then
  TRIGGER_WORKFLOW="true"
fi

if [[ "${MODE}" == "--generate-keystore" ]]; then
  OUT_KEYSTORE="./boooqd-upload-key.jks"
  if [[ -f "${OUT_KEYSTORE}" ]]; then
    echo "Keystore ${OUT_KEYSTORE} already exists; reusing it instead of overwriting."
  fi

  if [[ -n "${KEYSTORE_PASSWORD:-}" ]]; then
    STORE_PASS="${KEYSTORE_PASSWORD}"
  elif [[ "${AUTO_GENERATE_PASSWORD:-0}" == "1" ]]; then
    STORE_PASS="$(openssl rand -base64 18 | tr -d '/+=' | head -c 20)"
    echo "Generated random keystore password (save this with ${OUT_KEYSTORE}): ${STORE_PASS}"
  else
    read -rsp "Create a STORE_PASSWORD (min 6 chars): " STORE_PASS; echo
  fi

  if [[ ${#STORE_PASS} -lt 6 ]]; then
    echo "STORE_PASSWORD must be at least 6 characters." >&2
    exit 1
  fi
  KEY_PASS="${KEYSTORE_KEY_PASSWORD:-${STORE_PASS}}"

  if [[ ! -f "${OUT_KEYSTORE}" ]]; then
    keytool -genkeypair -noprompt \
      -keystore "${OUT_KEYSTORE}" \
      -storetype PKCS12 \
      -keyalg RSA \
      -keysize 2048 \
      -validity 10000 \
      -alias upload \
      -storepass "${STORE_PASS}" \
      -keypass "${KEY_PASS}" \
      -dname "CN=boooqd, OU=Mobile, O=boooqd, L=Dhaka, S=Dhaka, C=BD"
  fi

  base64 < "${OUT_KEYSTORE}" | tr -d '\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo "${REPO}"
  printf '%s' "${STORE_PASS}" | gh secret set STORE_PASSWORD --repo "${REPO}"
  printf '%s' "${KEY_PASS}" | gh secret set KEY_PASSWORD --repo "${REPO}"
  echo "Uploaded persistent signing secrets to ${REPO}. Keep ${OUT_KEYSTORE} backed up safely (gitignored)."
elif [[ -n "${MODE}" && "${MODE}" != "--trigger" ]]; then
  if [[ ! -f "${MODE}" ]]; then
    echo "Keystore file not found: ${MODE}" >&2
    exit 1
  fi
  if [[ -n "${KEYSTORE_PASSWORD:-}" ]]; then
    STORE_PASS="${KEYSTORE_PASSWORD}"
  else
    read -rsp "Enter STORE_PASSWORD: " STORE_PASS; echo
  fi
  KEY_PASS="${KEYSTORE_KEY_PASSWORD:-${STORE_PASS}}"

  base64 < "${MODE}" | tr -d '\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo "${REPO}"
  printf '%s' "${STORE_PASS}" | gh secret set STORE_PASSWORD --repo "${REPO}"
  printf '%s' "${KEY_PASS}" | gh secret set KEY_PASSWORD --repo "${REPO}"
  echo "Uploaded signing secrets from ${MODE} to ${REPO}."
else
  echo "Skipped keystore upload; GitHub Actions will auto-generate an ephemeral upload key per build."
fi

if [[ "${TRIGGER_WORKFLOW}" == "true" ]]; then
  echo "Triggering release-apk.yml on ${REPO}..."
  gh workflow run release-apk.yml --repo "${REPO}"
fi

echo "Done!"
