#!/usr/bin/env bash
# Builds build/packages/<version>/nullseek-<version>-<release>-x86_64.pkg.tar.zst with the host makepkg.
source "$(dirname "$0")/common.sh"
require makepkg "Run this on Arch Linux or a derivative (pacman package)."

work="$WORK/arch"
log "staging arch root"
stage_root "$work/root"
sed -e "s|@VERSION@|$VERSION|" -e "s|@RELEASE@|$RELEASE|" \
    -e "s|@HOMEPAGE@|$HOMEPAGE|" -e "s|@SUMMARY@|$SUMMARY|" \
    "$PACKAGING_DIR/arch/PKGBUILD.in" > "$work/PKGBUILD"

mkdir -p "$OUT"
log "running makepkg"
(
    cd "$work"
    # signing is done by sign.sh, so the same key handling covers every format
    PKGDEST="$OUT" PKGEXT=.pkg.tar.zst SRCDEST="$work" BUILDDIR="$work/build" \
        makepkg --force --nodeps --cleanbuild --noconfirm --nosign
)
log "$OUT/$PKG_NAME-$VERSION-$RELEASE-x86_64.pkg.tar.zst"
