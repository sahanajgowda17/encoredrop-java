#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

mkdir -p out
echo "Compiling 100% Pure Java EncoreDrop web app..."
javac -d out src/encoredrop/model/*.java src/encoredrop/service/*.java src/encoredrop/view/*.java src/encoredrop/server/*.java

echo "Launching EncoreDrop at http://localhost:8080 ..."
java -cp out encoredrop.server.EncoreDropApp 8080
