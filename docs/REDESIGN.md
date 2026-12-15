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

All changes apply only under the Material 3 Expressive design system (the default). The upstream
behaviour of every screen is unchanged: the same actions, the same flows, the same data.

## Verification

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
| Bottom navigation (4 tabs) | Restyled (structure) | Material indicator and label (earlier phase); exactly Чаты, Контакты, Настройки, Профиль |
| Chat list | Partial | Inset rounded pressed state; 56dp Material FAB with the stories button centred above; Material search bar; row typography and avatars are Telegram's |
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

## Not done yet (remaining work)

- Large and medium collapsing top app bars on the main screens and in settings.
- Segmented M3E list items (2dp gaps, small inner corners) inside settings sections.
- Shared-element transitions between the chat list and a chat.
- Bottom-sheet drag handles, chosen sheet by sheet.
- Chat header, attachment menu, media viewer, call screen, empty states: structural restyling.
- Extended FAB (with label) on the chat list.
- On-device testing, before/after screenshots, and checking performance on a low-end phone.
