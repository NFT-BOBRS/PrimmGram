#!/usr/bin/env bash
# PrimmGram: create the permanent APK signing key, once, on YOUR device, and store it in the
# repository's GitHub Actions secrets. Licensed under GNU GPL v. 2 or later.
#
# The private key and its password never enter the repository: they go to
#   1. the output folder (your backup copy; default ~/primmgram-signing, readable only by you),
#   2. GitHub Actions secrets of the repository (encrypted; workflows can use them, nobody can read them back).
#
# Requirements: bash, keytool (any JDK 11+; Termux on Android: pkg install openjdk-17),
# and for step 2 the GitHub CLI logged in to an account that can edit the repository's secrets
# (gh auth login; Termux: pkg install gh). See docs/SIGNING.md.
#
# Usage: scripts/create-signing-key.sh [--repo OWNER/NAME] [--out DIR] [--no-upload]
set -euo pipefail

REPO="NFT-BOBRS/PrimmGram"
OUT="$HOME/primmgram-signing"
UPLOAD=1
while [ $# -gt 0 ]; do
  case "$1" in
    --repo) REPO="$2"; shift 2 ;;
    --out) OUT="$2"; shift 2 ;;
    --no-upload) UPLOAD=0; shift ;;
    -h|--help) sed -n '2,15p' "$0"; exit 0 ;;
    *) echo "Unknown option: $1" >&2; exit 2 ;;
  esac
done

ALIAS="primmgram"
KEYSTORE="$OUT/primmgram-release.keystore"
CREDENTIALS="$OUT/primmgram-signing-credentials.txt"

command -v keytool > /dev/null || { echo "keytool not found: install a JDK (Termux: pkg install openjdk-17)." >&2; exit 1; }

# Refuse to write the key inside a git working tree: it must never be committed by accident.
mkdir -p "$OUT"
chmod 700 "$OUT"
if git -C "$OUT" rev-parse --is-inside-work-tree > /dev/null 2>&1; then
  echo "Refusing: $OUT is inside a git repository. Choose another --out folder." >&2
  exit 1
fi
if [ -e "$KEYSTORE" ]; then
  echo "Refusing: $KEYSTORE already exists. The signing key must be created only once;" >&2
  echo "to upload an existing key, see docs/SIGNING.md (Restore or move the key)." >&2
  exit 1
fi

if [ "$UPLOAD" = 1 ]; then
  command -v gh > /dev/null || { echo "gh (GitHub CLI) not found: install it or use --no-upload and add the secrets on github.com." >&2; exit 1; }
  gh auth status > /dev/null 2>&1 || { echo "gh is not logged in: run 'gh auth login' first." >&2; exit 1; }
  if gh secret list --repo "$REPO" 2>/dev/null | grep -q '^PRIMMGRAM_KEYSTORE_BASE64'; then
    echo "Refusing: $REPO already has a PRIMMGRAM_KEYSTORE_BASE64 secret. Replacing a signing key in use" >&2
    echo "breaks updates for everyone who installed PrimmGram. Remove the secret on github.com first if you really mean it." >&2
    exit 1
  fi
fi

umask 077
# A random 32-character password. PKCS12 keystores use the same password for the store and the key.
PASSWORD=$(head -c 48 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 32)
[ ${#PASSWORD} -eq 32 ] || { echo "Could not generate a password." >&2; exit 1; }

echo "Creating the signing key (RSA 4096, valid for 10000 days)..."
# The password reaches keytool through an environment variable, never on the command line.
PRIMM_PW="$PASSWORD" keytool -genkeypair -noprompt \
  -keystore "$KEYSTORE" -storetype PKCS12 -storepass:env PRIMM_PW -keypass:env PRIMM_PW \
  -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 10000 -sigalg SHA256withRSA \
  -dname "CN=PrimmGram, O=PrimmGram"
[ -s "$KEYSTORE" ] || { echo "keytool did not create the keystore." >&2; exit 1; }

FINGERPRINT=$(PRIMM_PW="$PASSWORD" keytool -list -v -keystore "$KEYSTORE" -storepass:env PRIMM_PW -alias "$ALIAS" \
  | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' | head -1)

{
  echo "PrimmGram APK signing key. KEEP THIS FILE AND THE KEYSTORE PRIVATE AND BACKED UP."
  echo "Losing them means no future build can update an installed PrimmGram."
  echo
  echo "Keystore file:          primmgram-release.keystore (PKCS12)"
  echo "Key alias:              $ALIAS"
  echo "Keystore password:      $PASSWORD"
  echo "Key password:           $PASSWORD"
  echo "Certificate SHA-256:    $FINGERPRINT"
  echo "Created:                $(date -u +%Y-%m-%dT%H:%M:%SZ)"
} > "$CREDENTIALS"
chmod 600 "$KEYSTORE" "$CREDENTIALS"

if [ "$UPLOAD" = 1 ]; then
  echo "Storing the four signing secrets in $REPO..."
  base64 < "$KEYSTORE" | tr -d '\n' | gh secret set PRIMMGRAM_KEYSTORE_BASE64 --repo "$REPO"
  printf '%s' "$PASSWORD" | gh secret set PRIMMGRAM_KEYSTORE_PASSWORD --repo "$REPO"
  printf '%s' "$PASSWORD" | gh secret set PRIMMGRAM_KEY_PASSWORD --repo "$REPO"
  printf '%s' "$ALIAS" | gh secret set PRIMMGRAM_KEY_ALIAS --repo "$REPO"
  echo "Secrets stored."
else
  base64 < "$KEYSTORE" | tr -d '\n' > "$OUT/primmgram-release.keystore.base64.txt"
  chmod 600 "$OUT/primmgram-release.keystore.base64.txt"
  echo "Add these repository secrets on github.com (Settings > Secrets and variables > Actions):"
  echo "  PRIMMGRAM_KEYSTORE_BASE64   = contents of $OUT/primmgram-release.keystore.base64.txt"
  echo "  PRIMMGRAM_KEYSTORE_PASSWORD = the password in $CREDENTIALS"
  echo "  PRIMMGRAM_KEY_PASSWORD      = the same password"
  echo "  PRIMMGRAM_KEY_ALIAS         = $ALIAS"
fi
unset PASSWORD

echo
echo "Done. Certificate SHA-256 (public, safe to share):"
echo "  $FINGERPRINT"
echo
echo "Back up the folder $OUT (keystore + credentials file) somewhere private, e.g. an encrypted"
echo "password manager. Never commit or share the keystore or the password."
