#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Assemble unsigned APK. Signing keys are never part of the source tree.
set -eu
cd "$(dirname "$0")"
B="${BUILD_TOOLS:-${ANDROID_HOME:-}/build-tools/35.0.0}"
J="${ANDROID_JAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp"/{gen,classes,dex}
"$B/aapt2" compile --dir res -o "$tmp/res.zip"
sed 's/<manifest /<manifest package="io.github.azylah.wechatdraft" /' AndroidManifest.xml > "$tmp/AndroidManifest.xml"
"$B/aapt2" link -I "$J" --manifest "$tmp/AndroidManifest.xml" -o "$tmp/base.apk" --java "$tmp/gen" "$tmp/res.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$J:$B/core-lambda-stubs.jar" -d "$tmp/classes" "$tmp/gen/io/github/azylah/wechatdraft/R.java" ./*.java
"$B/d8" --release --min-api 28 --lib "$J" --output "$tmp/dex" "$tmp"/classes/io/github/azylah/wechatdraft/*.class
(cd "$tmp/dex"; zip -q -0 ../base.apk classes.dex)
"$B/zipalign" -f -p 4 "$tmp/base.apk" WeChat-AI-unsigned.apk
