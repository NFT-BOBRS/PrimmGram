# APK signing

Android installs an update only if it is signed with the **same certificate** as the installed app.
Every PrimmGram APK must therefore be signed with one permanent key. This page explains how that
key is created, stored and checked.

**Current certificate SHA-256**, pinned in [`signing/certificate-sha256.txt`](../signing/certificate-sha256.txt):
`931387b313e2b5bd25363a3c3d0ee5ff541a90b430a83d9e190d295d59aad535`

## Why the Phase 4 APK did not install over Phase 3

The signing secrets had not been created yet. Without them the build fell back to the Android
debug key of the machine that built it. Each GitHub Actions job runs on a new virtual machine,
which generates a fresh random debug key (`~/.android/debug.keystore`) and is then deleted.
Both builds logged the warning "PRIMMGRAM_KEYSTORE_BASE64 is not set: the APK is signed with a
throwaway debug key". So the Phase 3 and Phase 4 APKs have different certificates, and Android
refuses the update: "App signature doesn't match…".

**The Phase 3 key cannot be recovered.** It existed only on a build machine that was deleted
when the job ended. The workflow never saved it: it caches only `.ccache` and Gradle files, not
`~/.android`. Android's key rotation (APK Signature Scheme v3) would need a proof signed with the
old private key, so the old key can't be bridged to a new one either.

## One-time uninstall

Switching from the throwaway key to the permanent key needs **one** uninstall of the installed
PrimmGram (the debug app is "PrimmGram Dev", package `com.primmgram.messenger.dev`). After that,
every build signed with the permanent key installs as an update and keeps your data.

Uninstalling deletes the app's data on the phone:
- **Kept** (on Telegram's servers): your account, cloud chats, groups, channels, contacts, saved
  messages and cloud media. After reinstalling, log in again with the code Telegram sends.
- **Lost**: **secret chats**, which exist only on the device; the local media cache and
  downloads; app settings, including PrimmGram's Appearance choices; and the logged-in session.
  Save anything important from secret chats before uninstalling.

## Create the permanent key (once)

Run `scripts/create-signing-key.sh` on a device you control. It:
1. creates a PKCS12 keystore with an RSA 4096 key valid for 10000 days, protected by a random
   32-character password;
2. saves the keystore and a credentials file (password, alias, fingerprint) in `~/primmgram-signing`,
   readable only by you;
3. stores the four secrets in the repository with the GitHub CLI. Secrets are encrypted; workflows
   can use them, but nobody, you included, can read them back;
4. prints the certificate's SHA-256 fingerprint, which is public and safe to share.

It refuses to run if a key already exists in that folder, if the folder is inside a git checkout,
or if the repository already has a `PRIMMGRAM_KEYSTORE_BASE64` secret. This way a key in use
cannot be replaced by accident.

**On a computer** (Linux, macOS, or Windows with Git Bash) with a JDK and the
[GitHub CLI](https://cli.github.com):

```bash
gh auth login
git clone https://github.com/NFT-BOBRS/PrimmGram.git
bash PrimmGram/scripts/create-signing-key.sh
```

**On an Android phone** with [Termux](https://termux.dev) (from F-Droid or GitHub):

```bash
pkg install openjdk-17 gh git
gh auth login
git clone https://github.com/NFT-BOBRS/PrimmGram.git
bash PrimmGram/scripts/create-signing-key.sh
```

**Without the GitHub CLI**: run `bash scripts/create-signing-key.sh --no-upload`, then on github.com
go to the repository's Settings → Secrets and variables → Actions → New repository secret, and add:

| Secret | Value |
|---|---|
| `PRIMMGRAM_KEYSTORE_BASE64` | contents of `primmgram-release.keystore.base64.txt` |
| `PRIMMGRAM_KEYSTORE_PASSWORD` | the password from `primmgram-signing-credentials.txt` |
| `PRIMMGRAM_KEY_PASSWORD` | the same password |
| `PRIMMGRAM_KEY_ALIAS` | `primmgram` |

Then delete `primmgram-release.keystore.base64.txt` and keep the keystore and the credentials file.

### Back it up

Copy the `~/primmgram-signing` folder (keystore and credentials file) to a private, backed-up
place, for example an encrypted password manager. If the key is lost, no future build can update
existing installs, and everyone would have to uninstall once more. Never commit the keystore or
the password, and never send them to anyone. `.gitignore` excludes keystores and the script's
files.

## How CI uses and checks the key

- `.github/workflows/build-apk.yml` writes the keystore from `PRIMMGRAM_KEYSTORE_BASE64` into the
  job's temporary folder (deleted with the machine). It checks that the alias and password open it
  before building, and sets `PRIMMGRAM_REQUIRE_SIGNING=true`.
- With that set, Gradle (`TMessagesProj_App/build.gradle`) fails instead of falling back to a debug
  key. Debug and release builds use the same key.
- **A build fails if the signing secrets are missing.** The only exception is a pull request from
  a fork, which gets no secrets. It builds with a throwaway key and its file name ends in
  `-THROWAWAY-KEY`.
- APKs carry v1, v2 and v3 signatures: v1 and v2 cover every Android version PrimmGram supports,
  and v3 makes a later key rotation possible.
- After the build, `apksigner verify --print-certs` checks the signature (v1 and v2 are required) and reads the
  certificate's SHA-256. The build **fails** if it differs from the fingerprint pinned in
  [`signing/certificate-sha256.txt`](../signing/certificate-sha256.txt). The fingerprint appears in
  the run's summary and as a notice.
- Package names are unchanged: `com.primmgram.messenger` (release) and
  `com.primmgram.messenger.dev` (debug).

`TMessagesProj/config/release.keystore` is Telegram's public dummy keystore from the upstream
source. Only upstream's other app modules use it, and it never signs a PrimmGram APK.

## Check an APK yourself

```bash
apksigner verify --print-certs PrimmGram.apk     # Android SDK build-tools
keytool -printcert -jarfile PrimmGram.apk         # any JDK
```

The certificate's SHA-256 must match `signing/certificate-sha256.txt`.

## Local builds with the same key

To build locally an APK that installs over CI builds, put these lines in the git-ignored
`local.properties`:

```properties
PRIMMGRAM_KEYSTORE_FILE=/home/you/primmgram-signing/primmgram-release.keystore
PRIMMGRAM_KEYSTORE_PASSWORD=...
PRIMMGRAM_KEY_ALIAS=primmgram
PRIMMGRAM_KEY_PASSWORD=...
```

Without them, local builds are signed with your computer's debug key and install only as a fresh
app.

## If the key is ever compromised

Create a new key, then sign the next build with key rotation
(`apksigner rotate --out lineage --old-signer --ks old.keystore --new-signer --ks new.keystore`, and
`apksigner sign --lineage lineage ...`). Rotation needs the old key, so keep the backup even after
rotating.
