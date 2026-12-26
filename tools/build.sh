#!/usr/bin/env bash
# All-in-One Pro on-device build script (no Gradle / no Android Studio required).
# Pipeline: aapt2 (resources) -> kotlinc (Kotlin+Compose) -> d8 (dex) -> apksigner
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TC="${ALLINONE_TOOLCHAIN:-$HOME/android-toolchain}"
ANDROID_JAR="$TC/sdk/platforms/android.jar"
COMPOSE_PLUGIN="$TC/compose-compiler-cli.jar"
KOTLIN_LIB="$TC/kotlinc/lib"
OUT="$ROOT/build"
APP="$ROOT/app/src/main"
PKG="com.allinonepro.app"
MIN_SDK=26
TARGET_SDK=34
BUILD_TYPE="${1:-debug}"

JAVA="$PREFIX/bin/java"
KOTLINC_MAIN="org.jetbrains.kotlin.cli.jvm.K2JVMCompiler"
KOTLINC_CP="$KOTLIN_LIB/kotlin-compiler.jar"

log() { echo "[build] $*"; }

mkdir -p "$OUT"/{gen,classes,dex,res,libres,logs}
rm -rf "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/res" "$OUT/libres"
mkdir -p "$OUT"/{gen,classes,dex,res,libres}

# ---------------------------------------------------------------- dependencies
if [ ! -f "$OUT/classpath.txt" ] || [ "${ALLINONE_DEPS_FORCE:-0}" = "1" ]; then
  log "resolving dependencies"
  python3 "$ROOT/tools/resolve.py" > "$OUT/logs/deps.log" 2>&1 || { cat "$OUT/logs/deps.log"; exit 1; }
fi
DEPS_CP="$(cat "$OUT/classpath.txt")"

# ------------------------------------------------------------------- resources
log "compiling app resources"
aapt2 compile --dir "$APP/res" -o "$OUT/res/app.zip" > "$OUT/logs/aapt2-compile.log" 2>&1 || {
  cat "$OUT/logs/aapt2-compile.log"; exit 1; }

# library resources from AARs (needed so library R classes resolve at runtime)
python3 - "$OUT" <<'PY'
import json, os, subprocess, sys, zipfile, shutil
out = sys.argv[1]
meta = json.load(open(os.path.join(out, "libres.json")))
libzips = []
for aar in meta["aars"]:
    name = os.path.basename(aar).replace(".aar", "")
    dst = os.path.join(out, "libres", name)
    try:
        with zipfile.ZipFile(aar) as z:
            if not any(n.startswith("res/") for n in z.namelist()):
                continue
            shutil.rmtree(dst, ignore_errors=True)
            for n in z.namelist():
                if n.startswith("res/") and not n.endswith("/"):
                    t = os.path.join(dst, n)
                    os.makedirs(os.path.dirname(t), exist_ok=True)
                    with open(t, "wb") as f:
                        f.write(z.read(n))
    except Exception as e:
        print("skip", aar, e)
        continue
    zpath = os.path.join(out, "libres", name + ".zip")
    r = subprocess.run(["aapt2", "compile", "--dir", dst, "-o", zpath],
                       capture_output=True, text=True)
    if r.returncode != 0:
        print("LIBRES_FAIL", name, r.stderr[:400])
        continue
    libzips.append(zpath)
json.dump(libzips, open(os.path.join(out, "libres_zips.json"), "w"))
print("library resource packages:", len(libzips))
PY

EXTRA_PKGS="androidx.core:androidx.core.ktx:androidx.activity:androidx.lifecycle:androidx.emoji2:androidx.compose.ui:androidx.compose.runtime:androidx.compose.foundation:androidx.compose.material3:androidx.compose.material:androidx.compose.animation:androidx.savedstate:androidx.profileinstaller:androidx.startup:androidx.tracing:androidx.versionedparcelable:androidx.customview:androidx.graphics:androidx.interpolator"

LIBRES_ARGS=()
if [ -f "$OUT/libres_zips.json" ]; then
  while IFS= read -r z; do
    [ -n "$z" ] && LIBRES_ARGS+=("-R" "$z")
  done < <(python3 -c "import json;print('\n'.join(json.load(open('$OUT/libres_zips.json'))))")
fi

log "linking resources"
# The source manifest omits `package` so Android Studio / Gradle (namespace in
# build.gradle.kts) accepts it. aapt2 still needs it, so inject it in a copy.
mkdir -p "$OUT/manifest"
python3 - "$APP/AndroidManifest.xml" "$OUT/manifest/AndroidManifest.xml" <<'PY'
import sys
src, dst = sys.argv[1], sys.argv[2]
text = open(src, encoding="utf-8").read()
head = text.split(">", 1)[0]
if "package=" not in head:
    text = text.replace(
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android"',
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.allinonepro.app"',
        1,
    )
