# Shared settings for the packaging scripts. Sourced, not executed.
set -euo pipefail

PACKAGING_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$PACKAGING_DIR/.." && pwd)"

VERSION="$(sed -n 's/^nullseek\.version=//p' "$ROOT_DIR/gradle.properties" | tr -d '[:space:]')"
[[ -n "$VERSION" ]] || { echo "nullseek.version missing from gradle.properties" >&2; exit 1; }
RELEASE="${RELEASE:-1}"
PKG_NAME=nullseek
APP_ID=io.github.livingwithhippos.nullseek
SUMMARY="Search and manage debrid downloads"
HOMEPAGE="https://github.com/LivingWithHippos/nullseek-desktop"
MAINTAINER="LivingWithHippos"

# output of ./gradlew :app:desktopApp:createDistributable
DIST="$ROOT_DIR/app/desktopApp/build/compose/binaries/main/app/NullSeek"
WORK="$ROOT_DIR/build/packaging"
OUT="$ROOT_DIR/build/packages/$VERSION"

# Debian and Fedora images used for the deb and rpm builds
DEBIAN_IMAGE="${DEBIAN_IMAGE:-debian:13-slim}"
FEDORA_IMAGE="${FEDORA_IMAGE:-fedora:43}"
RPM_BUILDER_IMAGE="nullseek-rpmbuild:${FEDORA_IMAGE#*:}"
# makensis and zip for the Windows package
NSIS_IMAGE="nullseek-nsis:${DEBIAN_IMAGE#*:}"
NSIS_IMAGE="${NSIS_IMAGE%-slim}"

log() { printf '\033[1;34m==>\033[0m %s\n' "$*"; }
die() { printf '\033[1;31merror:\033[0m %s\n' "$*" >&2; exit 1; }

# require <command> <install hint>
require() {
    command -v "$1" >/dev/null 2>&1 || die "'$1' not found. $2"
}

require_dist() {
    [[ -x "$DIST/bin/NullSeek" ]] ||
        die "no app image at $DIST, run ./gradlew :app:desktopApp:createDistributable first"
}

# docker run as the current user with the repo mounted at /work
docker_run() {
    docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp -v "$ROOT_DIR:/work" -w /work "$@"
}

# Fedora image with rpm-build and rpm-sign, built once and cached locally
ensure_rpm_builder() {
    if ! docker image inspect "$RPM_BUILDER_IMAGE" >/dev/null 2>&1; then
        log "building $RPM_BUILDER_IMAGE (one time)"
        docker build -t "$RPM_BUILDER_IMAGE" --build-arg "BASE=$FEDORA_IMAGE" "$PACKAGING_DIR/rpm"
    fi
}

# Debian image with nsis and zip, built once and cached locally
ensure_nsis_builder() {
    if ! docker image inspect "$NSIS_IMAGE" >/dev/null 2>&1; then
        log "building $NSIS_IMAGE (one time)"
        docker build -t "$NSIS_IMAGE" --build-arg "BASE=$DEBIAN_IMAGE" "$PACKAGING_DIR/windows"
    fi
}

# stage_root <dir>: the installed file tree shared by every package format
#   /opt/nullseek                    app image (launcher, jars, bundled runtime)
#   /usr/bin/nullseek                relative symlink to the launcher
#   /usr/share/applications, icons, metainfo, licenses
stage_root() {
    local root="$1"
    require_dist
    rm -rf "$root"
    mkdir -p "$root/opt" "$root/usr/bin"
    cp -a "$DIST" "$root/opt/$PKG_NAME"
    ln -s "../../opt/$PKG_NAME/bin/NullSeek" "$root/usr/bin/$PKG_NAME"

    install -Dm644 "$PACKAGING_DIR/assets/$APP_ID.desktop" "$root/usr/share/applications/$APP_ID.desktop"
    local size
    for size in 16 32 48 64 128 256 512; do
        install -Dm644 "$PACKAGING_DIR/assets/icons/nullseek-$size.png" \
            "$root/usr/share/icons/hicolor/${size}x${size}/apps/$PKG_NAME.png"
    done
    install -Dm644 "$PACKAGING_DIR/assets/icons/nullseek.svg" "$root/usr/share/icons/hicolor/scalable/apps/$PKG_NAME.svg"
    mkdir -p "$root/usr/share/metainfo"
    sed -e "s/@VERSION@/$VERSION/" -e "s/@DATE@/$(release_date)/" \
        "$PACKAGING_DIR/assets/$APP_ID.metainfo.xml.in" > "$root/usr/share/metainfo/$APP_ID.metainfo.xml"
    install -Dm644 "$ROOT_DIR/LICENSE" "$root/usr/share/licenses/$PKG_NAME/LICENSE"

    # deterministic permissions regardless of the umask
    chmod -R u+rwX,go+rX,go-w "$root"
}

# date of the last commit, or today when there are none yet
release_date() {
    git -C "$ROOT_DIR" log -1 --format=%cs 2>/dev/null || date +%F
}
