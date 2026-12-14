# PrimmGram development log

## 2026-12-14: Phase 1 research and Phase 2 foundation

**Done**
- Inspected the target repository: one unrelated file (`index.html .rtf`, an "NFT BOBRS" web page
  mock-up). Left untouched pending the owner's decision.
- Inspected upstream Telegram for Android 13.4.6 and wrote [RESEARCH_REPORT.md](RESEARCH_REPORT.md).
- Imported upstream unmodified (one commit, with all 28 submodule pins).
- Foundation: package `com.primmgram.messenger`; API credentials and signing keys from secrets
  only; official-only integrations disabled as upstream instructs forks; own Android account type
  and contact MIME types so PrimmGram can coexist with the official app; name "PrimmGram"; original
  launcher icon (adaptive + themed + legacy bitmaps); Telegram's Firebase config no longer used.
- GitHub Actions workflow that builds an arm64 debug APK and uploads it as an artifact.

**Verified**
- Gradle configuration and Java compilation of `:TMessagesProj` and `:TMessagesProj_App`
  locally: see the result recorded below.

**Not verified yet**
- Full APK build (native code): needs GitHub Actions; this sandbox cannot reach
  `chromium.googlesource.com` (two submodules).
- Installing and signing in on a device.

**Blocked**
- Pushing to GitHub: the Claude GitHub App has no write access to `NFT-BOBRS/nft-bobrs` (HTTP 403).
