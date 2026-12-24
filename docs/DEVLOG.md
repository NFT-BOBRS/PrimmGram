# PrimmGram development log

## 2026-12-24: 1.2 beta 2, glass and motion

**Done**
- `primm_glass_shader.agsl`, written for PrimmGram: refraction by Snell's law in a band along the edge,
  three samples only inside that band. Used by glass surfaces, the tab bar lens and the balls of
  switches and sliders. The Glisse web library (MIT) was the visual reference; none of its code is used.
- `TabSelector`: one selection for the bottom bar. A long press still opens a tab's menu.
- `SoftSpring`: springs for code that animates with a duration.

**Verified**
- Java compiles, app resources and manifest build, unit tests pass.
- The shader compiles in Android's shader compiler through Robolectric. That version is older and
  spells `img.eval` as `sample`, so the test replaces it. The picture was checked by running the same
  code in WebGL.

**Not verified yet**
- Everything on a phone: the look over a real blurred chat list, speed on weak phones, dragging along
  the bar, the feel of the new springs.

## 2026-12-24: 1.2 beta

**Done**
- Switches and sliders on one spring model (`BallMotion`) and one renderer (`BallArt`).
- Avatar squareness, applied where avatars are drawn. The stored radius of an image is unchanged, so
  transitions to the photo viewer and the profile keep working from the same numbers.
- Plugins: each runs in its own Web Worker inside an invisible WebView with an opaque origin, a
  content security policy without network and no bridge to Android.

**Verified**
- Java compiles, app resources and manifest build, unit tests pass.
- `node tools/test_plugins.js` in desktop Chromium: bundled plugins, blocked network, storage and
  WebRTC, plugins that hang, fail or do not parse.
- Switches, sliders and story rings rendered with Android's graphics code on a computer.

**Not verified yet**
- Everything on a phone: touch, smoothness, avatars on every screen, the sandbox in Android's
  WebView, installing a plugin.

## 2026-12-24: Review of 1.1

**Done**
- Read the 1.1 changes and fixed what the review found: the Camera2 fallback loop, the camera release
  order, the 60 FPS default, and notifications in builds without Firebase.
- Added dated change notices to every upstream file changed since the creative pass, and brought
  UPSTREAM_CHANGES and CHANGELOG up to date.

**Verified**
- Java compiles, app resources and manifest build, unit tests pass.

**Not verified yet**
- Everything that needs a phone: camera modes, the fallback itself, 4K and HLG, round videos,
  delivery of messages while the app is closed, behaviour after a reboot and under the battery
  managers of different manufacturers. Steps are in CAMERA.md and BUILDING.md.

## 2026-12-15: Identity and motion (creative pass)

**Done**
- Tab glyphs (outline to filled on a spring), 45 original icons as `drawable-anydpi` overrides,
  the animated splash, empty-state illustrations, a scroll-responsive chat list header, and a
  single motion policy (system animator setting; power saver for ambient motion).
- Telegram 13.4.6 already renders hardware blur behind the chat list header (RenderNode,
  Android 12 and newer); on older Android versions the header is an opaque surface without blur.
  PrimmGram reuses this and does not add a second blur pipeline.

**Verified:** compiles, resources link, the 20 design unit tests pass, the anydpi overrides are in
the resource table next to Telegram's densities. Glyph, icon, splash and illustration geometry was
previewed as SVG outside Android (not app screenshots).

**Not verified:** anything on a device; frame rates (not measured).

## 2026-12-15: Material 3 Expressive redesign (milestones A to G)

The first Phase 4 pass mostly changed colours and the navigation bar. This pass changes the
components and the layout of screens. Rollback point: branch `stable/phase4-signed` (2e87873).

**Done, by milestone**
- **A, design system:** expressive shape maths with morphing, analytic springs from Material's
  motion tokens, a value that follows its spring while drawing, a shape drawable, and the M3E
  loading indicator. 20 unit tests pass.
- **B, onboarding:** the welcome screen has PrimmGram's illustration and identity. Login has
  headline titles, the Material FAB and filled code boxes.
