#!/usr/bin/env bash
# Compiles and runs the Minecraft-free logic tests. Needs only a JDK.
set -euo pipefail
cd "$(dirname "$0")/.."
OUT="$(mktemp -d)"
javac -d "$OUT" src/client/java/dev/bazaarnotify/logic/*.java tests/LogicTests.java
java -cp "$OUT" LogicTests
