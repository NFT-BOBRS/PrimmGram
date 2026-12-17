# PrimmGram

**PrimmGram is an unofficial, third-party messaging client for the Telegram network.**
It is not made, endorsed or supported by Telegram. It is built on the open-source
[Telegram for Android](https://github.com/TelegramMessenger/Telegram-Android) client
(version 13.4.6) and uses Telegram's official servers and API with its own API credentials.

Status: **early development (Phase 4: Material 3 Expressive, first pass).** Russian is the default
language and the main tabs are Чаты, Контакты, Настройки, Профиль. A Phase 3 build was installed
and tested on a device (login and calls work); Phase 4 builds have not been tested on a device yet.

## Download

APK builds are produced by GitHub Actions: see [docs/BUILDING.md](docs/BUILDING.md) for how to
download and install them, and [docs/API_CREDENTIALS.md](docs/API_CREDENTIALS.md) for the
credentials a working build needs.

## Roadmap

| Phase | Content | State |
|---|---|---|
| 1 | Research: source, licence, architecture ([report](docs/RESEARCH_REPORT.md)) | done |
| 2 | Foundation: upstream import, package id, credentials, signing, icon, CI | done; CI builds APKs |
| 3 | Russian by default, PrimmGram strings, four main tabs | done; tested on a device |
| 4 | Design systems: Material 3 Expressive, Matte, Liquid Glass; global switcher | in progress: Material 3 Expressive redesign of the screens, see the [screen checklist](docs/REDESIGN.md) ([design engine](docs/DESIGN_ENGINE.md)); Liquid Glass available in Appearance, Matte pending |
| 5 | Main interface: four-tab navigation, chat list, profile, settings | planned |
| 6 | Customisation studio | planned |
| 7 | Ghost Mode (online/read privacy, optional local deleted-message archive) | planned |
| 8 | Testing | planned |
| 9 | Release builds and documentation | planned |

## Documentation

- [docs/RESEARCH_REPORT.md](docs/RESEARCH_REPORT.md): analysis of the upstream code and plan
- [docs/BUILDING.md](docs/BUILDING.md): CI builds, secrets, local builds
- [docs/SIGNING.md](docs/SIGNING.md): the permanent signing key, fingerprint checks, one-time uninstall
- [docs/API_CREDENTIALS.md](docs/API_CREDENTIALS.md): getting an api_id / api_hash
- [docs/UPSTREAM_CHANGES.md](docs/UPSTREAM_CHANGES.md): every upstream file PrimmGram modifies
- [docs/DESIGN_ENGINE.md](docs/DESIGN_ENGINE.md): the design engine (tokens, colours, settings)
- [docs/REDESIGN.md](docs/REDESIGN.md): the Material 3 Expressive redesign, screen by screen
- [docs/CHANGELOG.md](docs/CHANGELOG.md): change log
- [docs/DEVLOG.md](docs/DEVLOG.md): development log
- [docs/REPOSITORY_MIGRATION.md](docs/REPOSITORY_MIGRATION.md): moving PrimmGram to its own repository
- [README.telegram.md](README.telegram.md): upstream Telegram README (unchanged)

## Licence

GNU General Public License v2 or later, as the upstream code ([LICENSE](LICENSE)). Upstream
copyright notices are retained; modified files are marked. Third-party components in
`TMessagesProj/jni` and `TMessagesProj_Modules` carry their own licences.

"Telegram" is a trademark of its owner. PrimmGram uses its own name and logo.
