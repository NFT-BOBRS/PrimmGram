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

## 2026-12-14: Phase 3 Russian localization and the four main tabs

| File | Change |
|---|---|
| `buildSrc/.../plugin/TelegramBuildAppPlugin.kt`, `TelegramBuildPlugin.kt` | String inputs are `strings*.xml` instead of only `strings.xml`, so `strings_primmgram.xml` goes through the same localization pipeline (bundled assets, stable ids) |
| `TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java` | Russian is applied (and saved like a user choice) when no language has been chosen yet; a saved choice is never replaced. `AppName`/`AppNameBeta` always come from the bundled strings, never from a downloaded language pack |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | New `newsTabShown()`: News needs Telegram's `news_feed` offer **and** the user's opt-in; `callsTabShown()` uses it |
| `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java` | Tab labels from PrimmGram strings (Чаты, Контакты, Настройки, Профиль in Russian; upstream labels in languages PrimmGram does not translate); News tab opt-in: "Show News tab" in the Contacts tab's long-press menu when Telegram offers News, "News settings" / "Hide News tab" on the News tab's long press |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | Channel News controls follow the opt-in News tab |
| `TMessagesProj/src/main/java/org/telegram/ui/CallLogActivity.java` | "Show in main tabs" for Calls follows the opt-in News tab |

New PrimmGram files: `TMessagesProj/src/main/java/com/primmgram/PrimmGramSettings.java`,
`PrimmGramStrings.java`, `TMessagesProj/src/main/res/values/strings_primmgram.xml`,
`TMessagesProj/src/main/res/values-ru/strings_primmgram.xml`, `docs/REPOSITORY_MIGRATION.md`.
