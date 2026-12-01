#!/usr/bin/env bash
# Signs everything in build/packages/<version>/ with the key in SIGNING_KEY (fingerprint or key id).
#   *.rpm             embedded rpm signature (rpmsign in Docker, through the host gpg-agent)
#   every package     armored detached signature: <file>.asc
#   *.pkg.tar.zst     binary detached signature for pacman: <file>.sig
#   SHA256SUMS        checksums of the packages, signed as SHA256SUMS.asc
# The private key never leaves the host: the container only gets the public key and the agent socket.
source "$(dirname "$0")/common.sh"
require gpg "Install gnupg."

[[ -n "${SIGNING_KEY:-}" ]] || die "set SIGNING_KEY to the fingerprint of the key to sign with, e.g. SIGNING_KEY=ABCD1234... $0"
gpg --list-secret-keys "$SIGNING_KEY" >/dev/null 2>&1 || die "no secret key '$SIGNING_KEY' in the gpg keyring"
[[ -d "$OUT" ]] || die "nothing to sign: $OUT does not exist"

cd "$OUT"
shopt -s nullglob
packages=(*.deb *.rpm *.pkg.tar.zst *.AppImage *.jar *.zip *.exe)
(( ${#packages[@]} )) || die "no packages in $OUT"

# rpm first: the embedded signature changes the file, so it must happen before checksums
rpms=(*.rpm)
if (( ${#rpms[@]} )); then
    require docker "Install Docker."
    ensure_rpm_builder
    log "adding embedded signatures to ${rpms[*]}"
    agent_socket="$(gpgconf --list-dirs agent-socket)"
    gpg-connect-agent /bye >/dev/null 2>&1 || die "gpg-agent is not running"
    pubkey="$WORK/sign/pubkey.asc"
    mkdir -p "$(dirname "$pubkey")"
    gpg --batch --yes --armor --export "$SIGNING_KEY" > "$pubkey"
    docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
        -v "$ROOT_DIR:/work" -w "/work/${OUT#"$ROOT_DIR"/}" \
        -v "$agent_socket:/tmp/agent.sock" \
        -e "SIGNING_KEY=$SIGNING_KEY" \
        "$RPM_BUILDER_IMAGE" bash -euc '
            export GNUPGHOME=/tmp/gnupg
            mkdir -m700 "$GNUPGHOME"
            ln -s /tmp/agent.sock "$GNUPGHOME/S.gpg-agent"
            echo no-autostart > "$GNUPGHOME/gpg.conf"
            gpg --batch --quiet --import "/work/'"${pubkey#"$ROOT_DIR"/}"'"
            rpmsign --addsign --define "_gpg_name $SIGNING_KEY" *.rpm
            rpm --import "/work/'"${pubkey#"$ROOT_DIR"/}"'" --dbpath /tmp/rpmdb
            rpm -K --dbpath /tmp/rpmdb *.rpm
        '
fi

for f in "${packages[@]}"; do
    log "signing $f"
    gpg --batch --yes --local-user "$SIGNING_KEY" --armor --detach-sign --output "$f.asc" "$f"
    if [[ "$f" == *.pkg.tar.zst ]]; then
        gpg --batch --yes --local-user "$SIGNING_KEY" --detach-sign --output "$f.sig" "$f"
    fi
done

log "writing SHA256SUMS"
sha256sum "${packages[@]}" > SHA256SUMS
gpg --batch --yes --local-user "$SIGNING_KEY" --armor --detach-sign --output SHA256SUMS.asc SHA256SUMS

log "verifying signatures"
for sig in *.asc *.sig; do
    gpg --batch --quiet --verify "$sig" "${sig%.*}" 2>&1 | sed -n 's/^gpg: \(Good signature.*\)/  '"$sig"': \1/p'
    gpg --batch --quiet --verify "$sig" "${sig%.*}" >/dev/null 2>&1 || die "bad signature: $sig"
done
sha256sum --quiet -c SHA256SUMS && log "SHA256SUMS OK"
