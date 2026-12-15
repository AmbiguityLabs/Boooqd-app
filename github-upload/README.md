# GitHub Release & Environment Kit

## Automatic Setup (Recommended)
Everything is **already wired into the project root** (`/.github/workflows/release-apk.yml`):
1. Export or push this project from AI Studio to GitHub.
2. GitHub Actions automatically uses all built-in env defaults and builds + signs the release APK into **Releases** on every push to `main`/`master` or `v*` tag (no manual secrets required).

## Files in this folder
- `.github/workflows/release-apk.yml` — Workflow file (identical to root `/.github/workflows/release-apk.yml`). Upload its `.github` folder to a repository root if you are adding the workflow manually to another repo.
- `.env.defaults` — All public environment variables (`GOOGLE_WEB_CLIENT_ID`, `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY`, `VITE_WORKER_URL`, `VITE_TURNSTILE_SITEKEY`, etc.) already defaulted in the workflow.
- `setup-github-env.sh` — Optional script using `gh` CLI to push variables from `.env.defaults` and (optionally) your own `.jks` signing keystore (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) to GitHub Secrets.
