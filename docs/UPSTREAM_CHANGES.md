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

## 2026-12-15: Phase 4 Material 3 Expressive (design engine, first pass)

| File | Change |
|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java` | After `refreshThemeColors` builds a theme's colour table, the design engine maps it to the Material scheme; `getColor` returns the mapped colour (after theme animations, before the table). Only built-in themes; cloud and custom themes keep their colours |
| `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | `onConfigurationChanged` lets the design engine pick up new wallpaper colours (Material You) |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | New Settings entry "Оформление" / Appearance after Chat settings |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabView.java` | Material active indicator (pill behind the icon, spring animation) for main tabs; label below it |
| `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java` | The long-press drag selector is the Material indicator |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/color/impl/BlurredBackgroundProviderImpl.java` | Main tab bar reads as Material's surface container |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java` | 28dp dialog shape (programmatic container keeping the nine-patch padding), 24sp title |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java` | 16dp menu shape with a soft shadow |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarMenuSubItem.java` | First/last row ripples follow the menu corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/recorder/ButtonWithCounterView.java` | Fully rounded buttons by default |

Every change above is conditional on the Material 3 Expressive design system (the default) or, for
colours, on a Material colour source; with "Telegram theme colours" the theme's own colours apply.

New PrimmGram files: `TMessagesProj/src/main/java/com/primmgram/design/*` (design engine),
`TMessagesProj/src/main/java/com/primmgram/ui/*` (Appearance screen, swatches, theme mode,
surface drawable), `TMessagesProj/src/main/res/drawable/primm_settings_design.xml`,
`TMessagesProj/src/test/java/com/primmgram/design/DesignColorTest.java`, `docs/DESIGN_ENGINE.md`.

## 2026-12-15: Permanent APK signing

| File | Change |
|---|---|
| `TMessagesProj_App/build.gradle` | Fails when `PRIMMGRAM_REQUIRE_SIGNING=true` (set by CI) and no PrimmGram keystore is given, or when the keystore path does not exist |

PrimmGram files: `.github/workflows/build-apk.yml` (signing secrets required except for fork pull
requests; keystore checked before the build; `apksigner` verification and fingerprint pinning
after it), `scripts/create-signing-key.sh`, `signing/certificate-sha256.txt`, `docs/SIGNING.md`,
`.gitignore`.