- **C, main:** the chat list and contacts have an inset rounded pressed state and 56dp FABs, and
  the search bar uses Material colours.
- **D, conversations:** bubbles have no tail. Send and voice are rounded squares.
- **E to G:** sheets have 28dp top corners. Loading uses the M3E indicator. Main settings rows
  have tonal icons and Material heights. Profile actions form a connected button group. Switches
  are Material 3 switches.

Each milestone was compiled and committed separately.

**Not verified.** Nothing ran on a device: the build environment has no Android emulator (no
KVM), so there are no screenshots. The status of each screen, with what remains, is in
[REDESIGN.md](REDESIGN.md).

## 2026-12-15: Permanent APK signing

**Problem.** The Phase 4 APK did not install over Phase 3 ("App signature doesn't match"). My
earlier report wrongly said it would: both CI runs had logged that `PRIMMGRAM_KEYSTORE_BASE64`
was not set, so each APK was signed with a random debug key created on its build machine and
deleted with it. That key cannot be recovered, and Android's key rotation would need it. So
**one uninstall is required** before the first build with the permanent key. See
[SIGNING.md](SIGNING.md).

**Done**
- `scripts/create-signing-key.sh` creates the permanent key once on the owner's device (computer or
  Termux on Android) and stores the four secrets with the GitHub CLI. It never writes inside a git
  checkout and refuses to replace an existing key or secret. Tested in the sandbox with a
  throwaway output folder (deleted afterwards): key created, both refusals work, and the
  fingerprint keytool prints equals the one apksigner reads from an APK signed with the key
  (v1, v2 and v3 schemes verified).
- CI fails without the signing secrets (except fork pull requests). It checks that the password
  and alias open the keystore before building, verifies the APK with `apksigner`, prints the
  certificate SHA-256, and fails if it differs from `signing/certificate-sha256.txt`.
- Gradle fails instead of using a debug key when CI requires signing. Tested locally: required
  without a key fails, a missing keystore path fails, a normal local build still configures.

**Not possible from the build sandbox.** The proxy refuses the GitHub secrets API, so the key
must be created and stored by the repository owner. Until then every CI build fails on purpose.

**Key in place (later the same day).** The owner created the key with the script. CI run
49568353745 confirmed that all four signing secrets are set and open the keystore. apksigner
verified the APK (v1 and v2; v3 was off by AGP default and is now enabled explicitly).
Certificate `CN=PrimmGram, O=PrimmGram`, SHA-256
`931387b313e2b5bd25363a3c3d0ee5ff541a90b430a83d9e190d295d59aad535`, now pinned. Every later build
is checked against it.

## 2026-12-15: Phase 4 Material 3 Expressive (first pass)

**Checkpoint.** The device-tested Phase 3 build (commit 5474e66) is kept as branch `stable/phase3`
on GitHub (a tag could not be pushed from the build sandbox; the tag `v0.1.0-stable` exists
locally only).

**Done**
- Design engine (`com.primmgram.design`, see [DESIGN_ENGINE.md](DESIGN_ENGINE.md)): design
  systems (Material 3 Expressive implemented; Matte and Liquid Glass declared only), Material 3
  colour roles from tonal palettes, Android 12+ wallpaper colours, shape, motion (expressive
  springs) and type tokens, device-local settings.
- Material colours applied to Telegram's built-in themes through `Theme.getColor`, live;
  semantic colours (avatars, charts, premium, calls, stories, gifts, code) untouched; cloud and
  custom themes unchanged.
- Settings → Оформление: Светлая / Тёмная / Как в системе (through Telegram's day/night themes
  and auto-night), colour source (Цвета обоев, PrimmGram, Свой цвет with 12 seed swatches, Цвета
  темы Telegram), link to Telegram's chat themes and wallpapers.
- Bottom navigation: Material active indicator behind the icon with a spring, Material surface
  colour; the four tabs, gestures and long-press menus are unchanged.
- Dialogs 28dp with 24sp titles, menus 16dp with a soft shadow, fully rounded buttons.

