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
- **Signed with a throwaway key**: no signing secrets are set, so every build has a different
  signature. Android refuses to install it over a previous build: uninstall first (this deletes
  the app's local data; your Telegram account and cloud chats are unaffected).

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
| `PRIMMGRAM_KEYSTORE_BASE64` | Your release keystore, base64-encoded |
| `PRIMMGRAM_KEYSTORE_PASSWORD`, `PRIMMGRAM_KEY_ALIAS`, `PRIMMGRAM_KEY_PASSWORD` | Keystore password, key alias, key password |
| `PRIMMGRAM_GOOGLE_SERVICES_JSON` (optional) | `google-services.json` of *your* Firebase project, raw or base64 |

### Create a signing key (once, on your computer)

```bash
keytool -genkeypair -v -keystore primmgram-release.keystore -alias primmgram \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 primmgram-release.keystore > keystore.b64   # macOS: base64 -i primmgram-release.keystore
```

Put the contents of `keystore.b64` into `PRIMMGRAM_KEYSTORE_BASE64`, and the passwords and alias
into the other three secrets. **Back up the keystore and its passwords somewhere safe**: if they
are lost, no future build can be installed as an update over existing installs.
Never commit the keystore (`*.jks` and `primmgram*.keystore` are git-ignored).

### Firebase (optional, push notifications)

Without Firebase the app still receives messages while Telegram's keep-alive connection runs
(Settings → Notifications → Keep-Alive Service / Background Connection). To try FCM push, create
a Firebase project, add Android apps `com.primmgram.messenger` and `com.primmgram.messenger.dev`,
and store the downloaded `google-services.json` in `PRIMMGRAM_GOOGLE_SERVICES_JSON`.
Whether Telegram's servers deliver pushes through a third-party Firebase project has not been
verified yet.

## Build locally

Requirements (from upstream's Dockerfile and build files): JDK 17+, Android SDK platform 36 and
build-tools 36.0.0, NDK 27.2.12479018, CMake 3.22.1, NASM (x86 ABIs only), ~20 GB free disk.

```bash
git clone https://github.com/NFT-BOBRS/nft-bobrs.git PrimmGram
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
| `PRIMMGRAM_KEYSTORE_FILE` + passwords/alias | unset | Signing key; else the local debug key |
| `PRIMMGRAM_UPDATE_URL` | GitHub releases page | Target of "update the app" prompts |
| `PRIMMGRAM_CCACHE` | unset | `true` compiles native code through ccache |
