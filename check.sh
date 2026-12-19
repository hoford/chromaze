#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}/bin:$PATH"
jar="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platforms/android-36/android.jar"
mkdir -p build/tests
javac -cp "$jar" -d build/tests src/main/java/game/chromaze/{Link,Maze}.java checks/*.java
for check in Check NetCheck; do java -ea -cp "build/tests:$jar" game.chromaze.$check; done
