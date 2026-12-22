#!/bin/bash
set -e
cd "$(dirname "$0")/.."
TC="${ANDROID_TOOLCHAIN:-$HOME/workspace/android-toolchain}"
export JAVA_HOME="${JAVA_HOME:-$TC/jdk}"
PATH="$JAVA_HOME/bin:$PATH"
AJAR="$TC/sdk/platforms/android-36/android.jar"
mkdir -p build-manual/test-classes
javac -encoding UTF-8 -cp "$AJAR" -d build-manual/test-classes \
  app/src/main/java/io/github/khys/weatherwidget/WeatherLogic.java \
  app/src/main/java/io/github/khys/weatherwidget/ReportSender.java \
  app/src/main/java/io/github/khys/weatherwidget/ReportDispatch.java \
  tests/WeatherLogicTest.java \
  tests/ReportTest.java
java -cp build-manual/test-classes WeatherLogicTest
java -cp "build-manual/test-classes:$AJAR" ReportTest
