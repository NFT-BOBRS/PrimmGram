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

**Verified (locally, without the native build)**
- Gradle configures all projects with the PrimmGram changes; the missing-credentials, signing
  and Firebase warnings print as intended.
- `:TMessagesProj:compileDebugJavaWithJavac` and `:TMessagesProj_App:compileAfatDebugJavaWithJavac`
  succeed (0 errors). `BuildConfig` contains `PRIMMGRAM_API_ID`, `PRIMMGRAM_API_HASH`,
  `PRIMMGRAM_UPDATE_URL`.
- `processAfatDebugMainManifest` / `processAfatDebugResources` succeed (icon vectors, XML and
  manifest are valid). Merged manifest: package `com.primmgram.messenger.dev`, all app providers
  under that package, contact MIME types `vnd.com.primmgram.messenger.android.*`.
- Note: the first attempt failed with HTTP 429 (Maven Central rate limit in this sandbox); a
  retry with lower parallelism succeeded. Local builds also auto-installed NDK 28.2.13676358,
  which media3 needs (the CI workflow installs it explicitly).

**Not verified yet**
- Full APK build (native code): needs GitHub Actions; this sandbox cannot reach
  `chromium.googlesource.com` (two submodules).
- Installing and signing in on a device.

**Blocked**
- Pushing to GitHub: the Claude GitHub App has no write access to `NFT-BOBRS/nft-bobrs` (HTTP 403).
