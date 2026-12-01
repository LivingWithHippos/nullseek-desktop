#!/usr/bin/env bash
# Cross-builds the Windows x64 package on Linux into build/packages/<version>/:
#   NullSeek-<version>-windows-x64.zip        portable, unzip and run NullSeek.exe
#   NullSeek-<version>-windows-x64-setup.exe  per-user installer with Start menu entry and uninstaller
#
# The Java runtime is made by jlink from the Windows jmods of Temurin. jlink only accepts jmods of its
# own release, so the Linux and Windows JDKs of the same release are downloaded (once, into
# build/packaging/cache). WINDOWS_JDK_RELEASE=jdk-21.0.x+y picks a release instead of the latest 21.
# The app is the fat jar of ./gradlew :app:desktopApp:shadowJar. makensis and zip run in Docker.
source "$(dirname "$0")/common.sh"
require docker "Install Docker."
require curl "Install curl."
require python3 "Install python3."

JAR="$ROOT_DIR/app/desktopApp/build/libs/$PKG_NAME-$VERSION.jar"
[[ -f "$JAR" ]] || die "no jar at $JAR, run ./gradlew :app:desktopApp:shadowJar first"

CACHE="$WORK/cache"
BUILD="$WORK/windows"
ADOPTIUM="https://api.adoptium.net/v3"
mkdir -p "$CACHE"

# the Temurin 21 release to use: asked, the latest from Adoptium, or the newest cached one when offline
release="${WINDOWS_JDK_RELEASE:-}"
if [[ -z "$release" ]]; then
    release="$(curl -fsSL "$ADOPTIUM/info/release_names?release_type=ga&version=%5B21%2C22%29&image_type=jdk&vendor=eclipse&page_size=1&sort_order=DESC" |
        python3 -I -c 'import json, sys; print(json.load(sys.stdin)["releases"][0])' 2>/dev/null)" || release=""
    if [[ -z "$release" ]]; then
        release="$(ls "$CACHE" 2>/dev/null | sed -n 's/^\(jdk-21[^_]*\)_windows$/\1/p' | sort -V | tail -1)"
        [[ -n "$release" ]] || die "can't reach the Adoptium API and no JDK is cached"
        log "Adoptium API unreachable, using the cached $release"
    fi
fi

# fetch_jdk <os> <archive extension>: downloads and unpacks the JDK, prints its folder
fetch_jdk() {
    local os="$1" dir="$CACHE/${release}_$1"
    if [[ ! -f "$dir/.complete" ]]; then
        local encoded info link name checksum archive
        encoded="$(python3 -I -c 'import sys, urllib.parse; print(urllib.parse.quote(sys.argv[1]))' "$release")"
        info="$(curl -fsSL "$ADOPTIUM/assets/release_name/eclipse/$encoded?architecture=x64&image_type=jdk&os=$os&vendor=eclipse")" ||
            die "can't get the $os JDK of $release from Adoptium"
        read -r link name checksum < <(python3 -I -c '
import json, sys
package = json.load(sys.stdin)["binaries"][0]["package"]
print(package["link"], package["name"], package["checksum"])' <<<"$info")
        archive="$CACHE/$name"
        log "downloading $name" >&2
        curl -fL --progress-bar -o "$archive.part" "$link"
        echo "$checksum  $archive.part" | sha256sum -c --quiet - || die "checksum mismatch for $name"
        mv "$archive.part" "$archive"
        rm -rf "$dir" && mkdir -p "$dir"
        # each archive holds one top folder, e.g. jdk-21.0.9+10
        case "$archive" in
            *.zip) python3 -I -m zipfile -e "$archive" "$dir" ;;
            *.tar.gz) tar -xzf "$archive" -C "$dir" ;;
        esac
        rm -f "$archive"
        touch "$dir/.complete"
    fi
    local top
    top="$(find "$dir" -mindepth 1 -maxdepth 1 -type d | head -1)"
    [[ -n "$top" ]] || die "empty JDK folder $dir"
    echo "$top"
}

linux_jdk="$(fetch_jdk linux)"
windows_jdk="$(fetch_jdk windows)"
chmod +x "$linux_jdk"/bin/* "$linux_jdk"/lib/jspawnhelper 2>/dev/null || true
[[ -d "$windows_jdk/jmods" ]] || die "$windows_jdk has no jmods"

# the same modules as the Linux packages, from the modules(...) list of the desktop app
modules="$(python3 -I - "$ROOT_DIR/app/desktopApp/build.gradle.kts" <<'PY'
import re, sys
block = re.search(r"modules\(([^)]*)\)", open(sys.argv[1]).read()).group(1)
print(",".join(re.findall(r'"([^"]+)"', block)))
PY
)"
[[ -n "$modules" ]] || die "no modules(...) list in app/desktopApp/build.gradle.kts"

stage="$BUILD/stage/NullSeek"
rm -rf "$BUILD" && mkdir -p "$stage"
log "building the Windows runtime with $release: $modules"
"$linux_jdk/bin/jlink" \
    --module-path "$windows_jdk/jmods" \
    --add-modules "$modules" \
    --output "$stage/runtime" \
    --strip-debug --no-header-files --no-man-pages --compress zip-6
[[ -f "$stage/runtime/bin/javaw.exe" ]] || die "jlink made no Windows runtime"

cp "$JAR" "$stage/nullseek.jar"
cp "$PACKAGING_DIR/assets/icons/nullseek.ico" "$stage/nullseek.ico"
cp "$ROOT_DIR/LICENSE" "$stage/LICENSE.txt"

ensure_nsis_builder
rel() { realpath --relative-to="$ROOT_DIR" "$1"; }
mkdir -p "$OUT"
zip_name="NullSeek-$VERSION-windows-x64.zip"
setup_name="NullSeek-$VERSION-windows-x64-setup.exe"

log "building NullSeek.exe"
docker_run "$NSIS_IMAGE" makensis -V2 \
    -DVERSION="$VERSION" \
    -DICON="/work/$(rel "$PACKAGING_DIR/assets/icons/nullseek.ico")" \
    -DOUT="/work/$(rel "$stage")/NullSeek.exe" \
    "/work/$(rel "$PACKAGING_DIR/windows/launcher.nsi")"

log "building $zip_name"
rm -f "$OUT/$zip_name"
docker_run -w "/work/$(rel "$BUILD/stage")" "$NSIS_IMAGE" zip -qr9 "/work/$(rel "$OUT")/$zip_name" NullSeek

log "building $setup_name"
docker_run "$NSIS_IMAGE" makensis -V2 \
    -DVERSION="$VERSION" \
    -DICON="/work/$(rel "$PACKAGING_DIR/assets/icons/nullseek.ico")" \
    -DLICENSE="/work/$(rel "$stage")/LICENSE.txt" \
    -DSTAGE="/work/$(rel "$stage")" \
    -DOUT="/work/$(rel "$OUT")/$setup_name" \
    "/work/$(rel "$PACKAGING_DIR/windows/installer.nsi")"

log "windows: $OUT/$zip_name, $OUT/$setup_name"
