#!/bin/bash
set -eu
sdk=${ANDROID_HOME:?Set ANDROID_HOME}
b=$sdk/build-tools/35.0.0
jar=$sdk/platforms/android-35/android.jar
src=app/src/main
mkdir -p out
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/classes"
java com.sun.tools.javac.Main -d "$tmp" "$src/java/com/squijello/hush/Flip.java" "$src/java/com/squijello/hush/Startup.java" "$src/java/com/squijello/hush/Haptics.java" tests/Test.java
java -ea -cp "$tmp" com.squijello.hush.Test
"$b/aapt2" compile --dir "$src/res" -o "$tmp/res.zip"
"$b/aapt2" link -o "$tmp/app.apk" -I "$jar" --manifest "$src/AndroidManifest.xml" --java "$tmp" "$tmp/res.zip"
java com.sun.tools.javac.Main -Xlint:-options -source 8 -target 8 -bootclasspath "$jar:$b/core-lambda-stubs.jar" -d "$tmp/classes" $(find "$src/java" "$tmp/com" -name '*.java')
"$b/d8" --min-api 34 --lib "$jar" --output "$tmp" $(find "$tmp/classes" -name '*.class')
(cd "$tmp"; zip -q app.apk classes.dex)
"$b/zipalign" -f 4 "$tmp/app.apk" "$tmp/aligned.apk"
apk=out/Hush-1.0.1.apk
if [ -n "${HUSH_KEY:-}" ]; then
    : "${HUSH_PASS_FILE:?Set HUSH_PASS_FILE for release builds}"
    [ -s "$HUSH_KEY" ] && [ -s "$HUSH_PASS_FILE" ] || exit 1
    "$b/apksigner" sign --ks "$HUSH_KEY" --ks-key-alias hush --ks-pass "file:$HUSH_PASS_FILE" --out "$tmp/signed.apk" "$tmp/aligned.apk"
    "$b/apksigner" verify --print-certs "$tmp/signed.apk" > "$tmp/identity"
    grep -Fxq 'Signer #1 certificate SHA-256 digest: 00c7222e36a3cc846ffb27c28286ddbd06887d1fca24638925ce403db09bc65c' "$tmp/identity" || { echo "Unexpected Hush release certificate" >&2; exit 1; }
else
    apk=out/Hush-local.apk
    key="$HOME/.hush-alpha.jks"
    if [ ! -e "$key" ]; then
        keytool -genkeypair -keystore "$key" -storepass android -keypass android -alias hush -dname 'CN=Hush Local Alpha' -keyalg RSA -validity 3650
    fi
    "$b/apksigner" sign --ks "$key" --ks-pass pass:android --out "$tmp/signed.apk" "$tmp/aligned.apk"
fi
"$b/apksigner" verify --verbose "$tmp/signed.apk"
mv "$tmp/signed.apk" "$apk"
