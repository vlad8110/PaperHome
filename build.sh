#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export PATH="$sdk/build-tools/36.0.0:$PATH"
platform="$sdk/platforms/android-36/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir -p "$out/classes" "$out/assets/licenses"
cp LICENSE NOTICE "$out/assets/"
cp licenses/Poppins-OFL.txt "$out/assets/licenses/"
aapt2 compile --dir res -o "$out/res.zip"
aapt2 link --java "$out" -A "$out/assets" --manifest AndroidManifest.xml -I "$platform" -o "$out/base.apk" "$out/res.zip"
javac --release 17 -Xlint:all -Werror -cp "$platform" -d "$out/classes" src/*.java "$out/dev/vlad/paperhome/R.java"
javac --release 17 -Xlint:all -Werror -cp "$out/classes:$platform" -d "$out/tests" tests/*.java
for t in tests/*Test.java;do
 java -ea -cp "$out/classes:$out/tests:$platform" dev.vlad.paperhome.$(basename "$t" .java)
done
d8 --min-api 36 --lib "$platform" --output "$out" "$out/classes"/dev/vlad/paperhome/*.class
(cd "$out" && zip -q base.apk classes.dex)
zipalign -f 4 "$out/base.apk" "$out/aligned.apk"
apksigner sign --ks "$HOME/.android/debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out PaperHome.apk "$out/aligned.apk"
apksigner verify PaperHome.apk
aapt dump permissions PaperHome.apk