**Verified (locally)**
- `DesignColorTest`: 8 tests pass (tones, gamut, role-pair contrast >= 4.5:1 for 8 seeds in
  light and dark, mapping rules).
- `:TMessagesProj:compileDebugJavaWithJavac`, `:TMessagesProj_App:compileAfatDebugJavaWithJavac`,
  `:TMessagesProj_App:processAfatDebugResources` succeed; the generated `localization_ru.bin`
  contains the new Russian strings.

**Not verified yet**
- Anything on a device: colours on every screen, the indicator animation, dialogs and menus,
  theme switching. There is no emulator in the build sandbox; this needs the CI APK on a phone.

**Not done yet (Phase 4 continues)**
- Deeper restyling of the chat list rows, conversation screen and bubbles, message composer,
  profile and search (they take the Material colours now, but keep Telegram's layouts and shapes).
- Matte and Liquid Glass design systems; corner-radius, animation-speed, transparency and
  background controls (customisation studio).

## 2026-12-14: Phase 3 Russian localization and the four main tabs

**Done**
- Russian is the default language. On first launch, when no language has been chosen yet,
  Russian is applied and saved like a user choice, so the interface no longer follows the device
  language. A saved choice is never replaced, and every language stays selectable in Settings →
  Language. Telegram's official Russian language pack is downloaded at first launch (before
  login), as upstream does for a chosen language.
- PrimmGram string layer: `values/strings_primmgram.xml` (English fallback) and
  `values-ru/strings_primmgram.xml`, built into the same bundled language assets as upstream's
  strings (the buildSrc inputs now take `strings*.xml`).
- The four main tabs are **Чаты, Контакты, Настройки, Профиль** in Russian, from PrimmGram's bundled
  strings, which a language pack never replaces. Languages PrimmGram does not translate keep the
  upstream tab labels, which their language pack translates, so they never fall back to English.
- Telegram's News tab (offered by the server's `news_feed` config, where it replaces Contacts) is
  opt-in and nothing is removed. When Telegram offers News to the account, the Contacts tab's
  long-press menu shows "Показать вкладку «Новости»". The News tab's long press offers its settings
  and "Скрыть вкладку «Новости»". The optional Calls tab works as upstream.
- The app name (`AppName`) always comes from the bundled strings, never from a language pack.
- Interim Russian for 107 upstream first-launch and login strings that the bundled Russian lacked,
  shown until the official pack has downloaded (e.g. offline first launch).
- Wrote [REPOSITORY_MIGRATION.md](REPOSITORY_MIGRATION.md): how to move the commits to a dedicated
  repository and which GitHub permissions pushing needs. The history filter it recommends was
  rehearsed in a scratch clone: same patches, authors, dates and messages, with only
  `index.html .rtf` left out. Nothing pushed.

**Verified (locally, without the native build)**
- `:TMessagesProj:compileDebugJavaWithJavac`, `:TMessagesProj_App:compileAfatDebugJavaWithJavac` and
  `:TMessagesProj_App:processAfatDebugResources` succeed (BUILD SUCCESSFUL in 2m 26s, 0 errors).
- Decoded the generated `localization_ru.bin`: 370 strings (257 upstream + 113 PrimmGram), with
  `PrimmTabChats` = Чаты, `PrimmTabContacts` = Контакты, `PrimmTabSettings` = Настройки,
  `PrimmTabProfile` = Профиль, and `AppName` = PrimmGram. `localization_en.bin` has the English
  labels. No string-hash collisions; the new keys appear in the stable resource ids.
- A script checked the Russian file: no duplicate keys, every key exists in the default
  language, format placeholders and line breaks match the English originals.

**Not verified yet**
- Behaviour on a device: first-launch language, tab labels and the News opt-in menu. This needs
  an APK (CI) and a device.
- Wording of the downloaded Russian language pack. It could not be fetched from this sandbox.
- Several bundled or language-pack strings still say "Telegram" where they mean the app. That
  is left to the branding pass.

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
