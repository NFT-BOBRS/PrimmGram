# PrimmGram design engine

Package `com.primmgram.design`. One place decides how PrimmGram looks; Telegram's screens read
from it through Telegram's own theme, so every screen follows without per-screen colour code.

## Design systems

Settings → Mod settings → Interface style offers Material 3 Expressive (default), Liquid Glass,
Prism UI, Classic and Pixel · 8-bit. Classic keeps the original layout. All five retain mod settings,
launcher icons, snow, streaks and profile badges.

Pixel uses stepped edges for controls and text bubbles, bitmap-style navigation icons and the
bundled Primm Grid fonts. Its chat font and Studio wallpaper have separate preferences. Switching
back restores the previous choices. A wallpaper set for a single conversation takes precedence.
Studio's Pixel peaks landscape follows the active day or night theme. Photos and emoji keep their
original resolution. The optional weather effects follow the same grid as the controls.

Liquid Glass has three transparency levels for buttons and live surfaces. Live blur surfaces use a lighter tint and a bright
rim. Refraction uses the existing Android 13+ renderer where enabled by the device and power
settings. Shared button selectors use a translucent capsule, directional highlights and a
spring that follows the touch hotspot. These buttons work without capturing the screen.
Custom-drawn controls can supply their own backgrounds and motion.

## Tokens

| Token set | Class | Content |
|---|---|---|
| Colour | `ColorScheme`, `TonalPalette`, `ColorRole` | Material 3 roles (primary, containers, surfaces, outline, error...) from tonal palettes; light and dark tones per role |
| Shape | `ShapeTokens` | Material shape scale (4, 8, 12, 16, 20, 28, 32, 48dp, full); dialog 28, menu 16, buttons full; scaled by a corner-radius setting |
| Motion | `MotionTokens` | Material 3 Expressive springs (expressive fast/default/slow spatial, standard, effects); scaled by an animation-speed setting |
| Type | `TypeScale` | Material type scale sizes |

Colour maths (`ColorMath`) uses CIE L\*a\*b\* / LCh: a palette's tone is L\*, so tone 40 and tone 90
of every palette have the same contrast, as Material's roles require. (Material's own utilities use
CAM16; LCh gives the same tone guarantee with less code.) On Android 12+, wallpaper colours come
from the system palettes (`system_accent1..3`, `system_neutral1..2`), whose tones are used exactly.
`DesignColorTest` checks tones, gamut handling, and that text/background role pairs reach 4.5:1
for several seeds in light and dark.

## How colours reach Telegram's screens

1. Telegram computes the theme's colour table (`Theme.refreshThemeColors`).
2. `DesignEngine.buildThemeOverrides` maps it (`ThemeColorMapper`, `TelegramThemeKeys`):
   interface keys take explicit Material roles (backgrounds, text, action bar, switches, buttons,
   bubbles, composer, tabs); other neutral keys keep their L\* in the neutral palette; keys with the
   theme's accent hue keep their L\* in the primary palette; avatar, chart, premium, call, story,
   gift, code and other semantic colours are never changed.
3. `Theme.getColor` returns the mapped colour.
4. A settings or wallpaper change re-applies the theme through Telegram's theme switch, which
   recolours open screens and rebuilds those behind them.

Cloud and custom themes keep their own colours. Chat themes set per chat (ResourcesProvider) are
not changed.

## Settings

`DesignSettings` (device-local SharedPreferences `primmgram_design`, never sent anywhere): design
system, colour source (wallpaper / PrimmGram / custom seed / Telegram theme), custom seed, corner
scale and motion speed. The Appearance screen offers the theme mode (light/dark/system, through
Telegram's day/night themes and auto-night) and the colour source. Corner scale, motion speed,
transparency and backgrounds are stored/prepared for the customisation studio (Phase 6) and not
offered yet.
