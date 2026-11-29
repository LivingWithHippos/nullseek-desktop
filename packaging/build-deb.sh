#!/usr/bin/env bash
# Builds build/packages/<version>/nullseek_<version>-<release>_amd64.deb with dpkg-deb in Docker.
source "$(dirname "$0")/common.sh"
require docker "Install Docker."

root="$WORK/deb/root"
log "staging deb root"
stage_root "$root"
mkdir -p "$root/DEBIAN"
size_kb="$(du -sk --exclude=DEBIAN "$root" | cut -f1)"
sed -e "s|@VERSION@|$VERSION|" -e "s|@RELEASE@|$RELEASE|" -e "s|@SIZE@|$size_kb|" \
    -e "s|@MAINTAINER@|$MAINTAINER|" -e "s|@HOMEPAGE@|$HOMEPAGE|" -e "s|@SUMMARY@|$SUMMARY|" \
    "$PACKAGING_DIR/deb/control.in" > "$root/DEBIAN/control"

mkdir -p "$OUT"
deb="${PKG_NAME}_${VERSION}-${RELEASE}_amd64.deb"
log "building $deb in $DEBIAN_IMAGE"
docker_run "$DEBIAN_IMAGE" \
    dpkg-deb --root-owner-group -Zxz --build "/work/${root#"$ROOT_DIR"/}" "/work/${OUT#"$ROOT_DIR"/}/$deb"
log "$OUT/$deb"
