#!/bin/bash
set -e
cd "$(dirname "$0")/.."
TC="${ANDROID_TOOLCHAIN:-$HOME/workspace/android-toolchain}"
export JAVA_HOME="${JAVA_HOME:-$TC/jdk}"
PATH="$JAVA_HOME/bin:$PATH"
mkdir -p build-manual/test-classes
javac -encoding UTF-8 -d build-manual/test-classes \
  app/src/main/java/io/github/khys/weatherwidget/WeatherLogic.java \
  tests/WeatherLogicTest.java
java -cp build-manual/test-classes WeatherLogicTest
