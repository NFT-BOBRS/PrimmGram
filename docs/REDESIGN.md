# PrimmGram Material 3 Expressive redesign

This document records what the Material 3 Expressive (M3E) redesign changes, screen by screen, and
how far each screen has got. Each screen gets one of four statuses:

- **Restyled (structure)**: the screen's shapes, layout, typography or components changed, not
  only its colours.
- **Partial**: some of the screen's components changed structurally and the rest only follow the
  Material colours.
- **Colours only**: the screen takes the Material colour scheme (dynamic, PrimmGram or custom
  colour) through the theme-colour mapping, plus any shared component listed below. Its layout is
  Telegram's.
- **Not changed**: Telegram's look, including its colours.

Code changes apply only under the Material 3 Expressive design system (the default). Two parts of
PrimmGram's identity apply in every design system, because they are resources: the icon set (see
"PrimmGram identity" below) and the launch splash. The upstream behaviour of every screen is
unchanged: the same actions, the same flows, the same data.

## Material navigation and conversation pass

This pass changes the native views. Existing adapters, controllers and touch handlers still
own the interactions. The checklist below describes the earlier baseline. These entries
supersede its corresponding rows.

| Area | Changes | Boundaries |
|---|---|---|
| Lists | Dialogs use inset tonal rows with distinct unread, pinned and selected states. Selected rows gain an outline. Plain people and file lists share a row treatment. | Archive pull, topic thumbnails, swipe actions and story rings retain their existing drawing. |
| Settings | Grouped lists using the standard bitmap decoration gain 2dp gaps and small inner corners between regular rows. Default settings and switch rows are 56dp. Permission switches keep their glyphs and use the Material track. | Lists drawing their own corners and moving sections use their original masks. |
| Navigation | Solid navigation and attachment surfaces, attachment indicators, adaptive compose and contact buttons, a scrolling story title and folder indicators. | Long labels, narrow windows and larger text can collapse the action to an icon. The localized name remains available to accessibility services. |
| Chats | Leading title group in LTR, stronger name hierarchy, asymmetric composer, recording and send surfaces, reply previews, reaction chips and picker, inline bot buttons, poll images, emoji and sticker controls. | Audio recording, per-chat colour providers, message measurement and keyboard animation still use Telegram code. |
| Other surfaces | Profile actions, call toggles, gallery thumbnails, media toolbar, audio player, text fields, menus, undo and empty states. | The full-screen call composition, media gestures, most illustrations and uncommon icons remain unchanged. |

### Verification for this pass

The JVM suite includes MaterialLayoutTest for priority, extended action sizing and 768
text/background combinations across eight seed colours, three surfaces and both modes.
These checks cover built-in palettes. They do not verify custom themes, a real Android
render or interaction with assistive technology.

Before merging, check on Android:

- Open, select, swipe, pin and archive a conversation. Repeat with folders, topics, three-line
  previews and visible stories. Check the split-screen selection indicator.
- Test compose and new contact with a long translation, large font and a narrow window.
  Tap immediately outside the collapsed button. That tap should reach the list.
- Test reply, forward, selection, bot actions, reactions and voting. Record, lock and cancel
  voice messages. Send files and photos, including a spoiler, and open the media viewer.
- Check private and group profiles, switches with lock icons, permissions, calls and TalkBack.
- Switch between dark, light, wallpaper, custom and per-chat themes. Check RTL and reduced motion.

## Earlier verification

| What | How | Result |
|---|---|---|
| Java compiles (`:TMessagesProj:compileDebugJavaWithJavac`) | local Gradle, after every milestone | passed |
| App resources (`:TMessagesProj_App:processAfatDebugResources`) | local Gradle, after new strings and drawables | passed |
| Design unit tests (`com.primmgram.design.*`: colours, shapes, springs, spring values) | local JVM tests | 20 tests passed |
| Signed APK | GitHub Actions; signature and pinned certificate checked by `apksigner` in the workflow | see the build result in the change log |
| On-device behaviour, screenshots | **not run here**: no Android emulator (no KVM) in the build environment | **untested** |

