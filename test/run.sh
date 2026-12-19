#!/bin/bash
# Resource-contract and guide tests: no Android SDK needed, plain JDK.
# android.jar is only on the classpath so the app classes that mention Android types load.
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME=${JAVA_HOME:-/home/sandbox/tools/jdk17}
ANDROID_JAR=${ANDROID_JAR:-${ANDROID_SDK_ROOT:-/home/sandbox/tools/android-sdk}/platforms/android-34/android.jar}
rm -rf build/test && mkdir -p build/test
"$JAVA_HOME/bin/javac" -d build/test test/ContractTest.java
"$JAVA_HOME/bin/java" -cp build/test ContractTest .

"$JAVA_HOME/bin/javac" -encoding UTF-8 -nowarn -cp "$ANDROID_JAR" -d build/test \
  test/XmltvTest.java src/com/mohamed8omara/shuf/Xmltv.java \
  src/com/mohamed8omara/shuf/M3UParser.java src/com/mohamed8omara/shuf/Channel.java \
  src/com/mohamed8omara/shuf/Json.java src/com/mohamed8omara/shuf/Category.java
"$JAVA_HOME/bin/java" -cp "build/test:$ANDROID_JAR" XmltvTest

# 0.3.0: the in-app update check reads a GitHub release on a plain JVM.
rm -rf build/test-update && mkdir -p build/test-update
"$JAVA_HOME/bin/javac" -encoding UTF-8 -nowarn -cp "$ANDROID_JAR" -sourcepath src -d build/test-update \
  test/UpdateTest.java src/com/mohamed8omara/shuf/Update.java
"$JAVA_HOME/bin/java" -cp "build/test-update:$ANDROID_JAR" com.mohamed8omara.shuf.UpdateTest
