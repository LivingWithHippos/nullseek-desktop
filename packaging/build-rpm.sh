#!/usr/bin/env bash
# Builds build/packages/<version>/nullseek-<version>-<release>.x86_64.rpm with rpmbuild in Docker.
source "$(dirname "$0")/common.sh"
require docker "Install Docker."

work="$WORK/rpm"
log "staging rpm root"
stage_root "$work/root"
sed -e "s|@VERSION@|$VERSION|" -e "s|@RELEASE@|$RELEASE|" \
    -e "s|@MAINTAINER@|$MAINTAINER|" -e "s|@HOMEPAGE@|$HOMEPAGE|" -e "s|@SUMMARY@|$SUMMARY|" \
    "$PACKAGING_DIR/rpm/nullseek.spec.in" > "$work/nullseek.spec"

ensure_rpm_builder
mkdir -p "$OUT"
rel_work="/work/${work#"$ROOT_DIR"/}"
log "building rpm in $RPM_BUILDER_IMAGE"
docker_run "$RPM_BUILDER_IMAGE" \
    rpmbuild -bb --quiet \
    --define "_topdir $rel_work/rpmbuild" \
    --define "stageroot $rel_work/root" \
    --define "_rpmdir /work/${OUT#"$ROOT_DIR"/}" \
    --define "_build_name_fmt %%{NAME}-%%{VERSION}-%%{RELEASE}.%%{ARCH}.rpm" \
    "$rel_work/nullseek.spec"
log "$OUT/$PKG_NAME-$VERSION-$RELEASE.x86_64.rpm"
