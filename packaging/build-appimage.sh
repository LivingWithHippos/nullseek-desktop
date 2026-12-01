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

# appimagetool's own AppStream check also tests that the homepage and bug tracker URLs answer,
# which fails while the repository is private or the machine is offline: validate without the
# network here instead, so real metadata errors still stop the build
if command -v appstreamcli >/dev/null 2>&1; then
    log "validating AppStream metadata"
    appstreamcli validate --no-net "$appdir/usr/share/metainfo/$APP_ID.appdata.xml" \
        || die "the AppStream metadata is not valid"
else
    log "appstreamcli not found, skipping the AppStream validation"
fi
args=(--no-appstream)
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
