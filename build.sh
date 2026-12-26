#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$PROJECT_DIR"

ANDROID_JAR="${ANDROID_JAR:-/data/data/com.termux/files/home/companion/android.jar}"
FRAMEWORK_RES="/system/framework/framework-res.apk"

if [ ! -f "$ANDROID_JAR" ]; then
    echo "ERROR: android.jar not found at $ANDROID_JAR" >&2
    exit 1
fi

BUILD_DIR="$PROJECT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

echo "[1/6] Generating R.java with aapt..."
aapt package -f -m \
    -J "$BUILD_DIR/gen" \
    -M AndroidManifest.xml \
    -S res \
    -I "$FRAMEWORK_RES"

echo "[2/6] Compiling Java sources..."
mapfile -t JAVA_FILES < <(find src "$BUILD_DIR/gen" -name '*.java')
javac -source 8 -target 8 \
    -Xlint:-options \
    -classpath "$ANDROID_JAR" \
    -d "$BUILD_DIR/classes" \
    "${JAVA_FILES[@]}"

echo "[3/6] Dexing bytecode with d8..."
mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name '*.class')
d8 --min-api 28 \
    --lib "$ANDROID_JAR" \
    --output "$BUILD_DIR/dex" \
    "${CLASS_FILES[@]}"

echo "[4/6] Packaging unsigned APK..."
aapt package -f \
    -M AndroidManifest.xml \
    -S res \
    -I "$FRAMEWORK_RES" \
    -F "$BUILD_DIR/unsigned.apk"

(cd "$BUILD_DIR/dex" && zip -q "$BUILD_DIR/unsigned.apk" classes*.dex)

echo "[5/6] Aligning APK..."
zipalign -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

KEYSTORE="$PROJECT_DIR/termkeys.jks"
PASSFILE="$PROJECT_DIR/.keystore_pass"
if [ ! -f "$KEYSTORE" ]; then
    echo "Creating local signing keystore..."
    [ -s "$PASSFILE" ] || od -An -tx1 -N20 /dev/urandom | tr -d ' \n' > "$PASSFILE"
    chmod 600 "$PASSFILE"
    keytool -genkeypair \
        -keystore "$KEYSTORE" \
        -alias termkeys \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=TermKeys, O=Local, C=US" \
        -storepass:file "$PASSFILE"
fi

echo "[6/6] Signing & verifying APK..."
apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias termkeys \
    --ks-pass "file:$PASSFILE" \
    --out "$PROJECT_DIR/TermKeys.apk" \
    "$BUILD_DIR/aligned.apk"

apksigner verify --verbose "$PROJECT_DIR/TermKeys.apk"

if [ -d "$HOME/storage/downloads" ]; then
    cp -f "$PROJECT_DIR/TermKeys.apk" "$HOME/storage/downloads/TermKeys.apk"
    echo "Copied APK to $HOME/storage/downloads/TermKeys.apk"
fi

ls -lh "$PROJECT_DIR/TermKeys.apk"
echo "Build succeeded!"
