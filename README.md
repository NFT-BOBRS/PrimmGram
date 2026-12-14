# PrimmGram

**PrimmGram is an unofficial, third-party messaging client for the Telegram network.**
It is not made, endorsed or supported by Telegram. It is built on the open-source
[Telegram for Android](https://github.com/TelegramMessenger/Telegram-Android) client
(version 13.4.6) and uses Telegram's official servers and API with its own API credentials.

Status: **early development (Phase 3: Russian localization).** Russian is the default language and
the main tabs are Чаты, Контакты, Настройки, Профиль; see the roadmap below. Nothing has been built
as an APK or tested on a device yet.

## Download

APK builds are produced by GitHub Actions: see [docs/BUILDING.md](docs/BUILDING.md) for how to
download and install them, and [docs/API_CREDENTIALS.md](docs/API_CREDENTIALS.md) for the
credentials a working build needs.

## Roadmap

| Phase | Content | State |
|---|---|---|
| 1 | Research: source, licence, architecture ([report](docs/RESEARCH_REPORT.md)) | done |
| 2 | Foundation: upstream import, package id, credentials, signing, icon, CI | done locally; CI not yet run |
| 3 | Russian by default, PrimmGram strings, four main tabs | done locally (Java compile and resources verified) |
| 4 | Design systems: Material 3 Expressive, Matte, Liquid Glass; global switcher | planned |
| 5 | Main interface: four-tab navigation, chat list, profile, settings | planned |
| 6 | Customisation studio | planned |
| 7 | Ghost Mode (online/read privacy, optional local deleted-message archive) | planned |
| 8 | Testing | planned |
| 9 | Release builds and documentation | planned |

## Documentation

- [docs/RESEARCH_REPORT.md](docs/RESEARCH_REPORT.md): analysis of the upstream code and plan
- [docs/BUILDING.md](docs/BUILDING.md): CI builds, secrets, local builds
- [docs/API_CREDENTIALS.md](docs/API_CREDENTIALS.md): getting an api_id / api_hash
- [docs/UPSTREAM_CHANGES.md](docs/UPSTREAM_CHANGES.md): every upstream file PrimmGram modifies
- [docs/DEVLOG.md](docs/DEVLOG.md): development log
- [docs/REPOSITORY_MIGRATION.md](docs/REPOSITORY_MIGRATION.md): moving PrimmGram to its own repository
- [README.telegram.md](README.telegram.md): upstream Telegram README (unchanged)

## Licence

GNU General Public License v2 or later, as the upstream code ([LICENSE](LICENSE)). Upstream
copyright notices are retained; modified files are marked. Third-party components in
`TMessagesProj/jni` and `TMessagesProj_Modules` carry their own licences.

"Telegram" is a trademark of its owner. PrimmGram uses its own name and logo.
