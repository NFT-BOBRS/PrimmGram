# PrimmGram change log

PrimmGram is an unofficial Telegram client based on Telegram for Android 13.5.0 (GPL v2 or later).

## 1.3 (beta)

Builds 7438 to 7441 were named 1.4 beta. They are part of 1.3.

### Build 7445, 2027-01-02

Tested: the code compiles and the unit tests pass. The back gesture from a chat to the chat list was run on a test
bench before and after the change, with the position of the page taken every 8 ms. Before, the page stood still for
232 ms of 380. Now it moves from the first frame and never turns back. A cancelled gesture was measured too.
**Not tested on a phone yet**, and the frame rate has not been measured.

#### Fixed
- A chat closed with the back gesture stood still for a moment and then jumped away. The page and the chat list behind
  it last different times, but shared one smoother and kept throwing its clock back. Each now has its own.

### Build 7444, 2027-01-02

Tested: the code compiles and the unit tests pass. The mention button was checked in a real chat screen on a test
bench, without a server: a mention already on the screen, one far up, a voice message, and a second press. The chat
list, settings, profile, a chat with messages, a dialog, a menu, loading circles and list edges were drawn in the
Water style, light and dark, the chat list also with a tilted phone. The main screens of the Material and classic
styles look as before. **Not tested on a phone yet**, and the frame rate has not been measured.

#### Fixed
- The mention button stayed after it had led to the mention. It now goes away, or shows how many are left. This
  happened when the message was already on the screen, in basic groups, with read receipts turned off, and with voice
  and video messages that had not been played. Those stay unplayed for the sender until you play them.
- "Read all" on the mention button works when some mentions are not loaded.

#### Added to the Water style
- The water feels how the phone is held: it stays level when the phone is tilted, and swings before it settles. The
  sensor runs only while water moves on the screen, and its readings stay on the phone.
- The header of the chat list is a body of water with waves over the list. Folders and panels float in it.
- Chats rise and fall gently. An unread chat is filled more the more messages are waiting.
- The message field fills as you write and runs out when you send.
- Voice messages are one wave. Files and photos fill their circle with water while they load.
- The avatar in a profile and in the settings floats on water.
- Menus, dialogs, glass buttons and message bubbles hold shallow water. A new message makes a ring where it lands.
- A list pulled past its end brings in a swell. Before Android 12 it replaces the glow.

#### Changed
- In the Water style the time and the ticks of messages, the time of unread chats and the wave of voice messages have
  stronger colours.

### Build 7443, 2027-01-01

Tested: the code compiles, the unit tests pass, and the chat list, settings, profile, chat, mod pages, several of
Telegram's own settings pages, the tab bar, bottom sheets and page changes were drawn on a test bench in the Water
style, light and dark. Main screens or settings pages of the Material, Nothing and classic styles were drawn as well
and look as before. **Not tested on a phone yet**, and the frame rate has not been measured.

#### Added
- A new design style, Water. Pages have a floor with moving light and bubbles, and rows lie on it as cards.
- The tab bar holds water. It stands up under the chosen tab and runs to the next one as a wave.
- Buttons, switches, sliders, loading indicators, chat bubbles and rows with unread messages are filled with water.
- Pages open and close with a wave for an edge, also while a finger drags them. Bottom sheets come up with a wave.
- Touches leave rings. On Android 13 and newer, if the phone is fast enough, they bend the picture. Elsewhere they
  are drawn.
- A choice of waves for this style: still, waves or storm.

#### Changed
- The water comes to rest a few seconds after the last touch to save battery. It stays still when animations are off.

### Build 7442, 2027-01-01

#### Changed
- The version is 1.3 beta. Nothing else differs from build 7441.

### Build 7441, 2027-01-01

