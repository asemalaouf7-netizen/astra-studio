#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p downloads sdk
cd downloads
curl -fsSL --retry 2 https://dl.google.com/android/repository/build-tools_r35_linux.zip -o build-tools.zip
curl -fsSL --retry 2 https://dl.google.com/android/repository/platform-35_r02.zip -o platform.zip
curl -fsSL --retry 2 https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar -o ecj.jar
# SDK repository integrity verification and Maven Central checksum.
echo '2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc  build-tools.zip' | sha1sum -c
echo '0bb560a90a7a2cbd0dd8348224d518b638fe7949  platform.zip' | sha1sum -c
echo '86b2e4ab1d6aef91cb21f4d2ec364afb75d05b2c  ecj.jar' | sha1sum -c
unzip -q -n build-tools.zip -d ../sdk
unzip -q -n platform.zip -d ../sdk
