# PrimmGram change log

PrimmGram is an unofficial Telegram client based on Telegram for Android 13.4.6 (GPL v2 or later).

## Unreleased: Material 3 Expressive redesign

Tested: the code compiles, 20 design unit tests pass, and the GitHub Actions APK build is signed
with the permanent key and its certificate is checked against the pinned fingerprint. **Not yet
tested on a device.** See `docs/REDESIGN.md` for the status of each screen.

Latest build: GitHub Actions run 49610997422 (commit dbcd3fb, identity and motion pass) succeeded,
signed with the same certificate (v1, v2, v3 verified; SHA-256 matches the pin). Artifact
`PrimmGram-13.4.6-debug-arm64-v8a-dbcd3fb`.

Earlier build: GitHub Actions run 49598150858 (commit 349fb75) succeeded. `apksigner` verified the v1, v2
and v3 signatures. The certificate is `CN=PrimmGram, O=PrimmGram`, SHA-256
`931387b313e2b5bd25363a3c3d0ee5ff541a90b430a83d9e190d295d59aad535`, which matches the pinned
fingerprint. Artifact `PrimmGram-13.4.6-debug-arm64-v8a-349fb75`.

### Added (identity and motion pass)
- PrimmGram's own tab glyphs for the bottom navigation. They morph from outline to filled on a
  spring when a tab is selected; Settings is a turning cookie shape instead of a gear.
- An original icon set (45 icons) for the Settings list, header search and menu, composer and
  message menu.
- An animated PrimmGram launch splash (Android 12 and newer).
- Original empty-state illustrations on the chat list and in folders.
- The chat list header lifts on scroll: flat at the top, tonal with background blur when content
  scrolls under it.
- All PrimmGram motion follows the system animation setting; continuous decorative motion also
  stops on power saver.

### Added
- Welcome screen with PrimmGram's own illustration: expressive shapes that morph as the pages turn,
  a page indicator, a shape-morphing start button, and PrimmGram's name and description on the
  first page.
- Material 3 Expressive loading indicator for loading spinners.
- Material 3 switch.
- New design components: an expressive button, a page indicator, expressive shapes and spring
  motion.

### Changed
- Login: larger headline titles, filled code boxes with a focus outline, and a Material FAB.
- Floating action buttons are Material FABs (rounded squares). They are 56dp on the chat list,
  contacts and login.
- The chat list and contacts show a rounded, inset pressed state. The search bar uses Material
  colours.
- Message bubbles have no tail. Grouped messages get small corners on the sender's side.
- The send and voice buttons are rounded squares.
- Bottom sheets have 28dp top corners.
- Main settings rows have tonal round icons and Material heights.
- Profile action buttons form a connected button group.

### Unchanged
- Telegram's features, flows and data. All changes apply only under the Material 3 Expressive
  design system.
- Package name, signing key and pinned certificate.

## 2026-12-15: Permanent signing
- APKs are signed with PrimmGram's permanent key, stored in GitHub Actions secrets. CI checks the
  signature and the pinned certificate (`docs/SIGNING.md`).

## 2026-12-15: Material colours, Appearance screen, components
- The design engine adds Material colours (from the wallpaper, PrimmGram's colour or a custom
  colour), an Appearance screen, a Material navigation bar indicator, dialogs and menus.

## Earlier
- Russian is the default language. The tabs are Чаты, Контакты, Настройки and Профиль. PrimmGram
  has its own name, icon and API credentials, and a CI build.