Tested: the code compiles, the unit tests pass (Telegram's own included), and the main screens, messages and the
shapes, zoom scale and buttons of the round video recorder were drawn on a test bench. Recording itself needs a
camera. **Not tested on a phone yet.**

#### Added
- PrimmGram is now based on Telegram 13.5.0 and has its new features.
- Round videos in four shapes: circle, heart, hexagon and squircle. The shape can be changed while recording. People
  with an older Telegram see a circle. A switch is in the round video quality settings.
- Two cameras in one round video, where Telegram has turned this on for the account and the phone can use both
  cameras at once.
- A zoom scale inside the round video. It replaces PrimmGram's own 1x to 10x button.
- A new plain message style from Telegram. In dark themes its outgoing messages keep Telegram's own colour.

#### Changed
- Telegram turns the shapes on from its server. PrimmGram offers them without that. If the server refuses a shape,
  the same video is sent again as a plain circle.

### Build 7440, 2026-12-30

Tested: the code compiles, the unit tests pass, and text messages were drawn on a test bench, plain and
highlighted, in three styles, light and dark. **Not tested on a phone yet.**

#### Fixed
- Going to the message a reply belongs to covered your own message with a solid colour, so its text vanished.
  The message is still highlighted, and the text stays. All PrimmGram styles that recolour the theme were affected.
- In the light Nothing style the time, file names, replies and voice messages on your own messages were almost
  invisible since build 7439.

### Build 7439, 2026-12-28

Tested: the code compiles, the unit tests pass, and the colours were read from the built-in themes on a test
bench. The microphone sign itself is not drawn there. **Not tested on a phone yet.**

#### Fixed
- In the dark Nothing style the microphone and send signs were white on a white button. The button is now red.
- The same for other signs that Telegram always draws white: on a light button they are dark, in every style.
- In the Nothing style outgoing messages kept the blue gradient of the theme, and the strip under the message
  field showed the old wallpaper. The number of unread messages is white on red.

### Build 7438, 2026-12-28

Tested: the code compiles, the unit tests pass, and the new screens were drawn on a test bench outside the app,
in light and dark; opening, closing and the back swipe were run there frame by frame. **Not tested on a phone yet**,
and no frame rate was measured.

#### Added
- The Nothing style, after the phones of the same name: black and white, one red, titles and tab icons made of
  dots, a dotted chat wallpaper and grey avatars. The dot font “Primm Dots” was drawn for PrimmGram, with Cyrillic.
  The project is not connected with Nothing Technology.
- 31 avatar shapes: heart, star, cat, ghost, cloud, crown and more. They work in chats, profiles, story rings and
  widgets, and flow into each other while being chosen. Android decides the shape in notifications.

#### Changed
- Smoother transitions. A slow frame no longer makes an animation jump; screens, sheets and menus have a longer,
  softer end; a page let go keeps the speed of the finger; rows that change place settle on a spring.
- On a back swipe the screen below moves too. While a screen opens or closes, it is drawn once and then only moved.

#### Fixed
- Animation curves were calculated so roughly that things could step back by a few pixels.
- After a back swipe the hidden screen kept its graphics memory.

### Build 7437, 2026-12-27

Tested: the code compiles, the unit tests pass, and the new screens were drawn on a test bench outside the app,
in light and dark. **Not tested on a phone yet**, including notifications, the fingerprint and sending.

#### Added
- Hidden chats behind a PIN or a fingerprint. A long press on the title above the chat list opens them. They leave
  the lists, search, forwarding and widgets, and their notifications show neither name nor text. They lock a minute
  after the app is left and when the screen goes off. Other Telegram apps still show them. A forgotten PIN is reset
  only by logging out.
- In the message menu: repeat, forward without author, and details with the exact time, the ID and the file size.
  Each can be switched off. Protected, secret and self-destructing messages cannot be repeated or forwarded.
- An optional question before a call, a voice or round message, a sticker or a GIF.
- A filter for channels and groups. It folds posts marked as advertising and messages with chosen words into one
  line; a tap shows them. Telegram's own sponsored messages are not touched.
- Stories above the chats and the own phone number can be hidden on this phone.
- Hats and glasses for the pet that open with levels. It sleeps at night and is glad about new messages.
- 15 achievements on a graphite card. Voice messages, round videos and stickers are counted from this version on.
- The year in review as stories, with a picture to share that has no names. It counts private messages stored on
  this phone.
- A quick setup after a new installation: style, colours and pet. It is also in the mod settings.
- Search in the mod settings.

#### Fixed
- The background of some buttons could be drawn outside them.

## 1.2 (beta)

One release. Its test builds differ only in the build number; the first ones were named 1.2-beta1 to
1.2-beta5.

### Build 7436, 2026-12-26

Tested: the code compiles, the unit tests pass, and the mod's screens, the chat list and Settings were drawn
on a test bench outside the app, in light and dark. **Not tested on a phone yet.**

#### Added
- “Graphite”, PrimmGram's own colours: near-black and champagne in the dark, warm white, ink and bronze in the
  light. They are now the default for everyone who never chose colours; before, Android 12 and later took them
  from the wallpaper. Appearance, Colours, “Wallpaper” brings that back.
- A “Graphite” app icon.
- A stage for the pet with its name, level and three bars, and a preview of the banner as a small profile.

#### Changed
- The first page of the mod settings: a graphite card, tiles with pictures for the pet, the banner and the other
  features, and short sections. The former long list is split into pages; every setting is still there.
- Voices, fonts, colours and themes are chosen from pictures. Long explanations are behind “More”.
- Studio has four tabs. The month in numbers has a ring and four tiles. The pet's menu has drawn icons.
- With the Graphite colours, chats lie on the same clean cards as the settings, and icon tiles share one metal.
- Captions in the dark are brighter, sliders match switches, and the header is one sheet with the page.

### Build 7435, 2026-12-26

Tested: the code compiles, the unit tests pass, and the banner was drawn on a test bench outside the app.
**Not tested on a phone yet**, and neither is publishing a banner or loading one from Telegram.

#### Added
- A banner behind the profile photo, from any picture, with a slider for its position. The name below stays on
  the usual background.
- Others can see it too. Telegram has no place for banners, so on request the picture is posted to the person's
  own public channel, with `#PrimmBanner`, and that channel is shown in the profile. PrimmGram finds the post
  when such a profile is opened, at most once in 20 minutes. Other apps show only the channel.
- Banners of other people can be turned off; then nothing is searched for.

### Build 7434, 2026-12-26

Tested: the code compiles and the unit tests pass. Touches and animations of the pet were run on a test
bench outside the app. **Not tested on a phone yet.**

#### Added
- A pet over the main window: four to choose from, or an own picture. A plain background is removed on the
  phone, and a photo with a busy one becomes round. Tap to stroke, hold for the menu, drag to move.
- It has food, joy, energy and levels. Sent messages feed it a little; it never dies. Off until chosen.
  Between its short movements nothing is redrawn, and it rests in power saving. All of it stays on the phone.

### Build 7433, 2026-12-26

Tested: the code compiles and the unit tests pass. The portrait picture was checked as a rendered
preview with made-up data. **Not tested on a phone yet.**

#### Added
- “Tricks” in the menu of a chat. The voice changer moved there from its own item.
- Live messages: a text types itself, decodes itself, or comes after a countdown or hearts. It is one
  message with up to nine edits, about a second apart, so every Telegram app shows it. If Telegram limits
  the edits, the full text is put in place at once. Not in secret chats, slow mode or paid messages.
- Emoji cipher: a text locked with a password (AES-256-GCM, key from PBKDF2 with HMAC-SHA256) and written
  in emoji. Passwords stay in memory until the app is closed. This does not replace secret chats.
- Chat portrait: a picture with who writes more, favourite emoji and words and the busiest hour. It counts
  up to 12,000 messages this phone already has and sends nothing by itself. Not for chats that forbid saving.

### Build 7432, 2026-12-26

Tested: the code compiles and the unit tests pass. **Not tested on a phone yet.**

#### Added
- “Tricks” at the top of the PrimmGram settings.
- Voice changer for voice messages and round videos: deep, chipmunk, robot, alien, radio and echo. The
  change happens on the phone while recording, so any Telegram app plays it. It is also in the chat menu,
  and a short notice names the voice when a recording starts. Off by default; calls are not changed.
- Live words: phrases such as “happy new year” play a short effect in the open chat. Own phrases with
  own emoji can be added. On by default; follows the system animation setting and the power saver.
- Edit history: hold an edited message to read its earlier texts. Off by default and kept only on the
  phone. It works for edits received while it is on, if the phone already had the message. Secret chats,
  spoilers, protected and disappearing messages are left out. Deleting a message or a chat deletes its history.

### Build 7431, 2026-12-25

Tested: the code compiles and the unit tests pass. **Not tested on a phone yet.**

#### Fixed
- A round video sent from PrimmGram arrived as an unsupported message for both sides. The likely
  cause is its size: Telegram's own library takes round videos up to 640 x 640, and PrimmGram
  offered 720p and 1080p. Round videos already sent this way cannot be repaired.

#### Changed
- Round video quality: 640p replaces 720p and 1080p, and the bitrate goes up to 2 Mbps, as in
  Telegram. A higher saved choice becomes 640p. The camera still records from up to 1080p.

### Build 7430, 2026-12-25

Tested: the code compiles and the unit tests pass. **Not tested on a phone yet.**

#### Fixed
- Messages that Telegram's server marks as unsupported stayed that way in the cache. A chat now asks
  for each of them again once per start of the app, and the button on the message does it any time.
- If the server still does not send the content, PrimmGram says so and offers to open the message in
  the official Telegram app. It no longer asks to update Telegram.
- “Update” prompts linked to the wrong repository.

### Build 7429, 2026-12-24

Tested: the code compiles and the unit tests pass. The glass shader was compiled with Android's
shader compiler, and its picture was checked on a computer. **Nothing in this beta has been tested
on a phone yet.**

#### Added
- Liquid Glass and Prism: a new lens for glass surfaces. The middle stays clear and the edge bends
  the background, with a thin rainbow and a line of light on the rim. The full effect needs Android 13
  or later and a phone that is not in Telegram's lowest performance class.
- Bottom bar: one selection that slides between the tabs. In the glass styles it lifts off the bar
  and becomes a lens over the icons. A finger can drag it from tab to tab. Without the full effect,
  the lens only magnifies.
- iPhone switches and sliders show the track through the same lens while they are held.
- Studio and Appearance: a “Light refraction” switch with “Edge bend” and “Rainbow edge” sliders.

#### Fixed
- The glass styles showed no refraction unless “Liquid Glass” was switched on in Telegram's power
  settings, where it is off by default. A glass style now turns it on once, together with blur. A
  later choice of the user is kept.

#### Changed
- Screens, sheets, dialogs, menus, tab pages and pressed buttons move on springs. Screens still cover
  nine tenths of the way in about the same time as before.
- A swipe back goes on at the speed of the finger, and a sheet that is let go no longer crawls back.
- Glass at the medium and high transparency levels lets more of the background through.

### Build 7428, 2026-12-24

Tested: the code compiles, the unit tests pass, the plugin sandbox passes its test in desktop
Chromium, and switches, sliders and story rings were rendered on a computer. **Nothing in this beta
has been tested on a phone yet.**

#### Added
- Studio → Switches and sliders: iPhone and Android switches with a spring. They grow while they are
  pressed, and the iPhone one turns to glass. “By style” picks one for the current style, “Previous”
  keeps the switches of 1.1.
- Studio → Avatars: squareness from round to square in steps of 5 %, for photos, initials, video
  avatars, story rings and home screen widgets. Android shapes avatars in notifications by itself.
- Mod settings → Plugins: JavaScript plugins without access to the network, files or the account.
  Three are built in and off by default. Others install from a file or from the clipboard. See
  [PLUGINS.md](PLUGINS.md) (in Russian).

#### Changed
- PrimmGram's settings with several levels are now chosen with sliders.

## 1.1 (7427), 2026-12-24

Tested: the code compiles and the unit tests pass. **The camera and notification changes below have
not been tested on a phone yet.**

### Fixed
- Camera: when a phone rejected the new camera mode, the app kept retrying it and the preview stayed
  black. It now switches to the previous camera method and remembers this until the app restarts or
  another mode is chosen.
- Camera: a lens is fully released before the next one opens.
- Notifications: PrimmGram's builds have no Firebase push, and Telegram's keep-alive service and
  background connection were off, so messages could wait until the app was opened. Both are now on by
  default in such builds, and the service runs in the foreground with a quiet permanent notification.
  The user's own choice is kept.
- The keep-alive switches in Telegram's notification settings now show and store the value that is
  really used when several accounts are signed in.

### Added
- Mod settings → Notifications: background connection and battery restriction. The section is hidden
  in builds with Firebase push.

### Changed
- 60 FPS is no longer the default. On Android 12 and newer the default is 30 FPS, on low-end phones
  and older versions it is the basic mode. A mode the user has already chosen stays.

## 1.1 previews (7424 to 7426), 2026-12-22 and 2026-12-23
- Camera in chats and stories: 30 and 60 FPS modes, PRO panel (ISO, shutter, white balance, focus,
  stabilisation), direct 4K and HLG recording on supported phones, portrait edge blur.
- Round videos: timer, zoom steps, 720p and 1080p, noise suppression, edge blur and face light.
- Photo filter presets, optional sending of original photos, message sending effects.
- Local crash diagnostics. Nothing is sent automatically.

## 1.0 and 1.0.1, 2026-12-20 to 2026-12-22
- Five styles: Material 3 Expressive, Classic, Liquid Glass, Prism and Pixel 8-bit.
- Mod settings, Studio (shapes, wallpapers, tab order, theme codes), chat fonts, snow and weather,
  four extra launcher icons.
- Opt-in ghost mode with a local bin for deleted incoming private text. Secret chats, media and
  self-destructing messages are excluded.
- Opt-in mutual streaks with a widget, monthly Wrapped, name colours and badges.

## Before 1.0: Material 3 Expressive redesign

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
