# Telegram API credentials (api_id / api_hash)

Every Telegram client identifies itself to Telegram's servers with an **api_id** and **api_hash**.
Telegram's own README asks third-party apps to obtain their own; PrimmGram does not reuse the
official Telegram app's credentials. Until you add yours, PrimmGram builds fine but **cannot sign in**.

## 1. Get your api_id and api_hash

1. Open <https://my.telegram.org> in a browser and sign in with your phone number
   (the confirmation code arrives in your Telegram app).
2. Choose **API development tools**.
3. Fill in the form, for example:
   - App title: `PrimmGram`
   - Short name: `primmgram` (5–32 letters/digits)
   - Platform: `Android`
   - URL and description: optional
4. Submit. The page shows **App api_id** (a number) and **App api_hash** (32 hex characters).

Treat the api_hash like a password: do not paste it into issues, chats or commits.
Read Telegram's API Terms of Service (<https://core.telegram.org/api/terms>) before you publish
builds; your api_id is responsible for the client's behaviour.

> Note: any value compiled into an APK can be extracted from it by a determined person. Keeping
> the credentials out of the repository stops casual leaks and lets you rotate them; it cannot
> make them secret from people who have the APK.

## 2. Add them to GitHub (for the automatic APK build)

Repository → **Settings → Secrets and variables → Actions → New repository secret**:

| Secret name           | Value                         |
|-----------------------|-------------------------------|
| `PRIMMGRAM_API_ID`    | your api_id, e.g. `1234567`   |
| `PRIMMGRAM_API_HASH`  | your 32-character api_hash    |

The next run of the **Build APK** workflow picks them up. Runs without them still produce an APK,
named `...-NO-API-KEYS.apk`, which installs but cannot log in.

## 3. Or add them for a local build

Put them in `local.properties` in the repository root (this file is git-ignored):

```properties
sdk.dir=/path/to/Android/sdk
PRIMMGRAM_API_ID=1234567
PRIMMGRAM_API_HASH=0123456789abcdef0123456789abcdef
```

Environment variables or `-PPRIMMGRAM_API_ID=...` Gradle properties work too
(see `gradle/primmgram.gradle` for the lookup order).

## How it is wired

`gradle/primmgram.gradle` reads the values and validates their format →
`TMessagesProj/build.gradle` turns them into `BuildConfig.PRIMMGRAM_API_ID` / `PRIMMGRAM_API_HASH` →
`org.telegram.messenger.BuildVars.APP_ID` / `APP_HASH`. The api_id is passed to the native
networking layer in `ConnectionsManager.init(...)`; both values are sent with `auth.sendCode`
in `LoginActivity`.
