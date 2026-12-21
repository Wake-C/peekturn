---
status: accepted
---

# Single Upload Signing Key Continuity and Atomic GitHub Release Publication

All production builds of `app.peekturn.reader`—both local test APKs (`./tools/local-release.sh`, `./tools/release.sh`) and GitHub Actions release APKs—must be signed with the single external upload keystore (`~/.config/peekturn/peekturn-upload.jks`, SHA-256 certificate digest `cdd2c4fb1d83f3041ac3c5c4b08dc85214313abe72bfc977cd584713d3ecbbc2`) with credentials stored only in macOS Keychain (`com.peekturn.reader.upload-key`, account `upload`) or GitHub Actions secrets. Public GitHub releases are published strictly by pushing the reviewed `main` commit and its matching annotated `v*` tag atomically via `./tools/release.sh github <tag>`.

## Considered Options

- **Separate local debug/adhoc signing key vs. CI release key**: Rejected because signature mismatches prevent in-place updates over installed production builds and tempt unsafe app uninstalls that destroy user reading data.
- **Separate `git push origin main` and `git push origin vX.Y.Z` commands**: Rejected because partial pushes can trigger release workflows on an unreviewed or unpushed commit.

## Consequences

- `tools/local-release.sh` verifies the exact `cdd2c4fb...` signer digest and non-debuggable flag on every local production APK; `tools/lib/signed-gradle.sh` fails loudly with the Keychain service name and `security` exit status on lookup errors (`tools/tests/test_local_release.py`).
- When local unit tests and API 35 emulator E2E checks have already passed on the exact reviewed commit, avoid redundant full local test re-runs immediately before pushing for GitHub release packaging (recorded owner preference, 2026-12-20; `.github/workflows/release.yml` still enforces its own CI gates).
