# Building PrimmGram and installing the APK

## Download an APK built by GitHub Actions

Every push to `main` or a `claude/**` branch runs the **Build APK** workflow
(`.github/workflows/build-apk.yml`). To get its APK:

1. Open the repository on GitHub → **Actions** tab → **Build APK**.
2. Click a run with a green check mark.
3. Scroll to **Artifacts** at the bottom of the run page and download
   `PrimmGram-<version>-<type>-<abi>-<commit>.apk` (GitHub delivers it as a `.zip`; unzip it).
4. Copy the `.apk` to your phone and open it. Android will ask you to allow installing apps from
   that source (browser or file manager) the first time.

Artifacts are kept for 30 days. Sign-in to GitHub is required to download them.

Which APK do I need? The default CI build is **arm64-v8a**, which covers practically every phone
made since about 2017. For an old 32-bit phone run the workflow manually (below) with
`armeabi-v7a`.

Warnings shown in the run summary:

- **NO-API-KEYS** in the file name: the `PRIMMGRAM_API_ID` / `PRIMMGRAM_API_HASH` secrets were not
  set, so the app cannot sign in. See [API_CREDENTIALS.md](API_CREDENTIALS.md).
- Every APK from this repository is signed with PrimmGram's permanent key and checked against the
  pinned certificate fingerprint; a build without the signing secrets fails. See
  [SIGNING.md](SIGNING.md) (including the one-time uninstall when moving from the early throwaway-key
  builds).

### Run a build manually

Actions → **Build APK** → **Run workflow**: choose the branch, `debug` or `release`, and the ABIs
(comma-separated, for example `arm64-v8a,armeabi-v7a`). Each extra ABI repeats the native build.

- `debug`: faster to build, debuggable, logs enabled. Package `com.primmgram.messenger.dev`, shown
  as "PrimmGram Dev".
- `release`: minified with R8, package `com.primmgram.messenger`. Debug and release install side by
  side as separate apps.

## Secrets used by the workflow

| Secret | Purpose |
|---|---|
| `PRIMMGRAM_API_ID`, `PRIMMGRAM_API_HASH` | Telegram API credentials ([how to get them](API_CREDENTIALS.md)) |
| `PRIMMGRAM_KEYSTORE_BASE64` | PrimmGram's permanent signing keystore, base64-encoded (required) |
| `PRIMMGRAM_KEYSTORE_PASSWORD`, `PRIMMGRAM_KEY_ALIAS`, `PRIMMGRAM_KEY_PASSWORD` | Keystore password, key alias, key password |
| `PRIMMGRAM_GOOGLE_SERVICES_JSON` (optional) | `google-services.json` of *your* Firebase project, raw or base64 |

### Signing key

Create it once with `scripts/create-signing-key.sh`; it stores the four signing secrets itself.
Details, backups and fingerprint checks: [SIGNING.md](SIGNING.md).

### Firebase (optional, push notifications)

Without Firebase, PrimmGram keeps its own connection: a foreground service with a quiet permanent
notification, on by default once an account is signed in (Mod settings → Notifications). It costs some
battery, and some manufacturers stop it unless the battery restriction is removed there.

To use push instead:

1. Create your own Firebase project and add the Android app `com.primmgram.messenger` (and
   `com.primmgram.messenger.dev` for debug builds with the suffix).
2. Store the downloaded `google-services.json` in the `PRIMMGRAM_GOOGLE_SERVICES_JSON` secret.
3. Give Telegram the server credentials of that project in the settings of your app at
   <https://my.telegram.org>. Telegram sends pushes only for apps whose credentials it has
   ([documentation](https://core.telegram.org/api/push-updates)). Never put these server credentials
   in the repository or in the APK.

A build with `google-services.json` turns the foreground service off by default. Do step 3 first:
without it neither path would deliver messages. Push delivery has not been verified yet.

To check the connection on a phone: sign in, swipe the app away, wait 10 minutes with the screen off,
send a message from another account. Repeat after a reboot without opening the app.

## Build locally

Requirements (from upstream's Dockerfile and build files): JDK 17+, Android SDK platform 36 and
build-tools 36.0.0, NDK 27.2.12479018, CMake 3.22.1, NASM (x86 ABIs only), ~20 GB free disk.

```bash
git clone https://github.com/NFT-BOBRS/PrimmGram.git PrimmGram
cd PrimmGram
git submodule update --init --recursive --depth=1
cat > local.properties <<'EOF'
sdk.dir=/path/to/Android/sdk
PRIMMGRAM_API_ID=...
PRIMMGRAM_API_HASH=...
PRIMMGRAM_ABIS=arm64-v8a
EOF
./gradlew :TMessagesProj_App:assembleAfatDebug
# APK: TMessagesProj_App/build/outputs/apk/afat/debug/app.apk
```

Configuration keys (environment variable, `-P` Gradle property or `local.properties`), read by
`gradle/primmgram.gradle`:

| Key | Default | Meaning |
|---|---|---|
| `PRIMMGRAM_API_ID` / `PRIMMGRAM_API_HASH` | unset | Telegram API credentials |
| `PRIMMGRAM_ABIS` | all four ABIs | Native ABIs to build |
| `PRIMMGRAM_KEYSTORE_FILE` + passwords/alias | unset | Signing key; else the local debug key ([SIGNING.md](SIGNING.md)) |
| `PRIMMGRAM_REQUIRE_SIGNING` | unset | `true`: fail instead of using a debug key (CI sets it) |
| `PRIMMGRAM_UPDATE_URL` | GitHub releases page | Target of "update the app" prompts |
| `PRIMMGRAM_CCACHE` | unset | `true` compiles native code through ccache |
