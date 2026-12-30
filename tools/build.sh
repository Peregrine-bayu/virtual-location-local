#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK="${ANDROID_SDK_ROOT:-/home/spectre/.android-sdk-dshlink}"
BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/37.0.0}"
ANDROID_JAR="${ANDROID_JAR:-$SDK/platforms/android-37.0/android.jar}"
BUILD="$ROOT/work/build"
DIST="$ROOT/outputs"
APP="$ROOT/app/src/main"
KEYSTORE="$ROOT/.signing/local-release.p12"
KEYSTORE="${ANDROID_KEYSTORE_PATH:-$KEYSTORE}"
KEY_ALIAS="${ANDROID_KEY_ALIAS:-}"
KEY_PASS="${ANDROID_KEYSTORE_PASSWORD:-}"
KEY_PASS="${ANDROID_KEY_PASSWORD:-$KEY_PASS}"
if [[ -f "$ROOT/.signing/key.properties" ]]; then
  # shellcheck disable=SC1091
  source "$ROOT/.signing/key.properties"
  KEY_ALIAS="${ANDROID_KEY_ALIAS:-${LOCAL_KEY_ALIAS:-}}"
  KEY_PASS="${ANDROID_KEY_PASSWORD:-${ANDROID_KEYSTORE_PASSWORD:-${LOCAL_KEY_PASSWORD:-${LOCAL_KEYSTORE_PASSWORD:-}}}}"
fi
# shellcheck source=../app/version.env
source "$ROOT/app/version.env"
DEBUGGABLE="${DEBUGGABLE:-0}"
SHIZUKU_LIBS=(
  "$ROOT/app/libs/shizuku/shizuku-api-13.1.5.jar"
  "$ROOT/app/libs/shizuku/shizuku-provider-13.1.5.jar"
  "$ROOT/app/libs/shizuku/shizuku-aidl-13.1.5.jar"
  "$ROOT/app/libs/shizuku/shizuku-shared-13.1.5.jar"
  "$ROOT/app/libs/shizuku/androidx-annotation-1.3.0.jar"
)

for required in "$BUILD_TOOLS/aapt2" "$BUILD_TOOLS/d8" "$BUILD_TOOLS/zipalign" "$BUILD_TOOLS/apksigner" "$ANDROID_JAR" "${SHIZUKU_LIBS[@]}"; do
  if [[ ! -e "$required" ]]; then
    echo "Missing Android build dependency: $required" >&2
    exit 1
  fi
done
if [[ -z "$KEY_ALIAS" || -z "$KEY_PASS" ]]; then
  echo "Missing signing credentials. Configure ANDROID_KEY_ALIAS and ANDROID_KEYSTORE_PASSWORD, or create .signing/key.properties." >&2
  exit 1
fi

rm -rf "$BUILD"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$DIST" "$ROOT/.signing"

echo "[1/7] Compiling Android resources"
"$BUILD_TOOLS/aapt2" compile --dir "$APP/res" -o "$BUILD/compiled/resources.zip"

echo "[2/7] Linking resources, manifest, and assets"
link_args=()
if [[ "$DEBUGGABLE" == "1" ]]; then
  link_args+=(--debug-mode)
fi
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD/unsigned-base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  -A "$APP/assets" \
  --min-sdk-version 23 \
  --target-sdk-version 37 \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME" \
  --auto-add-overlay \
  "${link_args[@]}" \
  "$BUILD/compiled/resources.zip"

echo "[3/7] Compiling Java sources"
find "$APP/java" "$BUILD/gen" -name '*.java' -print | sort > "$BUILD/sources.list"
COMPILE_CP="$ANDROID_JAR:$(IFS=:; echo "${SHIZUKU_LIBS[*]}")"
javac \
  --release 8 \
  -encoding UTF-8 \
  -Xlint:-options \
  -cp "$COMPILE_CP" \
  -d "$BUILD/classes" \
  @"$BUILD/sources.list"

echo "[4/7] Converting bytecode to DEX"
find "$BUILD/classes" -name '*.class' -print | sort > "$BUILD/classes.list"
"$BUILD_TOOLS/d8" \
  --min-api 23 \
  --lib "$ANDROID_JAR" \
  --output "$BUILD/dex" \
  "${SHIZUKU_LIBS[@]}" \
  @"$BUILD/classes.list"

echo "[5/7] Packaging and aligning APK"
cp "$BUILD/unsigned-base.apk" "$BUILD/unsigned.apk"
touch -t 198001010000 "$BUILD/dex/classes.dex"
(
  cd "$BUILD/dex"
  TZ=UTC jar uf "$BUILD/unsigned.apk" classes.dex
)
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

echo "[6/7] Signing APK"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -storetype PKCS12 \
    -storepass "$KEY_PASS" \
    -alias "$KEY_ALIAS" \
    -keypass "$KEY_PASS" \
    -keyalg RSA \
    -keysize 3072 \
    -validity 10000 \
    -dname "CN=Virtual Location Local, OU=Android, O=Local, L=Shanghai, ST=Shanghai, C=CN" \
    >/dev/null 2>&1
fi
if [[ "$DEBUGGABLE" == "1" ]]; then
  FINAL_APK="$BUILD/VirtualLocationLocal-emulator-debug.apk"
else
  FINAL_APK="$DIST/$APK_NAME"
fi
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEY_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --min-sdk-version 23 \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --v4-signing-enabled false \
  --out "$FINAL_APK" \
  "$BUILD/aligned.apk"

echo "[7/7] Verifying artifact"
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs "$FINAL_APK" > "$BUILD/signature.txt"
"$BUILD_TOOLS/aapt2" dump badging "$FINAL_APK" > "$BUILD/badging.txt"
if [[ "$DEBUGGABLE" != "1" ]]; then
  sha256sum "$FINAL_APK" > "$DIST/$APK_NAME.sha256"
  APK_SHA256="$(awk 'NR == 1 { print $1 }' "$DIST/$APK_NAME.sha256")"
  printf '{\n  "versionCode": %s,\n  "versionName": "%s",\n  "tag": "%s",\n  "apkAsset": "%s",\n  "sha256": "%s"\n}\n' \
    "$VERSION_CODE" "${VERSION_NAME//\"/\\\"}" "$RELEASE_TAG" "$APK_NAME" "$APK_SHA256" \
    > "$DIST/update.json"
fi

echo "Built: $FINAL_APK"
ls -lh "$FINAL_APK"
grep -E "^package:|^sdkVersion:|^targetSdkVersion:" "$BUILD/badging.txt" || true
grep -E "SHA-256 digest" "$BUILD/signature.txt" | head -1 || true
