# Changes to upstream Telegram files

PrimmGram is based on Telegram for Android **13.5.0 (7494)**, upstream commit
[`6121048`](https://github.com/TelegramMessenger/Telegram-Android/commit/6121048fa20114a8a44534ffad0758a5587be63d),
since 2027-01-01. It was applied on top of PrimmGram in one commit, together with the changes listed under that date.
Before that the base was 13.4.6 (7421), upstream commit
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

## 2026-12-15: Material 3 Expressive redesign (milestones A to G)

Every change below applies only under the Material 3 Expressive design system; otherwise the code
path is upstream's. See `docs/REDESIGN.md` for the screen-by-screen status.

| File | Change |
|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/IntroActivity.java` | Material welcome screen: PrimmGram illustration instead of the GL animation, PrimmGram first page, Material type, page indicator, button, language switch, theme toggle |
| `TMessagesProj/src/main/java/org/telegram/ui/LoginActivity.java` | Headline titles; the FAB arrow takes the FAB's icon colour |
| `TMessagesProj/src/main/java/org/telegram/ui/CodeFieldContainer.java` | Filled tonal code boxes with a focus outline, larger boxes and digits |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentFloatingButton.java` | Material FAB (rounded square, primary container, elevation 3) |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` | Optional selector insets |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | Inset rounded pressed state; 56dp FAB with the stories button centred above it |
| `TMessagesProj/src/main/java/org/telegram/ui/ContactsActivity.java` | Inset rounded pressed state; 56dp FAB |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentSearchField.java` | Material search bar colours |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/MessageDrawable.java` | Bubbles without a tail (`generateMaterialPath`) |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | Send and voice buttons rest as rounded squares |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java` | Sheet surface with 28dp top corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/RadialProgressView.java` | M3E loading indicator for indeterminate spinners of 24dp or more |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | Tonal round icon containers and Material row heights in the main settings |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ProfileActionsView.java` | Connected button group |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/Switch.java` | Material 3 switch |

New PrimmGram files: `com/primmgram/design/ShapeMath.java`, `SpringCurve.java`, `SpringValue.java`;
`com/primmgram/ui/ExpressiveShapeDrawable.java`, `LoadingIndicatorDrawable.java`,
`ExpressiveButton.java`, `PageIndicatorView.java`, `WelcomeHeroView.java`; changes to
`SurfaceDrawable.java` (top corners only); `res/drawable/primm_mark.xml`; the strings
`PrimmWelcomeTitle` and `PrimmWelcomeMessage` (English and Russian); tests `ShapeMathTest`,
`SpringCurveTest`, `SpringValueTest`; `docs/REDESIGN.md`, `docs/CHANGELOG.md`.

## 2026-12-15: PrimmGram identity and motion (creative pass)

| File | Change |
|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabView.java` | Main tabs draw PrimmGram's glyphs (`PrimmTabIconDrawable`) in place of the Lottie icons, under Material |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogsEmptyCell.java` | PrimmGram illustrations in place of the Lottie mascot, under Material |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | Scroll-responsive header (`drawMaterialHeader`), under Material |
| `TMessagesProj/src/main/res/values-v31/styles.xml`, `values-night/styles.xml` | Launch splash icon `primm_splash`; dark splash background `#17151c` |

Resource overrides (Telegram's files are not modified): 45 icons in `res/drawable-anydpi/` take
precedence over Telegram's icons of the same names. New PrimmGram files: `com/primmgram/ui/PrimmGlyphs.java`,
`PrimmTabIconDrawable.java`, `PrimmIllustrationDrawable.java`, `MotionPolicy.java`;
`res/drawable/primm_splash.xml`; `tools/primm_icons.py`, `tools/primm_splash.py`.

## 2026-12-16 to 2026-12-24: PrimmGram 1.0 and 1.1

Changes to upstream files after the creative pass. The dates are those of the commits that touched
each file. Style-dependent changes follow the selected design system; Classic keeps Telegram's look
where a file has no Classic variant of its own.

| File | Dates | Change |
|---|---|---|
| `TMessagesProj/src/main/java/androidx/recyclerview/widget/RecyclerView.java` | 2026-12-16 | Subclasses can tune fling friction |
| `TMessagesProj/src/main/java/org/telegram/messenger/ApplicationLoader.java` | 2026-12-16 to 2026-12-24 | Installs local crash diagnostics and window snow; keep-alive service on by default without Firebase; refraction on once for glass styles |
| `TMessagesProj/src/main/java/org/telegram/messenger/LiteMode.java` | 2026-12-23 | Power saver listeners may unregister while they are being called |
| `TMessagesProj/src/main/java/org/telegram/messenger/LocationController.java` | 2026-12-18 | Live location is not marked as read in ghost mode |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java` | 2026-12-16 | Text layout is rebuilt when the chat font changes |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 2026-12-16 to 2026-12-18 | Ghost mode suppresses online status, typing and read receipts; streak events |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java` | 2026-12-18 | Remote deletions can keep incoming private text in the opt-in ghost bin |
| `TMessagesProj/src/main/java/org/telegram/messenger/NotificationCenter.java` | 2026-12-16 to 2026-12-18 | PrimmGram events for streaks, bin, snow, appearance and chat titles |
| `TMessagesProj/src/main/java/org/telegram/messenger/NotificationsService.java` | 2026-12-24 | Runs in the foreground when Firebase push is not available |
| `TMessagesProj/src/main/java/org/telegram/messenger/UserConfig.java` | 2026-12-18 to 2026-12-24 | Refreshes the streak widget and the keep-alive service when an account changes |
| `TMessagesProj/src/main/java/org/telegram/messenger/camera/CameraController.java` | 2026-12-22 to 2026-12-24 | Opens Camera2 when selected and falls back to Camera1; portrait filter; waits for Camera2 to close |
| `TMessagesProj/src/main/java/org/telegram/messenger/camera/CameraSession.java` | 2026-12-22 to 2026-12-24 | Capture modes, 30/60 fps recording parameters and Camera2 routing |
| `TMessagesProj/src/main/java/org/telegram/messenger/camera/CameraView.java` | 2026-12-22 to 2026-12-23 | PRO panel, 30/60 fps and direct 4K/HDR recording, encoder fallbacks, safer renderer lifecycle |
| `TMessagesProj/src/main/java/org/telegram/tgnet/ConnectionsManager.java` | 2026-12-24 | Background connection on by default without Firebase |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java` | 2026-12-16 to 2026-12-20 | Style-dependent surfaces, corners and title font |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | 2026-12-16 | Screen transitions run on the frame clock with Material durations |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarMenuSubItem.java` | 2026-12-16 | Material text size, weight and inner corners |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java` | 2026-12-16 to 2026-12-17 | Style-dependent dialog buttons; window snow |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java` | 2026-12-16 | Window snow; ambient motion pauses during sheet animations |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/MessageDrawable.java` | 2026-12-17 to 2026-12-22 | Bubble shapes and fills for each style and Studio setting |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/SimpleActionBar.java` | 2026-12-16 to 2026-12-20 | Style-dependent surfaces and corners |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java` | 2026-12-16 to 2026-12-20 | Glass, Prism and Pixel buttons; chat fonts |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/AppIconsSelectorCell.java` | 2026-12-16 to 2026-12-26 | Can list only PrimmGram launcher icons; the icon cells follow the theme |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/BotButton.java` | 2026-12-16 | Material button corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | 2026-12-17 | Sender names show the sender's chosen colour and badge |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java` | 2026-12-16 to 2026-12-26 | Chat rows for each style, streak counters, name colours and badges |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/HeaderCell.java` | 2026-12-20 | Style-dependent header font |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/PhotoAttachPhotoCell.java` | 2026-12-16 | Material thumbnail corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ProfileSearchCell.java` | 2026-12-16 | Material text size and no separators |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/SharedDocumentCell.java` | 2026-12-16 | Material thumbnail corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/SharedPhotoVideoCell2.java` | 2026-12-16 | Material tile corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextCell.java` | 2026-12-20 | Pixel style font |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextCheckCell.java` | 2026-12-16 to 2026-12-20 | Material row height; Pixel style font |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextSettingsCell.java` | 2026-12-16 to 2026-12-20 | Material row height and value size; Pixel style font |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2026-12-16 to 2026-12-20 | Ghost bin, streaks, per-chat wallpaper and expressive bubbles |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/AudioPlayerAlert.java` | 2026-12-16 | Material play button and cover corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/AvatarDrawable.java` | 2026-12-17 to 2026-12-20 | Gradient avatars and style-dependent initials |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/BitmapSectionsItemDecoration.java` | 2026-12-16 to 2026-12-20 | Segmented Material settings rows |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | 2026-12-16 to 2026-12-20 | Style-dependent composer corners and send button; chat font |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlert.java` | 2026-12-16 to 2026-12-23 | Material surfaces; optional sending of original photos |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlertPhotoLayout.java` | 2026-12-22 to 2026-12-23 | Full camera controls in chats; optional sending of original photos |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAvatarContainer.java` | 2026-12-16 to 2026-12-20 | Material text sizes and style-dependent title font |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/EmojiView.java` | 2026-12-16 | Material corners for search and panels |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/EmptyTextProgressView.java` | 2026-12-16 | Material empty-state text |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/FilterTabsView.java` | 2026-12-16 to 2026-12-17 | Material folder tab indicator |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentFloatingButton.java` | 2026-12-16 to 2026-12-17 | Extended button label that collapses on scroll; glass press motion |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentSearchField.java` | 2026-12-16 to 2026-12-17 | Style-dependent search field size, corners and colours |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/InstantCameraView2.java` | 2026-12-22 to 2026-12-23 | Round video timer, zoom steps, frame counter and capture mode fallbacks |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/OutlineTextContainerView.java` | 2026-12-16 | Filled Material text fields |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/Paint/RenderView.java` | 2026-12-23 | Renderer start and shutdown no longer race |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/PhotoFilterView.java` | 2026-12-23 | Filter presets |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ProfileActionsView.java` | 2026-12-17 | Liquid Glass action buttons |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/Reactions/CustomEmojiReactionsWindow.java` | 2026-12-16 | Material corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/Reactions/ReactionsLayoutInBubble.java` | 2026-12-16 | Material reaction chips |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` | 2026-12-16 | Tonal rows in flat lists; ambient motion pauses while scrolling |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ReplyMessageLine.java` | 2026-12-16 | Material reply corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ScrollSlidingTabStrip.java` | 2026-12-16 | Material tab indicator |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/SizeNotifierFrameLayout.java` | 2026-12-18 to 2026-12-19 | Hook for PrimmGram chat wallpapers |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/StickerEmptyView.java` | 2026-12-16 | Material empty-state title and button |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/Switch.java` | 2026-12-16 to 2026-12-22 | Material switches with icons; Pixel style switch |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/UndoView.java` | 2026-12-16 | Material corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ViewPagerFixed.java` | 2026-12-16 | Material page duration; ambient motion pauses while paging |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawable.java` | 2026-12-16 to 2026-12-20 | Material, Liquid Glass, Prism and Pixel surfaces |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/ChatInputViewsContainer.java` | 2026-12-16 to 2026-12-17 | Style-dependent composer shape |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabView.java` | 2026-12-16 to 2026-12-22 | Tab glyphs, fonts and hidden labels for every style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/poll/buttons/PollButtonDrawable.java` | 2026-12-16 | Material poll corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/voip/VoIPToggleButton.java` | 2026-12-16 | Material call buttons |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/voip/VoIPWindowView.java` | 2026-12-16 | Window snow |
| `TMessagesProj/src/main/java/org/telegram/ui/ContactsActivity.java` | 2026-12-16 | Extended button label that collapses on scroll |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 2026-12-16 to 2026-12-26 | PrimmGram title, header light, list motion, streak updates and extended compose button |
| `TMessagesProj/src/main/java/org/telegram/ui/LauncherIconController.java` | 2026-12-16 to 2026-12-26 | PrimmGram launcher icons; the new icon is enabled before the old one is disabled |
| `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java` | 2026-12-16 to 2026-12-18 | Studio tab order, labels and double-tap shortcut; mod settings; streak widget |
| `TMessagesProj/src/main/java/org/telegram/ui/NotificationsSettingsActivity.java` | 2026-12-24 | Keep-alive switches show and store the app-wide values that are actually used |
| `TMessagesProj/src/main/java/org/telegram/ui/PhotoViewer.java` | 2026-12-16 | Material caption panel; window snow |
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 2026-12-16 to 2026-12-17 | Material surfaces; name colours and badges |
| `TMessagesProj/src/main/java/org/telegram/ui/RoundVideoSettingsActivity.java` | 2026-12-22 to 2026-12-23 | Rebuilt on PrimmGram settings components with 640p and 60 fps choices |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 2026-12-16 to 2026-12-26 | Grouped sections, mod settings card, one metal for the icon tiles, profile style, current song and scroll title |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/DialogStoriesCell.java` | 2026-12-16 to 2026-12-17 | PrimmGram title in place of the Telegram logo |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/StoryViewer.java` | 2026-12-16 | Window snow |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/recorder/ButtonWithCounterView.java` | 2026-12-17 to 2026-12-20 | Liquid Glass, Prism and Pixel buttons |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/recorder/StoryEntry.java` | 2026-12-22 | 60 fps and a higher bitrate for camera recordings |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/recorder/StoryRecorder.java` | 2026-12-22 | Full camera controls in stories; empty recordings are rejected |
| `TMessagesProj/src/main/java/org/telegram/ui/TextMessageEnterTransition.java` | 2026-12-23 | Optional message sending effects |
| `TMessagesProj/src/main/java/org/telegram/ui/UserInfoActivity.java` | 2026-12-17 | Editor for the name colour and badge stored in the bio |
| `TMessagesProj/src/main/java/org/telegram/utils/glass/source/GlassSourceRenderNode.java` | 2026-12-18 | Blur strength follows the Studio setting |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoCameraController.java` | 2026-12-22 to 2026-12-23 | 60 fps capability checks, capture for 640p, frame counter |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoCodecRecorder.java` | 2026-12-23 | Optional noise suppression |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoOverlayRenderer.java` | 2026-12-23 | Optional edge blur and face light |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoSession.java` | 2026-12-23 | 640p output; measured frame rate |
| `TMessagesProj/src/main/java/org/telegram/utils/settings/SharedSettings.java` | 2026-12-22 to 2026-12-23 | Round video frame rate and bitrate defaults follow the camera mode, within Telegram's limits |
| `TMessagesProj/src/main/AndroidManifest.xml` | 2026-12-16 to 2026-12-26 | Five launcher icon aliases, the streak widget; `NotificationsService` is a `specialUse` foreground service and is no longer exported; permissions for it and for the battery exemption request |
| `TMessagesProj/src/main/res/raw/camera_frag.glsl` | 2026-12-23 | Optional portrait edge blur |
| `TMessagesProj_AppStandalone/src/main/res/mipmap-anydpi-v26/ic_launcher_sa.xml` | 2026-12-16 | PrimmGram icon layers |
| `gradle.properties` | 2026-12-20 to 2026-12-24 | PrimmGram's own version name and code (1.1, 7427) |

New PrimmGram files: `com/primmgram/` (`CrashSummary`, `GhostArchive`, `GhostMode`, `KeepAlive`,
`LocalDiagnostics`, `design/*`, `streak/*`, `ui/*`); in `org/telegram/messenger/camera/`:
`CapturePolicy`, `CaptureSettings`, `FastCamera`, `PortraitPhoto`, `ProControls`, `ProOptions`,
`ProPanel`, `ProPolicy`, `ProVideo`; `res/drawable/primm_*`, `res/mipmap*/primm_*`,
`res/layout/primm_streak.xml`, `res/values/primm_*.xml`, `res/xml/primm_streak_info.xml`; the
Primm Grid fonts `assets/fonts/pggrid-*` (SIL Open Font License, text in `pggrid-OFL.txt`); tests
under `src/test/java/com/primmgram/` and `src/test/java/org/telegram/messenger/camera/`;
`tools/test_ghost.py`, `tools/test_wrapped.py`; `docs/CAMERA.md`.

## 2026-12-24: PrimmGram 1.2 beta

All changes in this table were made on 2026-12-24.

| File | Change |
|---|---|
| `TMessagesProj/src/main/java/org/telegram/messenger/AndroidUtilities.java` | A plugin file opens PrimmGram's install dialog |
| `TMessagesProj/src/main/java/org/telegram/messenger/ChatsWidgetService.java` | Avatar shape chosen in Studio |
| `TMessagesProj/src/main/java/org/telegram/messenger/ContactsWidgetService.java` | Avatar shape chosen in Studio |
| `TMessagesProj/src/main/java/org/telegram/messenger/ImageReceiver.java` | Avatars follow the shape chosen in Studio |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChannelRecommendationsCell.java` | Cutouts follow the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | Comment avatars follow the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | Plugin actions in the message menu |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatEditActivity.java` | Opening the photo starts from the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/AnimatedFileDrawable.java` | Video avatars follow the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/AvatarDrawable.java` | Avatar shape chosen in Studio |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/AvatarsDrawable.java` | Cutouts and rings follow the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | Plugins may change plain text before it is sent |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/Switch.java` | Switches with a spring, growth under the finger and glass, chosen in Studio |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/VectorAvatarThumbDrawable.java` | Avatar shape chosen in Studio |
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | The profile photo follows the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/RoundVideoSettingsActivity.java` | Choices are sliders |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/DialogStoriesCell.java` | Story backgrounds follow the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/StoriesUtilities.java` | Story rings follow the avatar shape |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | Screen transitions on springs; a swipe back keeps the speed of the finger |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java` | Menus open on a spring |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java` | Dialogs open on a spring |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java` | Sheets move on springs |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ButtonBounce.java` | Press feedback on springs |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ScaleStateListAnimator.java` | Press feedback on springs |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ViewPagerFixed.java` | Pages move on a spring |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java` | The lens of the glass styles |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawable.java` | Lens width, tint and rim light of the glass styles |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabView.java` | The main tab bar draws the selection; accent icon in Liquid Glass |
| `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java` | One selection for the whole bar, dragged by a finger, a lens in the glass styles |
| `gradle.properties` | Version 1.3-beta, build 7445 |

New PrimmGram files: `com/primmgram/plugins/*`, `com/primmgram/design/AvatarShape`,
`com/primmgram/design/BallMotion`, `com/primmgram/ui/AvatarPreview`, `BallArt`, `PrimmSlider`,
`TogglePicker`, `GlassLens`, `TabSelector`; `com/primmgram/design/SoftSpring`,
`GlassPower`;
`res/raw/primm_glass_shader.agsl`; `assets/primm_plugins/*`; their unit tests; `tools/test_plugins.js`;
`docs/PLUGINS.md`.

## 1.2: unsupported messages

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 2026-12-25 | Unsupported messages can be requested again; a failed reload can be repeated |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java` | 2026-12-25 | Own text for unsupported messages |
| `TMessagesProj/src/main/java/org/telegram/messenger/RichMessageLayout.java` | 2026-12-25 | Own text and button for unsupported parts of a message |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | 2026-12-25 | The button of an unsupported message passes the message on |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageUnsupportedCell.java` | 2026-12-25 | Requests the message again instead of asking to update Telegram |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2026-12-25 | Unsupported messages are requested again or opened in the official app |
| `TMessagesProj/src/main/java/org/telegram/ui/ChannelAdminLogActivity.java` | 2026-12-25 | Unsupported messages explain themselves instead of asking to update Telegram |

New PrimmGram files: `com/primmgram/UnsupportedMessages` and its unit test.

## Voice masks, live words, edit history, chat tricks (1.2)

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/audio/AudioCapture.java` | 2026-12-26 | The same, after noise suppression |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoCodecRecorder.java` | 2026-12-26 | The same for round videos |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 2026-12-26 | The text before an edit can be kept in the opt-in edit history |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java` | 2026-12-26 | Deleted messages and cleared chats lose their edit history |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2026-12-26 | Live words, edit history and unlocking in the message menu, tricks in the chat menu |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | 2026-12-26 | A live message can be sent past the plugins |

New PrimmGram files: `com/primmgram/VoiceMask`, `LiveWords`, `EditHistory`, `LiveText`, `LiveMessage`,
`EmojiCipher`, `ChatPortrait`, `ui/LiveWordsView`, `ui/TricksActivity`, `ui/ChatTricks`, `ui/PortraitActivity`,
`ui/PortraitCard`, the icon `primm_tricks` and unit tests.

## The pet (1.2)

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | 2026-12-26 | The pet sits over the main window |
| `TMessagesProj/src/main/java/org/telegram/messenger/NotificationCenter.java` | 2026-12-26 | An event for the pet |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 2026-12-26 | Sent messages feed the pet |

New PrimmGram files: `com/primmgram/pet/*`, the icon `primm_paw`, a unit test and four pictures
`drawable-nodpi/primm_pet_*.webp`, cut out of images supplied by the project owner.

## Profile banner (1.2)

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 2026-12-26 | A banner behind the profile photo, and its menu item |
| `TMessagesProj/src/main/java/org/telegram/messenger/NotificationCenter.java` | 2026-12-26 | An event for the banner |

New PrimmGram files: `com/primmgram/banner/*` and a unit test.

## PrimmGram 1.3 beta

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/messenger/MediaDataController.java` | 2026-12-26 | Hidden chats leave the suggestions |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java` | 2026-12-26 | A filtered message becomes one service line |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 2026-12-26 | Hidden chats leave the lists; sent messages count for achievements |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java` | 2026-12-26 | Hidden chats leave the unread counters and widgets |
| `TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java` | 2026-12-26 | Hidden chats notify without a name or text |
| `TMessagesProj/src/main/java/org/telegram/messenger/UserConfig.java` | 2026-12-26 | Hidden chats are forgotten at logout |
| `TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsSearchAdapter.java` | 2026-12-26 | Hidden chats leave the search |
| `TMessagesProj/src/main/java/org/telegram/ui/Adapters/SearchAdapterHelper.java` | 2026-12-26 | The same |
| `TMessagesProj/src/main/java/org/telegram/ui/FilteredSearchView.java` | 2026-12-26 | The same for found messages |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatActionCell.java` | 2026-12-26 | A tap opens a filtered message |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2026-12-26 | Repeat, forward without author and details; the filter; the PIN before a hidden chat |
| `TMessagesProj/src/main/java/org/telegram/ui/TopicsFragment.java` | 2026-12-26 | The PIN before a hidden chat |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | 2026-12-26 | An optional question before voice messages, stickers and GIFs |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ShareAlert.java` | 2026-12-26 | Hidden chats leave the list |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/voip/VoIPHelper.java` | 2026-12-26 | An optional question before a call |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 2026-12-26 | Long press on the title opens hidden chats; stories can be hidden; the quick setup after installation |
| `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | 2026-12-26 | Hidden chats lock when the app is left |
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 2026-12-26 | The own phone number can be hidden |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 2026-12-26 | The same |
| `TMessagesProj/src/main/java/org/telegram/ui/UserInfoActivity.java` | 2026-12-26 | The same |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/DialogStoriesCell.java` | 2026-12-26 | Long press on the small stories |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/StoriesUtilities.java` | 2026-12-26 | Stories can be hidden |

New PrimmGram files: `com/primmgram/hidden/*`, `awards/*`, `year/*`, `pet/PetWear`, `FilterWords`, `MessageFilter`,
`MessageDetails`, `Guard`, `ui/FirstRunActivity`, `ui/ModIndex`, drawn icons `primm_*` and unit tests.

## PrimmGram 1.3 beta, builds 7438 to 7440

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/androidx/recyclerview/widget/RecyclerView.java` | 2026-12-28 | Rows that change place settle on a spring |
| `TMessagesProj/src/main/java/org/telegram/messenger/ChatsWidgetService.java` | 2026-12-28 | Avatar forms in the widget |
| `TMessagesProj/src/main/java/org/telegram/messenger/ContactsWidgetService.java` | 2026-12-28 | The same |
| `TMessagesProj/src/main/java/org/telegram/messenger/ImageReceiver.java` | 2026-12-28 | Avatars are cut to the chosen form |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | 2026-12-28 | Longer, steadier screen transitions drawn from one layer; the screen below follows the back swipe |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java` | 2026-12-28 | Menus open more softly |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java` | 2026-12-28 | Dialogs open more softly |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java` | 2026-12-28 | Sheets are not thrown forward by a slow frame |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2026-12-28 | The dotted wallpaper of the Nothing style, also behind the glass |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/AvatarDrawable.java` | 2026-12-28 | Avatar forms; grey avatars in the Nothing style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/CubicBezierInterpolator.java` | 2026-12-28 | Curves are solved exactly |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/SharedMediaLayout.java` | 2026-12-28 | A page let go keeps the speed of the finger |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/VectorAvatarThumbDrawable.java` | 2026-12-28 | Avatar forms |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ViewPagerFixed.java` | 2026-12-28 | A page let go keeps the speed of the finger |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 2026-12-28 | The same; the list returns together with the back swipe |
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 2026-12-28 | The profile photo has the chosen form |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 2026-12-28 | Grey icon tiles in the Nothing style |
| `TMessagesProj/src/main/java/org/telegram/ui/Stories/StoriesUtilities.java` | 2026-12-28 | Story rings follow the avatar form |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java` | 2026-12-28 | A style can replace the gradients of the theme |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | 2026-12-28 | Dark signs on a light send or microphone button |
| `TMessagesProj/src/main/java/org/telegram/ui/ChangeUsernameActivity.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/StakedDiceSheet.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/FragmentUsernameBottomSheet.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/FilterCreateActivity.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/SearchAdsInfoBottomSheet.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatRightsEditActivity.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/ChannelMonetizationLayout.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ProfileSearchCell.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/FeedItemCell.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/bots/ChannelAffiliateProgramsFragment.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/Business/BusinessLinksActivity.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatGreetingsView.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/MessagePrivateSeenView.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/VoiceLive/VoiceFieldOverlay.java` | 2026-12-28 | A dark sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/SendButtonBlockedByTypingView.java` | 2026-12-28 | A dark sign on a light button |

New PrimmGram files: `com/primmgram/design/AvatarForms`, `design/Steady`, `ui/AvatarFormsActivity`, `ui/DotArt`, the font
`assets/fonts/pgdots.ttf` with its generator in `tools/primm-dots`, and unit tests.

## 2027-01-01: Telegram 13.5.0

The other PrimmGram changes in this file were carried over to the new base. `MediaController.java` is upstream's again:
the voice mask works in `AudioCapture.java` and `RoundVideoCodecRecorder.java`.

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/Components/InstantCameraView2.java` | 2027-01-01 | Shapes without the server switch; two cameras only with it; the zoom button gave way to Telegram's zoom scale; selected buttons in the colour of the style; timer and frame counter kept |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/VideoMessageDualIcon.java` | 2027-01-01 | A readable sign on a light button |
| `TMessagesProj/src/main/java/org/telegram/ui/RoundVideoSettingsActivity.java` | 2027-01-01 | A switch for round video shapes |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoSession.java` | 2027-01-01 | Two cameras can be left out |
| `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoCameraController.java` | 2027-01-01 | Taller frames only with two cameras |
| `TMessagesProj/src/main/java/org/telegram/messenger/SendMessagesHelper.java` | 2027-01-01 | A round video the server refuses with a shape is sent again as a circle |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` | 2027-01-01 | A list may still draw the backgrounds of its sections itself (upstream removed this) |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/BitmapSectionsItemDecoration.java` | 2027-01-01 | The same: cards with their own corners |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | 2027-01-01 | Dark signs on light recording buttons |
| `TMessagesProj/src/main/java/org/telegram/ui/VoiceLive/VoiceFieldOverlay.java` | 2027-01-01 | A dark check mark on a light button |
| `TMessagesProj/src/main/res/values-ru/strings.xml` | 2027-01-01 | Russian texts for the SIM check at login |

## 2027-01-01: the Water style

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | 2027-01-01 | The light and the rings of the Water style over the window; touches reach them |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java` | 2027-01-01 | Touches make rings in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/AlertDialog.java` | 2027-01-01 | Touches make rings in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | 2027-01-01 | A page comes and goes with a wave for an edge in the Water style, also under the finger |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/MessageDrawable.java` | 2027-01-01 | The skin of a bubble knows its corner |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BaseFragment.java` | 2027-01-01 | Pages have the water floor under them in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java` | 2027-01-01 | The tab bar holds water in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` | 2027-01-01 | Section cards of their own and a stir when scrolling in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/BitmapSectionsItemDecoration.java` | 2027-01-01 | The water floor between section cards in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 2027-01-01 | Icon tiles of the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java` | 2027-01-01 | Chat rows as cards in the Water style; unread ones hold water |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2027-01-01 | The backdrop of the Water style, also behind the glass |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 2027-01-01 | The water floor and a header with a wavy edge in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 2027-01-01 | The water floor of the Water style, also behind the avatar |

## 2027-01-02: mentions, and more water

| File | Date | Change |
|---|---|---|
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 2027-01-02 | Read mentions are stored under the right chat in basic groups; while read receipts are off a visited mention is remembered on the device |
| `TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java` | 2027-01-02 | The next mention is looked for without those already visited; a visited voice or video message leaves the counter and stays unplayed |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 2027-01-02 | The mention button counts a mention as visited when it leads to it, and asks the server for the rest; the message field of the Water style knows the length of the text |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java` | 2027-01-02 | Water in menus keeps moving in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | 2027-01-02 | Water in bubbles keeps moving on fast phones in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java` | 2027-01-02 | Water in an unread chat rises with the number of messages, and counters have a spot of light, in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/EdgeEffectTrackerFactory.java` | 2027-01-02 | A swell of water at the end of a list in the Water style, in place of the glow before Android 12 |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/MediaActionDrawable.java` | 2027-01-02 | The circle of a file fills with water as it loads, in place of the arc, in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/SeekBarWaveform.java` | 2027-01-02 | A voice message is drawn as one wave in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/drawable/BlurredBackgroundDrawable.java` | 2027-01-02 | Shallow water in glass buttons and pills in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/ChatInputViewsContainer.java` | 2027-01-02 | The message field fills with water as a message is written in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 2027-01-02 | The header is a body of water with waves over the list, and the chats rise and fall, in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 2027-01-02 | Open water behind the avatar in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 2027-01-02 | Open water behind the avatar in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/recyclerview/ChatListItemAnimator.java` | 2027-01-02 | A new message makes a ring in the water in the Water style |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | 2027-01-02 | A page closed or kept after a back gesture has its own smoother, apart from the motion of the chat list, and leaves at once |