Nothing in the checklist below has been seen running on a device yet. It is the result of the code
changes, compiled and unit-tested, and needs a check on a phone. The geometry of the welcome
illustration was previewed with the same shape maths outside Android. That preview is not a
screenshot of the app.

## Design language

| Element | Implementation |
|---|---|
| Colour | Material tonal scheme from the wallpaper (Android 12+), PrimmGram violet or a custom colour; light, dark and system modes (`com.primmgram.design`) |
| Shapes | Corner scale 4/8/12/16/20/28/32/48/full (`ShapeTokens`), scaled by the corner setting; expressive polar shapes (cookie, clover, sunny, soft burst, flower) with morphing (`ShapeMath`) |
| PrimmGram identity | Action buttons (FABs, send and voice) are **rounded squares**, while text buttons and fields are **pills**. The welcome screen uses PrimmGram's own illustration and mark. Corners stay at Material's values, not exaggerated |
| Motion | Material spring tokens (expressive and standard, spatial and effects) evaluated analytically (`SpringCurve`, `SpringValue`); scaled by the motion-speed setting; still when the system turns animations off |
| Typography | Material type scale (`TypeScale`): headline titles on the welcome and login screens, body and label sizes for new components |
| Progress | Material 3 Expressive loading indicator (morphing shape) for indeterminate spinners of 24dp or more |
| Accessibility | Components announce as Android's own (button, switch); reduced motion respected by every new animation; colours come from Material's contrast-checked tones |

## PrimmGram identity (creative pass)

| Part | What it is | Where |
|---|---|---|
| Tab glyphs | Original glyphs for Chats, Contacts, Settings (a six-lobed cookie, not a gear), News and Calls. Outline when idle, filled when selected; the change morphs on an expressive spring with a short swell, and the cookie turns one lobe. Interruptible; nothing allocated while drawing | `PrimmGlyphs`, `PrimmTabIconDrawable`, `GlassTabView` (main tabs, Material only) |
| Icon set | 45 original vector icons in one style (24-unit grid, 1.8-unit round strokes, soft corners): the Settings list, header search and overflow, composer attach/mic/send, and the message menu (reply, forward, copy, delete, edit, pin, unpin, select, info, share, link, download, translate, retry, report, save, replies, favourite) | `res/drawable-anydpi/*.xml`, generated by `tools/primm_icons.py`. They override Telegram's files of the same name, which stay in the tree untouched. Many less common icons are still Telegram's |
| Launch splash (Android 12+) | A disc blooms from a circle into a twelve-lobed cookie while it turns, then PrimmGram's bubble springs in and the prism lights up (about 450 ms, the system's splash duration) | `res/drawable/primm_splash.xml`, generated by `tools/primm_splash.py`; `values-v31`, `values-night` styles |
| Empty states | Original illustrations from expressive shapes in the current colour scheme (two bubbles; an empty folder; a folder taking a chat). Layers spring in one after another; a tap replays; nothing animates while idle | `PrimmIllustrationDrawable`, `DialogsEmptyCell` (chat list and folders, Material only) |
| Scroll-responsive header | The chat list header is flat surface while the list is at the top (and skips the blur pass there); once content scrolls under it, it springs to the tonal surface container and the existing hardware frosted blur shows through (Android 12+; older versions get the tonal change without blur) | `DialogsActivity.drawMaterialHeader` |
| Motion policy | One switch for all PrimmGram motion: state changes follow the system animator setting; continuous decorative motion also stops on Telegram's power saver | `MotionPolicy` |

### Animation coverage

The requested list, and whether PrimmGram changed it. "Telegram's" means the animation already in
Telegram 13.4.6, kept as it is (it works, so it was not replaced for the sake of it).