open(dst, "w", encoding="utf-8").write(text)
PY
aapt2 link \
  -o "$OUT/res/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$OUT/manifest/AndroidManifest.xml" \
  -R "$OUT/res/app.zip" \
  "${LIBRES_ARGS[@]}" \
  --java "$OUT/gen" \
  --extra-packages "$EXTRA_PKGS" \
  --min-sdk-version "$MIN_SDK" \
  --target-sdk-version "$TARGET_SDK" \
  --version-code 2 \
  --version-name "1.1.0" \
  --auto-add-overlay \
  --no-version-vectors \
  > "$OUT/logs/aapt2-link.log" 2>&1 || { cat "$OUT/logs/aapt2-link.log"; exit 1; }

# ---------------------------------------------------------------------- kotlin
log "compiling Kotlin sources"
SRC_FILES=$(find "$APP/java" -name '*.kt' | sort)
# shellcheck disable=SC2086
"$JAVA" -Xmx1800m -cp "$KOTLINC_CP" "$KOTLINC_MAIN" \
  -classpath "$ANDROID_JAR:$DEPS_CP" \
  -Xplugin="$COMPOSE_PLUGIN" \
  -jvm-target 17 \
  -nowarn \
  -d "$OUT/classes" \
  $SRC_FILES > "$OUT/logs/kotlinc.log" 2>&1 || { tail -60 "$OUT/logs/kotlinc.log"; exit 1; }

log "compiling generated R classes"
find "$OUT/gen" -name '*.java' > "$OUT/gen/sources.txt"
"$PREFIX/bin/javac" -nowarn -source 17 -target 17 \
  -classpath "$ANDROID_JAR:$DEPS_CP:$OUT/classes" \
  -d "$OUT/classes" @"$OUT/gen/sources.txt" > "$OUT/logs/javac.log" 2>&1 || {
  tail -30 "$OUT/logs/javac.log"; exit 1; }

# ------------------------------------------------------------------------ dex
log "dexing"
CLASS_FILES=$(find "$OUT/classes" -name '*.class')
JARS=$(echo "$DEPS_CP" | tr ':' '\n' | grep -v '^$')
# shellcheck disable=SC2086
d8 --lib "$ANDROID_JAR" --min-api "$MIN_SDK" --output "$OUT/dex" \
  --release \
  $CLASS_FILES $JARS "$KOTLIN_LIB/kotlin-stdlib.jar" \
  > "$OUT/logs/d8.log" 2>&1 || { tail -40 "$OUT/logs/d8.log"; exit 1; }

# -------------------------------------------------------------------- package
log "packaging APK ($BUILD_TYPE)"
UNSIGNED="$OUT/allinonepro-$BUILD_TYPE-unsigned.apk"
cp "$OUT/res/base.apk" "$UNSIGNED"
( cd "$OUT/dex" && zip -q -X "$UNSIGNED" classes*.dex )

# strip debug info if present
ALIGNED="$OUT/allinonepro-$BUILD_TYPE-aligned.apk"
"$TC/build-tools/zipalign" -f -p 4 "$UNSIGNED" "$ALIGNED" >/dev/null

# ---------------------------------------------------------------------- sign
KS_DIR="$HOME/.allinonepro"
KS="$KS_DIR/allinonepro-release.jks"
mkdir -p "$KS_DIR"
if [ ! -f "$KS" ]; then
  log "generating signing key"
  PW="$(python3 -c 'import secrets;print(secrets.token_urlsafe(24))')"
  printf 'storePassword=%s\nkeyPassword=%s\nalias=allinonepro\n' "$PW" "$PW" > "$KS_DIR/keystore.properties"
  chmod 600 "$KS_DIR/keystore.properties"
  keytool -genkeypair -keystore "$KS" -alias allinonepro -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$PW" -keypass "$PW" \
    -dname "CN=All-in-One Pro, O=All-in-One Pro, C=IN" >/dev/null 2>&1
fi
SPW="$(grep storePassword "$KS_DIR/keystore.properties" | cut -d= -f2)"
KPW="$(grep keyPassword "$KS_DIR/keystore.properties" | cut -d= -f2)"

FINAL="$OUT/allinonepro-$BUILD_TYPE.apk"
apksigner sign --ks "$KS" --ks-key-alias allinonepro \
  --ks-pass "pass:$SPW" --key-pass "pass:$KPW" \
  --min-sdk-version "$MIN_SDK" \
  --out "$FINAL" "$ALIGNED" > "$OUT/logs/apksigner.log" 2>&1 || {
  cat "$OUT/logs/apksigner.log"; exit 1; }
apksigner verify --print-certs "$FINAL" >> "$OUT/logs/apksigner.log" 2>&1

SIZE=$(du -h "$FINAL" | cut -f1)
log "BUILD OK -> $FINAL ($SIZE)"
aapt2 dump badging "$FINAL" 2>/dev/null | head -3
