# GitHub Release & Environment Kit

## One-Command Token Setup (Using `GH_TOKEN` Env Var)
Never hardcode your GitHub token in files. After pushing the project from AI Studio to GitHub, run this once with a fresh token that has `repo` and `workflow` scope:

```bash
GH_TOKEN="your_new_github_token" AUTO_GENERATE_PASSWORD=1 \
  ./github-upload/setup-github-env.sh <owner/repo> --generate-keystore --trigger
```

What this does automatically:
1. Syncs all variables from `.env.defaults` to GitHub Actions Variables.
2. Generates a persistent release keystore (`boooqd-upload-key.jks`, ignored by `.gitignore`) and uploads `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to GitHub Secrets so future APK updates install over old ones without conflicts.
3. Triggers `release-apk.yml` to build and publish your release APK under **Releases**.

## Automatic Versioning & Zero-Config Fallback
- **Version numbers (`versionCode` / `versionName`)**: Every GitHub Actions build automatically increments `versionCode` using `github.run_number` and derives `versionName` from your git tag (e.g., `v1.2.0` -> `1.2.0`) or `1.0.<run_number>`.
- **Zero-secret fallback**: Even if you skip `setup-github-env.sh` and just push from AI Studio to GitHub, `/.github/workflows/release-apk.yml` already defaults all public env values and generates an ephemeral upload keystore automatically.

## Files in this folder
- `.github/workflows/release-apk.yml` — Ready-to-use GitHub Actions workflow (identical to root `/.github/workflows/release-apk.yml`).
- `.env.defaults` — Public environment variable defaults already wired into the workflow.
- `setup-github-env.sh` — Token-authenticated setup script (`GH_TOKEN` / `GITHUB_TOKEN`) for syncing variables, uploading keystore secrets, and triggering a release build.
