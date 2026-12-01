#!/usr/bin/env bash
# Builds the packages into build/packages/<version>/.
#
#   packaging/build-all.sh [--sign] [--skip-gradle] [deb] [rpm] [arch] [appimage] [jar] [windows]
#
# With no formats, all six are built. --sign needs SIGNING_KEY (see sign.sh) and also
# embeds a signature in the AppImage. --skip-gradle reuses the existing Gradle output.
source "$(dirname "$0")/common.sh"

# turn this to 1 to sign and calculate the sha256 hashes
sign=0
gradle=1
formats=()
for arg in "$@"; do
    case "$arg" in
        --sign) sign=1 ;;
        --skip-gradle) gradle=0 ;;
        deb|rpm|arch|appimage|jar|windows) formats+=("$arg") ;;
        -h|--help) sed -n '2,8s/^# \{0,1\}//p' "$0"; exit 0 ;;
        *) die "unknown argument '$arg'" ;;
    esac
done
(( ${#formats[@]} )) || formats=(deb rpm arch appimage jar windows)

if (( sign )); then
    [[ -n "${SIGNING_KEY:-}" ]] || die "--sign needs SIGNING_KEY set to the fingerprint of the signing key"
    export SIGN=1
fi

if (( gradle )); then
    tasks=()
    for format in "${formats[@]}"; do
        case "$format" in jar|windows) tasks+=(:app:desktopApp:shadowJar) ;; *) tasks+=(:app:desktopApp:createDistributable) ;; esac
    done
    log "building ${formats[*]} with Gradle"
    (cd "$ROOT_DIR" && ./gradlew $(printf '%s\n' "${tasks[@]}" | sort -u))
fi

rm -rf "$OUT"
for format in "${formats[@]}"; do
    "$PACKAGING_DIR/build-$format.sh"
done

(( sign )) && "$PACKAGING_DIR/sign.sh"

log "packages in $OUT"
(cd "$OUT" && ls -lh --time-style=+ | awk 'NR > 1 { printf "  %6s  %s\n", $5, $NF }')