| Animation | Status |
|---|---|
| Switching navigation tabs | **New**: glyph morph on a spring, plus the springing indicator pill (earlier phase) |
| Button presses | **New** on `ExpressiveButton` (corners square on a spring); Telegram's ripple elsewhere |
| Loading | **New**: M3E morphing loading indicator |
| Auth screen | **New** welcome illustration that morphs with the pages; login transitions are Telegram's |
| Launch | **New** animated splash (Android 12+) |
| Empty states | **New** spring entrance |
| App bar on scroll | **New** tonal and blur lift on the chat list header; other screens are Telegram's |
| Opening and closing chats, opening profiles | Telegram's (slide with parallax); no shared-element transition yet |
| Expanding menus, bottom sheets | Telegram's (with the Material shapes from the earlier phases) |
| Sending messages, mic and send switch, selecting messages | Telegram's |
| Keyboard | Telegram's synchronised keyboard animation |
| Opening media | Telegram's zoom from the thumbnail |
| Expanding search | Telegram's |
| Theme change | Telegram's circular reveal |

## Shared components

| Component | Change | Used by |
|---|---|---|
| `ExpressiveButton` (new) | Filled, tonal, outlined and text buttons; round at rest, corners square on press on a fast spring; Material state layer | Welcome screen |
| `PageIndicatorView` (new) | Pill page indicator that follows the pager | Welcome screen |
| `WelcomeHeroView` (new) | Morphing expressive shapes per page, turning back shape, page icons | Welcome screen |
| `LoadingIndicatorDrawable` (new) | M3E loading indicator | `RadialProgressView` (all screens) |
| `FragmentFloatingButton` | Material FAB: 16dp rounded square, primary container colours, elevation 3; 56dp on the chat list, contacts and login | Chat list, contacts, login, group creation, calls, 2-step verification, invites, topics |
| `RecyclerListView` | Optional selector insets: Material's inset, rounded pressed state | Chat list, contacts |
| `FragmentSearchField` | Material search bar colours (surface container high, variant icons and hint) | Chat list and other screens using the shared search field |
| `BottomSheet` | Sheet surface with 28dp top corners and a soft shadow, same padding as before | All bottom sheets that use the base background |
| `RadialProgressView` | M3E loading indicator for indeterminate spinners of 24dp or more | All screens with such spinners |
| `Switch` | Material 3 switch (outlined track and small thumb off, filled track and larger thumb on), scaled to the existing 20dp view | All settings rows with switches (switches with icons keep Telegram's drawing) |
| `AlertDialog` (earlier phase) | 28dp container, 24sp title | All dialogs |
| `ActionBarPopupWindow` (earlier phase) | 16dp menu shape with shadow | Context menus, popups |
| Main tabs (earlier phase) | Material navigation bar indicator | Bottom navigation (Чаты, Контакты, Настройки, Профиль) |

## Screen checklist

### Onboarding and authorisation

| Screen | Status | What changed |
|---|---|---|
| Welcome (intro) | Restyled (structure) | PrimmGram illustration replaces Telegram's GL animation; page 1 shows PrimmGram's name and what it is; headline/body type; pill indicator; shape-morphing filled button; text-button language switch; 48dp circular theme toggle |
| Phone number | Partial | Headline title; Material FAB; fields are Telegram's outlined fields in Material colours |
| Country selection | Colours only | |
| Code entry (SMS, call, email, fragment) | Partial | Headline title; filled tonal code boxes (12dp) with a 2dp focus outline and larger digits |
| Two-step verification password | Partial | Headline title; Material FAB |
| Account setup (name, photo) | Partial | Headline title; Material FAB |
| Loading and error states during login | Partial | Spinners of 24dp or more are the M3E loading indicator; error dialogs use the Material dialog |

### Main screens

| Screen | Status | What changed |
|---|---|---|
| Bottom navigation (4 tabs) | Restyled (structure) | Material indicator and label; PrimmGram's own glyphs that morph on selection; exactly Чаты, Контакты, Настройки, Профиль |
| Chat list | Partial | Inset rounded pressed state; 56dp Material FAB with the stories button centred above; Material search bar; scroll-responsive tonal header; PrimmGram empty-state illustrations; row typography and avatars are Telegram's |
| Folders (tabs) | Colours only | Telegram's pill selector already matches a tonal tab |
| Archive | Partial | Same list as the chat list |
| Search | Partial | Material search bar; results lists are Telegram's |
| Contacts | Partial | Inset rounded pressed state; 56dp Material FAB |
| Stories row | Colours only | |
| Unread counters | Colours only | Already pills |
| Selection mode | Colours only | |

### Conversations

| Screen | Status | What changed |
|---|---|---|
| Message bubbles | Restyled (structure) | No tail; large corners, small corners on the sender's side where messages group and at the bottom of a group; content positions unchanged |
| Header | Colours only | |
| Composer | Partial | Send and voice buttons rest as 14dp rounded squares; the input field is Telegram's pill |
| Attachment menu, emoji and stickers | Partial | Bottom sheet surface (28dp) where the base sheet background is used |
| Voice and video messages | Colours only | Recording animations unchanged |
| Reactions, reply, forward, pinned bar | Colours only | |
| Context menu on messages | Partial | Material menu shape (earlier phase) |
| Polls, bots, media previews | Colours only | |

### Profiles, groups and channels

| Screen | Status | What changed |
|---|---|---|
| User, group and channel profile | Partial | Action buttons form a Material connected button group; header and lists are Telegram's |
| Members, permissions, administrators | Partial | Material switches where the switch has no icon (permission switches with lock or check icons keep Telegram's drawing); lists are Telegram's |
| Creating and editing groups and channels | Partial | Material FAB |
| Posts and comments | Colours only | Bubbles as in conversations |

### Settings

| Screen | Status | What changed |
|---|---|---|
| Main settings | Restyled (structure) | Tonal round icon containers in each item's hue; Material row heights (56/72dp); grouped sections |
| Appearance (PrimmGram) | Restyled (structure) | PrimmGram's own screen: theme mode, colour source, swatches |
| Privacy, notifications, data, devices, language | Partial | Material switches; grouped sections; rows are Telegram's |
| Account switching | Colours only | |

### Other

| Screen | Status | What changed |
|---|---|---|
| Calls | Colours only | Call log uses the Material FAB |
| Gallery, media viewer | Not changed | The viewer is dark and photo-first by design |
| File picker, music player | Partial (unverified) | Sheet surface where the sheet uses the base background; sheets that draw their own background are unchanged |
| Dialogs | Restyled (structure) | 28dp container, headline title (earlier phase) |
| Context menus, popups | Restyled (structure) | 16dp menu shape with shadow (earlier phase) |
| Bottom sheets | Partial | 28dp top corners and shadow; no drag handle was added, because many sheets draw their own headers |
| Loading states | Partial | M3E loading indicator for spinners of 24dp or more |
| Empty, error and permission states | Colours only | |

## Earlier backlog (see the updated table above)

- Large and medium collapsing top app bars on the main screens and in settings.
- Shared-element transitions between the chat list and a chat.
- Bottom-sheet drag handles, chosen sheet by sheet.
- Chat header, attachment menu, media viewer, call screen: structural restyling. Empty states
  outside the chat list (contacts, search, media) still use Telegram's animations.
- The rest of Telegram's icons (several hundred less common ones), and the remaining Lottie icons.
- Scroll-responsive headers on screens other than the chat list; edge fading.
- Shared-element transitions; new animations for opening chats and media.
- On-device testing, before/after screenshots, and checking performance on a low-end phone. No
  frame rate has been measured: the new drawing code allocates nothing per frame and only redraws
  while something moves, but that is a property of the code, not a measurement.
