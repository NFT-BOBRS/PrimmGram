# PrimmGram: Phase 1 research report

Date: 2026-12-14. Everything below was checked against the actual source unless marked
**unverified**. Line numbers refer to upstream 13.4.6 and drift as the code changes.

## 0. Summary

- **Target repository** (`NFT-BOBRS/nft-bobrs`, public) was not empty: one commit, one file,
  `index.html .rtf`, an RTF-wrapped HTML mock-up of an "NFT BOBRS" marketplace that has nothing to
  do with PrimmGram. It has been left untouched; deleting or moving it is the owner's decision.
- **Upstream**: Telegram for Android **13.4.6 (build 7421)**, commit `4a0740d`, 2026-12-08,
  GPL v2 or later. 9,059 files; 2,299 Java files in the main module; a large native layer
  (MTProto, VoIP/WebRTC, codecs) built with CMake from 28 git submodules plus prebuilt static libs.
- **Good news for the requested features**: upstream already contains the four-tab floating
  bottom bar from the reference screenshot (`MainTabsActivity` + `GlassTabsView`), a live-switching
  colour theme engine, accent/bubble customisation, a GPU *liquid glass* shader with frosted and
  solid fallbacks, and device-performance/power-saving gates (`LiteMode`). PrimmGram builds on
  these rather than replacing them.
- **Main risks**: CI build time/disk for the native code (not yet measured), Telegram's API Terms
  for Ghost Mode features (could not be fetched from this environment, **unverified**), push
  notifications for a fork, and keeping the fork mergeable with future upstream releases.

## 1. Source repository analysis

| Module | Role |
|---|---|
| `TMessagesProj` | Android **library** with all app code, resources and the native build (`jni/CMakeLists.txt`). Namespace `org.telegram.messenger`. |
| `TMessagesProj_App` | Google Play app shell (`ApplicationLoaderImpl`, manifest per variant). **PrimmGram builds this one.** |
| `TMessagesProj_AppStandalone` | telegram.org direct-download build (own updater, SMS jobs). Not built. |
| `TMessagesProj_AppHuawei`, `TMessagesProj_AppHockeyApp` | Huawei AppGallery / beta channels. Not built. |
| `TMessagesProj_AppTests` | Instrumentation-test app. Kept. |
| `TMessagesProj_Modules/media` | Telegram's media3 (ExoPlayer) fork, an included Gradle build (submodule). |
| `TMessagesProj_Modules/webrtc`, `jlatexmath` | WebRTC Java side; LaTeX rendering (submodule). |
| `buildSrc` | Telegram Gradle plugins: moves `values-*/strings.xml` into assets, generates string IDs and Lottie metadata, sets version codes, disables non-afat debug variants. |

Code layout (`TMessagesProj/src/main/java/org/telegram/`):

- `messenger/`: controllers. `MessagesController` (23,970 lines: updates, dialogs, read state,
  online status), `MessagesStorage` (20,253 lines: SQLite cache `cache4.db`), `LocaleController`
  (4,850), `NotificationCenter` (in-process event bus), `SharedConfig`, `LiteMode`, `BuildVars`.
- `tgnet/`: TL schema classes and `ConnectionsManager` (JNI bridge to the native MTProto stack).
- `ui/`: screens as `BaseFragment` subclasses on Telegram's own `ActionBarLayout` navigation.
  **No Jetpack Compose, no Material Components, almost no XML layouts**: views are built and drawn
  in code. `ChatActivity` alone is 49,229 lines, `ChatMessageCell` 24,656, `DialogsActivity` 14,655.
- `ui/ActionBar/Theme.java` (9,973 lines): the theme engine, 867 colour keys (`Theme.key_*`).

## 2. License requirements

- `LICENSE`: **GNU GPL version 2**; file headers say "GNU GPL v. 2 or later". PrimmGram, as a
  derived work, is GPL v2+ as a whole.
- Obligations and how PrimmGram meets them:
  - *Source for every distributed binary*: the repository is public and each CI APK is named
    after the commit it was built from. Keep it that way for anything given to other people.
  - *Keep copyright and licence notices*: upstream headers and `LICENSE` are unchanged.
  - *Modified files must carry prominent notices with the date (GPL v2 §2a)*: every modified
    upstream file gets a "Modified for PrimmGram …, 2026-12-14: …" header line (or a comment in
    XML/Gradle files), and [UPSTREAM_CHANGES.md](UPSTREAM_CHANGES.md) lists them.
- Submodules (FFmpeg, WebRTC, BoringSSL, tdlib, opus, libvpx, dav1d, openh264, abseil, libyuv,
  SQLite, …) carry their own licences. A combined third-party notice screen is a Phase 8 task;
  the individual licences have **not been audited yet**.
