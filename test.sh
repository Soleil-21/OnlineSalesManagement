#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out
javac --release 21 -encoding UTF-8 -d out $(find src/main/java -name '*.java') src/test/java/SalesControllerTest.java
java -cp out SalesControllerTest
