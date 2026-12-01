#!/usr/bin/env bash
# Builds build/packages/<version>/NullSeek-<version>-x86_64.AppImage with appimagetool from PATH.
# With SIGN=1 and SIGNING_KEY set, the AppImage also gets an embedded GPG signature.
source "$(dirname "$0")/common.sh"
require appimagetool "Install it, e.g. 'yay -S appimagetool-bin' (AUR) or from https://github.com/AppImage/appimagetool/releases"

appdir="$WORK/appimage/NullSeek.AppDir"
log "staging AppDir"
stage_root "$appdir"
install -m755 "$PACKAGING_DIR/appimage/AppRun" "$appdir/AppRun"
cp "$appdir/usr/share/applications/$APP_ID.desktop" "$appdir/$APP_ID.desktop"
cp "$PACKAGING_DIR/assets/icons/nullseek-256.png" "$appdir/$PKG_NAME.png"
ln -sf "$PKG_NAME.png" "$appdir/.DirIcon"
# appimagetool looks for <desktop id>.appdata.xml
mv "$appdir/usr/share/metainfo/$APP_ID.metainfo.xml" "$appdir/usr/share/metainfo/$APP_ID.appdata.xml"

args=()
command -v appstreamcli >/dev/null 2>&1 || args+=(--no-appstream)
if [[ "${SIGN:-0}" == 1 ]]; then
    [[ -n "${SIGNING_KEY:-}" ]] || die "SIGN=1 needs SIGNING_KEY"
    args+=(--sign --sign-key "$SIGNING_KEY")
fi

mkdir -p "$OUT"
image="$OUT/NullSeek-$VERSION-x86_64.AppImage"
rm -f "$image" "$image.zsync"
log "running appimagetool"
ARCH=x86_64 VERSION="$VERSION" appimagetool "${args[@]}" "$appdir" "$image"
log "$image"