- Telegram's README (verified in the source) asks every developer to: obtain an own api_id;
  **not use the name "Telegram"** for the app, or make sure users understand it is unofficial;
  **not use the standard logo** (white paper plane in a blue circle); follow the security
  guidelines; publish their code.
- Telegram API Terms of Service (<https://core.telegram.org/api/terms>): the host was not
  reachable from this build environment, so their text is **unverified here**. The owner should read
  them before public distribution, with particular attention to anything on read receipts, online
  status and storing deleted messages (Ghost Mode).

## 3. Project architecture (what PrimmGram changes and how)

Strategy: **keep upstream code intact and add hooks, not rewrites**. New PrimmGram code lives in
its own package `com.primmgram` inside `TMessagesProj` (it can use `org.telegram.messenger.R`);
upstream files get small, commented call-outs into it. This keeps each future upstream update
(Telegram publishes large squashed commits) a reviewable merge.

Planned packages: `com.primmgram.design` (design systems, tokens), `com.primmgram.ghost`
(Ghost Mode, archive), `com.primmgram.ui` (Appearance studio, Ghost Mode and About screens),
`com.primmgram.l10n` (string overrides).

## 4. Build requirements

| Item | Version (from upstream build files / Dockerfile) |
|---|---|
| Gradle | 9.9.2 (wrapper) |
| Android Gradle Plugin | 9.5.2; Kotlin Gradle plugin 2.2.10 |
| JDK | 17 (Dockerfile base image `gradle:9.9.2-jdk17`) |
| compileSdk / targetSdk / minSdk | 36 / 36 / 23 (Android 6.0) |
| Build tools | 36.0.0 |
| NDK / CMake | 27.2.12479018 / 3.22.1 |
| NASM | needed for x86/x86_64 ABIs only |

Native build facts:

- Heavy libraries are **prebuilt and committed** in `TMessagesProj/jni/prebuild/lib/<abi>/`
  (244 MB): FFmpeg, BoringSSL, opus, libvpx, dav1d, openh264, SQLite, tdutils/tde2e and two Rust
  bundles (`libtgrust.a` 13 MB, `libtwidget_rust.a` 25 MB per ABI). Rebuilding them needs Rust 1.98,
  meson and more (`prebuild/build_env.txt`); PrimmGram does not rebuild them.
- CMake still compiles from submodule sources: abseil, libyuv, the WebRTC subset, tgcalls, tgnet,
  libprisma/boost-regex, opusfile/ogg, rlottie and the widget engine, and it includes headers from
  almost every other submodule. So **all 28 submodules must be checked out** (recursively).
- Two submodules are hosted on `chromium.googlesource.com` (libyuv, libsrtp). This development
  sandbox cannot reach that host, so **the full APK can only be built on GitHub Actions** (or a
  developer machine); here only the Java/Gradle side can be compiled.
- Upstream ships Telegram's `google-services.json` (Firebase project `tmessages2`), a public dummy
  `release.keystore` (password `android`), Telegram's api_id 4, a SafetyNet key and a Google Maps
  key. PrimmGram must not reuse any of these (see §10 for Maps).

## 5. Important file paths

| Area | Path (under `TMessagesProj/src/main/`) |
|---|---|
| API id/hash, official-only flags | `java/org/telegram/messenger/BuildVars.java` |
| Application/app shell | `java/org/telegram/messenger/ApplicationLoader.java`, `TMessagesProj_App/src/main/java/.../ApplicationLoaderImpl.java` |
| Main activity, intents | `java/org/telegram/ui/LaunchActivity.java` (9,554 lines) |
| **Bottom navigation** | `java/org/telegram/ui/MainTabsActivity.java`, `ui/Components/glass/GlassTabsView.java`, `GlassTabView.java` |
| Chat list | `ui/DialogsActivity.java`, `ui/Cells/DialogCell.java` |
| Chat screen, bubbles | `ui/ChatActivity.java`, `ui/Cells/ChatMessageCell.java`, `Theme.MessageDrawable` |
| Settings / Profile | `ui/SettingsActivity.java`, `ui/ProfileActivity.java`, `ui/ThemeActivity.java` |
| Privacy (last seen, hide read time) | `ui/PrivacySettingsActivity.java`, `ui/PrivacyControlActivity.java` |
| Theme engine | `ui/ActionBar/Theme.java`, `ThemeColors.java`, `ThemeDescription.java`, `assets/*.attheme` |
| Blur / glass | `ui/Components/blur3/` (`LiquidGlassEffect`, `BlurredBackgroundDrawable`), `utils/glass/GlassEngine.java`, `res/raw/liquid_glass_shader` |
| Performance gates | `messenger/LiteMode.java`, `SharedConfig.getDevicePerformanceClass()` |
| Localisation | `messenger/LocaleController.java`, `res/values*/strings.xml`, `buildSrc/.../TelegramStringsTask.kt` |
| Online status | `MessagesController.java` ~L8650–8690 (`TL_account.updateStatus`) |
| Read receipts | `MessagesController.java` ~L12564–12760 (`readHistory`, `readMessageContents`, `readDiscussion`); `ui/Stories/StoriesController.java` L1345, L3773 |
| Deletions | `MessagesStorage.markMessagesAsDeleted(...)` L16267/L16406 → `markMessagesAsDeletedInternal` L15467/L16279; table `messages_v2` |
| Push | `messenger/PushListenerController.java`, `GcmPushListenerService.java` |
| Native build | `jni/CMakeLists.txt`, `jni/voip/CMakeLists.txt`, `jni/prebuild/` |

## 6. Theme implementation strategy (three design systems)

What upstream already gives us:

- **Colours**: 867 keys, `.attheme` themes, `ThemeAccent` (accent, my-bubble colour and gradient,
  background override), wallpapers, day/night/auto modes. Switching posts
  `NotificationCenter.didSetNewTheme` and screens re-colour live through `ThemeDescription`:
  **no restart**.
- **Shape**: bubble corner radius (`SharedConfig.bubbleRadius`); most other radii are hardcoded
  `AndroidUtilities.dp(…)` values in individual views.
- **Materials**: `blur3` pipeline with three levels chosen per device: liquid glass
  (`RuntimeShader`, Android 13+/API 33), frosted blur (RenderEffect), and plain colour. Gated by
  `LiteMode.FLAG_LIQUID_GLASS` / `FLAG_CHAT_BLUR` and the device performance class.

Plan:

1. `com.primmgram.design.DesignSystem` = `MATERIAL3_EXPRESSIVE` (default) / `MATTE` / `LIQUID_GLASS`,
   persisted in SharedPreferences; a `DesignTokens` object per system: corner-radius scale,
   surface alpha and elevation, blur strength, motion durations/springs, typography scale.
2. **Colours** for each system × light/dark are delivered as real Telegram themes/accents, so the
   existing engine recolours the entire app immediately. Material 3 Expressive also offers dynamic
   colour from the wallpaper (Android 12+ system palettes).
3. **Shape/material/motion** tokens are read by shared drawing points first (tab bar, action
   bar, floating action button, popups `ItemOptions`, `AlertDialog`, `BottomSheet`, chat-list cells,
   message bubbles, buttons, switches), then screen by screen. A `primmDesignChanged` event makes
   views re-read tokens and invalidate: no restart.
4. **Liquid Glass** reuses `LiquidGlassEffect`/`BlurredBackgroundDrawable`; on API < 33 or
   low-performance/power-saving devices it falls back to frosted, then to translucent solid
   surfaces, keeping text contrast (WCAG 4.5:1 target) regardless.
5. **Reduced motion**: respect Android's animator duration scale (0 ⇒ no animations) and LiteMode.

Honest limit: colours switch app-wide at once; *shapes and materials* reach the whole app
incrementally, because hundreds of custom-drawn views hardcode their geometry. The rollout order
will follow visibility (navigation and chat first).

## 7. Navigation implementation strategy

The reference screenshot is upstream 13.x's own bar. `MainTabsActivity` builds `GlassTabView`
tabs: Chats (`R.string.MainTabsChats`), News (`NewsTitle`, shown only in some configurations),
Contacts (`MainTabsContacts`), Settings or Calls in position 2 (`POSITION_CALLS_OR_SETTINGS`), and
Profile (`MainTabsProfile`, the avatar tab). It shows unread counters and draws the bar over a
blurred/glass background (`BlurredBackgroundProviderImpl.mainTabs`).

Plan: keep `MainTabsActivity`, its four-section structure and behaviour. Pin position 2 to
**Settings** (as in the screenshot) and keep Calls reachable from its current menus. Restyle via
design tokens: Material 3 Expressive = tonal container with pill indicator and spring animation;
Matte = opaque muted surface with soft shadow; Liquid Glass = the existing glass shader. Russian
labels Чаты / Контакты / Настройки / Профиль come from localisation (§ Phase 3).

## 8. Ghost Mode feasibility

**A. Online privacy: feasible (official + client-side).**
- Official, server-enforced: Privacy → *Last Seen & Online* with exceptions
  (`PrivacyControlActivity`), and *Hide read time* (`globalPrivacySettings.hide_read_marks`,
  already in upstream). Ghost Mode will link to these with clear explanations (they are
  reciprocal: hiding your last seen also hides others' from you).
- Client-side: while the app is in the foreground `MessagesController` sends
  `account.updateStatus(offline=false)` about every 55 s (~L8650). PrimmGram can send
  `offline=true` instead. Limitation to state in the UI: Telegram's servers may still show you
  online when you act (for example when you send a message), so invisibility is **not guaranteed**.

**B. Read privacy: feasible as "delay/hold read acknowledgements", with care.**
- Read acks are explicit requests: `messages.readHistory` / `channels.readHistory` (from
  `markDialogAsRead` read tasks, ~L12740), `readMessageContents` (voice/video notes, mentions),
  `readDiscussion`, `readEncryptedHistory`, and for stories `stories.readStories` /
  `incrementStoryViews`. The client can delay or hold them per setting.
- Consistency rule (as you required): the local unread state is never faked. A chat whose ack is
  held stays *unread* locally because it is unread on the server too; once an ack is confirmed,
  the chat is shown as read. A "send now" action flushes held acks.
- To verify during implementation (**unverified**): whether replying in a chat makes the server
  mark it read anyway; and Telegram's API Terms on this.

**C. Deleted-message archive: feasible for messages already stored on the device.**
- Deletions arrive as `updateDeleteMessages` / `updateDeleteChannelMessages` and end in
  `MessagesStorage.markMessagesAsDeleted(...)`, which deletes rows from `messages_v2` (each row
  holds the serialised `TLRPC.Message`). Hook: just before that delete, copy eligible rows into a
  separate PrimmGram archive database.
- Eligible: incoming messages already in the local cache, deleted remotely (not by the user's own
  "delete" action). Excluded: secret chats (encrypted dialogs, separate path), self-destructing
  messages (`ttl`, `ttl_period`, media `ttl_seconds`), and anything never received.
- Protection: app-private storage, content encrypted with an Android Keystore AES-GCM key,
  excluded from Android backup (upstream sets `android:allowBackup="true"`, so explicit
  backup/data-extraction rules are needed), retention period with automatic purge, "clear archive",
  off by default with an explanation that archived copies may outlive the sender's deletion.
  Nothing is uploaded anywhere.
- First version stores text and metadata; media (whose cached files Telegram deletes along with
  the message) is a later decision.

## 9. GitHub Actions strategy (implemented: `.github/workflows/build-apk.yml`)

- Triggers: pushes to `main` and `claude/**`, pull requests, and manual runs (debug/release, ABIs).
- `ubuntu-latest` (public repository ⇒ free standard runners), disk clean-up, shallow recursive
  submodule checkout pinned to the gitlinks (falls back to a full fetch), JDK 17, SDK 36,
  NDK 27.2.12479018, CMake 3.22.1, ccache (restored and saved even on failure), Gradle cache.
- Default build: `:TMessagesProj_App:assembleAfatDebug` for **arm64-v8a only** (each ABI repeats the
  whole native build).
- Secrets: API id/hash, keystore (base64) + passwords, optional `google-services.json`. Missing
  secrets do not fail the build but are flagged in the file name and run summary.
- Errors: Gradle/compiler errors are surfaced as run annotations and in the job summary; the full
  log is uploaded as an artifact on failure.
- Output: `PrimmGram-<version>-<type>-<abi>-<commit>.apk` artifact (30 days) with its SHA-256 in
  the summary. Instructions: [BUILDING.md](BUILDING.md).

## 10. Technical risks

| Risk | Impact | Mitigation |
|---|---|---|
| CI native build time / disk (WebRTC, LTO) — **not yet measured** | Build could approach the 6 h job limit or fill the disk | One ABI, ccache, disk clean-up; split native build if needed |
| Telegram API Terms vs Ghost Mode (**unverified**) | api_id could be restricted | Owner reviews the terms; features off by default, transparent |
| Push notifications for a fork (**unverified**) | Late or missing notifications | Keep-alive service works without Firebase; test FCM with own project |
| Downloaded language packs override bundled strings | In-app texts still say "Telegram"; Russian depends on network on first run | Phase 3: PrimmGram string-override layer applied after the language pack; bundle a Russian base |
| Telegram's Google Maps key (bound to Telegram's package/signature) | Map previews/location picker won't load | Own Maps API key as a build secret, or an alternative map provider |
| Official-only integrations (passkeys, Firebase phone-number verification, SafetyNet, Google sign-in, Play Billing) | Those paths are unavailable | Disabled where upstream says so; standard SMS/app-code login still works |
| Huge files (`ChatActivity` 49k lines) and frequent upstream changes | Merge conflicts | Small hooks into `com.primmgram`, change log of every modified file |
| Coexistence with the official app on the same phone | Shared Android account type could let one app delete the other's sync accounts | **Fixed**: own account type and contact MIME types (`com.primmgram.PrimmGramConfig`) |
| Alternative app icons (premium icon picker) still show Telegram's logo variants | Branding guideline | Phase 4: replace or hide those aliases |
| GitHub write access for this session is missing (push returns 403) | Nothing reaches GitHub | Owner installs the Claude GitHub App on the repository |
