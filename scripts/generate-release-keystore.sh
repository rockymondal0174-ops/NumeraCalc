#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_PATH="${1:-numera-release.jks}"
KEY_ALIAS="${2:-numera-release}"

echo "Generating 4096-bit RSA release keystore at: $KEYSTORE_PATH"
keytool -genkeypair -v \
  -keystore "$KEYSTORE_PATH" \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000

echo ""
echo "Done. Now copy keystore.properties.template -> keystore.properties and set your passwords."
echo "Then run: ./gradlew assembleRelease bundleRelease"
