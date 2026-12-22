#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/core-checks
if command -v javac >/dev/null; then
  javac -d build/core-checks src/main/java/dev/endless/ascendancy/core/*.java src/test/java/dev/endless/ascendancy/CoreChecks.java
else
  java -m jdk.compiler/com.sun.tools.javac.Main -d build/core-checks src/main/java/dev/endless/ascendancy/core/*.java src/test/java/dev/endless/ascendancy/CoreChecks.java
fi
java -cp build/core-checks dev.endless.ascendancy.CoreChecks
