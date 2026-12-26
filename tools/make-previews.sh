#!/bin/bash
# Render worst-case widget previews (preview/widget-*.png) with the real
# Draw code on desktop Java2D stubs, so label collisions can be checked
# before a release without a device. Preview code lives in
# tools/preview/ and is never part of the APK/AAB.
# Needs only a JDK (no Android SDK): JAVA_HOME or javac on PATH.
set -e
cd "$(dirname "$0")/.."
TC="${ANDROID_TOOLCHAIN:-$HOME/workspace/android-toolchain}"
if [ -z "$JAVA_HOME" ] && [ -x "$TC/jdk/bin/javac" ]; then
  export JAVA_HOME="$TC/jdk"
fi
PATH="${JAVA_HOME:+$JAVA_HOME/bin:}$PATH"
OUT=build-manual/preview-classes
mkdir -p "$OUT" preview
javac -encoding UTF-8 -d "$OUT" \
  tools/preview/stubs/android/graphics/*.java \
  tools/preview/stubs/io/github/khys/weatherwidget/WeatherData.java \
  app/src/main/java/io/github/khys/weatherwidget/WeatherLogic.java \
  app/src/main/java/io/github/khys/weatherwidget/Draw.java \
  tools/preview/PreviewMain.java
java -Djava.awt.headless=true -cp "$OUT" PreviewMain preview
