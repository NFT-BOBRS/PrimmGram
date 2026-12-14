# Changes to upstream Telegram files

PrimmGram is based on Telegram for Android **13.4.6 (7421)**, upstream commit
[`4a0740d`](https://github.com/TelegramMessenger/Telegram-Android/commit/4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7),
imported unmodified in its own commit. This file lists every upstream file PrimmGram changes,
as required by GPL v2 §2(a) and to make future upstream merges predictable. Each modified file
also carries a dated "PrimmGram" notice at the top. New files (PrimmGram's own) are listed
separately.

## 2026-12-14: Phase 2 foundation

| File | Change |
|---|---|
| `settings.gradle` | Build only `:TMessagesProj`, `:TMessagesProj_App`, `:TMessagesProj_AppTests` (Huawei, HockeyApp, Standalone modules kept on disk, not built) |
| `build.gradle` | Removed Huawei Maven repository and AGConnect plugin (only the Huawei module used them) |
| `gradle.properties` | `APP_PACKAGE=com.primmgram.messenger` |
| `README.md` | Moved verbatim to `README.telegram.md`; new PrimmGram README |
| `.gitignore` | Ignore keystores and local build outputs |
| `TMessagesProj/build.gradle` | API credentials and update URL as `BuildConfig` fields; configurable ABIs; optional ccache; Telegram's `google-services` plugin no longer applied |
| `TMessagesProj_App/build.gradle` | Signing from secrets (not the committed dummy keystore); debug suffix `.dev`; configurable ABIs; Firebase only with PrimmGram's own `google-services.json` |
| `TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java` | `APP_ID`/`APP_HASH` from build config; SafetyNet key removed; update URL; passkeys and Firebase phone-number verification off ("works only on official app ids, disable on your forks") |
| `TMessagesProj/src/main/java/org/telegram/messenger/ContactsController.java` | Own Android account type and contact MIME types; contact-row labels say PrimmGram |
| `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | Own contact MIME types |
| `TMessagesProj/src/main/AndroidManifest.xml` | Own contact MIME types in intent filters |
| `TMessagesProj/src/main/res/xml/auth.xml`, `sync_contacts.xml`, `contacts.xml`, `auth_menu.xml` | Own account type / MIME types; account settings open PrimmGram |
| `TMessagesProj/src/main/res/values*/strings.xml` (10 files) | `AppName` = PrimmGram, `AppNameBeta` = PrimmGram Dev |
| `TMessagesProj/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` | Point to PrimmGram icon layers |
| `TMessagesProj/src/main/res/mipmap-*/ic_launcher.png`, `ic_launcher_round.png`, `drawable-*/ic_launcher_dr.webp` | Replaced with PrimmGram icon bitmaps |

New PrimmGram files: `gradle/primmgram.gradle`, `.github/workflows/build-apk.yml`,
`TMessagesProj/src/main/java/com/primmgram/PrimmGramConfig.java`,
`TMessagesProj/src/main/res/drawable-anydpi-v26/primm_icon_*.xml`, `docs/*`, `README.md`.
