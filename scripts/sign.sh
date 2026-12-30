#!/usr/bin/env bash
# Signs the app for release: sign.sh <unsigned.apk> <signed.apk>
# Needs SIGNING_KEY (the keystore, in base64) and SIGNING_PASSWORD, and Android's build tools. Every version must have
# the same signature, or devices refuse the update, so another key than the one below stops it.
set -euo pipefail
RIGHT=03c2684900af3639f83e1dc364c3b3663d2262dc863036f647a97a8236e3f567
if [ -z "${SIGNING_KEY:-}" ] || [ -z "${SIGNING_PASSWORD:-}" ]; then
  echo "::error::The signing key is missing. Add the secrets SIGNING_KEY and SIGNING_PASSWORD as docs/releasing.md says."; exit 1
fi
tool=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)
key=$(mktemp); trap 'rm -f "$key"' EXIT
printf %s "$SIGNING_KEY" | base64 -d > "$key"
mkdir -p "$(dirname "$2")"
"$tool" sign --ks "$key" --ks-key-alias shift2 --ks-pass env:SIGNING_PASSWORD --v4-signing-enabled false --out "$2" "$1"
"$tool" verify --print-certs "$2" | grep -i "certificate SHA-256 digest: $RIGHT" || { rm -f "$2"; echo "::error::This is not the key of the versions before it."; exit 1; }
