#!/usr/bin/env bash
# Copies the cross-platform jar (./gradlew :app:desktopApp:shadowJar) into build/packages/<version>/.
# It runs anywhere with Java 21+: java -jar nullseek-<version>.jar
source "$(dirname "$0")/common.sh"

jar="$ROOT_DIR/app/desktopApp/build/libs/$PKG_NAME-$VERSION.jar"
[[ -f "$jar" ]] || die "no jar at $jar, run ./gradlew :app:desktopApp:shadowJar first"
mkdir -p "$OUT"
cp "$jar" "$OUT/"
log "jar: $OUT/$(basename "$jar")"
