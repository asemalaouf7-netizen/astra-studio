#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
test -f downloads/ecj.jar || { echo "Run bash bootstrap.sh first."; exit 1; }
mkdir -p build/testclasses
java -jar downloads/ecj.jar -proc:none -source 1.8 -target 1.8 -d build/testclasses src/java/com/astra/launcher/{LauncherConfig,DesktopLayout,WidgetLayout,FolderLayout,GesturePolicy,StudioTheme}.java tests/*.java
for t in ConfigRegression DesktopRegression WidgetRegression FolderGestureRegression StudioThemeRegression; do java -cp build/testclasses com.astra.launcher.$t; done
for t in tests/check*.py; do python3 "$t"; done
