#!/bin/bash
# Resource-contract tests: no Android SDK, no emulator, plain JDK.
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME=${JAVA_HOME:-/home/sandbox/tools/jdk17}
mkdir -p build/test
"$JAVA_HOME/bin/javac" -d build/test test/ContractTest.java
"$JAVA_HOME/bin/java" -cp build/test ContractTest .
