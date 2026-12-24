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
java com.sun.tools.javac.Main -d "$tmp" "$src/java/com/squijello/hush/Flip.java" "$src/java/com/squijello/hush/Startup.java" tests/Test.java
java -ea -cp "$tmp" com.squijello.hush.Test
"$b/aapt2" compile --dir "$src/res" -o "$tmp/res.zip"
"$b/aapt2" link -o "$tmp/app.apk" -I "$jar" --manifest "$src/AndroidManifest.xml" --java "$tmp" "$tmp/res.zip"
java com.sun.tools.javac.Main -Xlint:-options -source 8 -target 8 -bootclasspath "$jar:$b/core-lambda-stubs.jar" -d "$tmp/classes" $(find "$src/java" "$tmp/com" -name '*.java')
"$b/d8" --min-api 34 --lib "$jar" --output "$tmp" $(find "$tmp/classes" -name '*.class')
(cd "$tmp"; zip -q app.apk classes.dex)
"$b/zipalign" -f 4 "$tmp/app.apk" "$tmp/aligned.apk"
key=${HUSH_KEY:-"$HOME/.hush-alpha.jks"}
if [ ! -e "$key" ]; then
 keytool -genkeypair -keystore "$key" -storepass android -keypass android -alias hush -dname 'CN=Hush Local Alpha' -keyalg RSA -validity 3650
fi
"$b/apksigner" sign --ks "$key" --ks-pass pass:android --out out/Hush-0.1.3-alpha.apk "$tmp/aligned.apk"
"$b/apksigner" verify --verbose out/Hush-0.1.3-alpha.apk
