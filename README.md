# NullSeek Desktop

Desktop (JVM) version of [NullSeek](https://github.com/LivingWithHippos/nullseek), built with Compose Multiplatform.
English only for now. The code was ported from the nullseek Android app, but has no Android dependencies.

## Modules

- [`core`](./core/src/jvmMain/kotlin): data layer: Room database, DataStore settings, Torbox / Real-Debrid services, Jackett / Prowlarr / Stremio / Kodi / VLC clients.
  It also holds the strings and icons in [`composeResources`](./core/src/commonMain/composeResources), exposed as `com.github.livingwithhippos.nullseek.resources.Res`.
- [`app/shared`](./app/shared/src/jvmMain/kotlin): ViewModels, Koin wiring (`core/di/Module.kt`), and the Compose UI.
  Desktop replacements for Android APIs are in `platform/`: `BackHandler` (Escape and mouse back), `showToast`, file dialogs.
- [`app/desktopApp`](./app/desktopApp/src/main/kotlin): `main()`, window setup, and packaging.

Code lives in `jvmMain` rather than `commonMain` because it uses OkHttp, jsoup and `java.*` directly.

## Data location

| OS | Folder |
|---|---|
| Linux | `$XDG_DATA_HOME/nullseek` (defaults to `~/.local/share/nullseek`) |
| Windows | `%APPDATA%\NullSeek` |
| macOS | `~/Library/Application Support/NullSeek` |

It holds `null.db` (providers, services, indexers, addons) and `settings.preferences_pb`.
Backups made with the Android app can be restored from Settings.
Nothing leaves your computer except the requests to the services you use, see [PRIVACY.md](PRIVACY.md).

## Running

```bash
./gradlew :app:desktopApp:run
```

- Hot reload: `./gradlew :app:desktopApp:hotRun --auto`
- Log HTTP bodies: `./gradlew :app:desktopApp:run -Pdebug`
- Tests: `./gradlew :core:jvmTest :app:shared:jvmTest`

## Packaging

The version is `nullseek.version` in [`gradle.properties`](./gradle.properties). It is also used for the About screen.

`./gradlew :app:desktopApp:createDistributable` builds a self-contained folder (launcher, jars and a trimmed Java runtime) in `app/desktopApp/build/compose/binaries/main/app/NullSeek`.
The scripts in [`packaging/`](./packaging) put that folder into Linux packages:

| Format | Built with | File |
|---|---|---|
| deb | `dpkg-deb` in a `debian:13-slim` container | `nullseek_<version>-1_amd64.deb` |
| rpm | `rpmbuild` in a `fedora:43` container (cached as `nullseek-rpmbuild:43`) | `nullseek-<version>-1.x86_64.rpm` |
| Arch | host `makepkg` | `nullseek-<version>-1-x86_64.pkg.tar.zst` |
| AppImage | host `appimagetool` ([AUR `appimagetool-bin`](https://aur.archlinux.org/packages/appimagetool-bin)) | `NullSeek-<version>-x86_64.AppImage` |
| jar | Gradle `shadowJar` (any OS) | `nullseek-<version>.jar` |
| Windows | jlink + NSIS, cross-built here (see below) | `NullSeek-<version>-windows-x64.zip`, `NullSeek-<version>-windows-x64-setup.exe` |

The Linux packages install the app in `/opt/nullseek`, links `/usr/bin/nullseek`, and adds the desktop entry, icons, AppStream metadata and license.
Output goes to `build/packages/<version>/`.

```bash
packaging/build-all.sh                     # all six formats, runs Gradle first
packaging/build-all.sh deb appimage        # only some formats
./gradlew :app:desktopApp:packageJar       # only the jar, from Gradle
./gradlew :app:desktopApp:packageWindows   # only the Windows zip and setup.exe
./gradlew :app:desktopApp:packageLinux     # same, from Gradle (-Pformats=deb,rpm -Psign)
```

### Cross-platform jar

`nullseek-<version>.jar` holds the app and every dependency, for any OS with **Java 21 or newer** installed:

```bash
java -jar nullseek-0.1.0.jar
```

It carries the native libraries for Linux (x64, arm64), Windows x64 and macOS on Apple Silicon.
macOS on Intel and Windows on ARM are not supported: the SQLite driver has no native library for them.
The manifest opens `sun.awt.X11` (for the Linux window class) and enables native access, so no JVM flags are needed.

### Windows

jpackage only builds Windows installers on Windows, so `packaging/build-windows.sh` cross-builds the Windows package here:

- **Runtime:** a trimmed Java runtime made by `jlink` from the jmods of the Windows JDK, with the same modules as the Linux packages.
  jlink only accepts jmods of its own release, so the Temurin 21 JDK for Linux and for Windows of the same release are downloaded from Adoptium, checked against their SHA-256, and cached in `build/packaging/cache/`.
  `WINDOWS_JDK_RELEASE=jdk-21.0.x+y` picks a release instead of the latest one.
- **App:** the cross-platform jar.
- **`NullSeek.exe`:** a small launcher with the app icon that starts `runtime\bin\javaw.exe -jar nullseek.jar`, without a console window.
- **Setup:** an NSIS installer ([`packaging/windows/installer.nsi`](./packaging/windows/installer.nsi)).
  It installs for the current user, without admin rights, into `%LOCALAPPDATA%\Programs\NullSeek`, and adds a Start menu entry, an optional desktop shortcut and an uninstaller in Apps & features.
  Setup and uninstall ask to close NullSeek first if it's running. Uninstalling keeps the data in `%APPDATA%\NullSeek`.
  `NullSeek-<version>-windows-x64-setup.exe /S` installs silently, and `Uninstall.exe /S` removes it silently.

`makensis` and `zip` run in a Debian container (`nullseek-nsis:13`, built once from [`packaging/windows/Dockerfile`](./packaging/windows/Dockerfile)).

The exe files aren't Authenticode-signed (that needs a code-signing certificate), so SmartScreen shows an "unknown publisher" warning the first time they run. Windows on ARM isn't supported: the SQLite driver has no native library for it.

### Signing

Signing needs the key passed explicitly in `SIGNING_KEY`. The scripts never pick a default key.

```bash
SIGNING_KEY=<fingerprint> packaging/build-all.sh --sign
SIGNING_KEY=<fingerprint> packaging/sign.sh   # sign packages that are already built
```

| File | Signature |
|---|---|
| every package, the jar and the Windows files | armored detached signature `<file>.asc` |
| `.rpm` | embedded rpm signature too, added by `rpmsign` in the Fedora container through the host gpg-agent (only the public key is copied in) |
| `.pkg.tar.zst` | binary detached `<file>.sig` too, the format pacman expects |
| `.AppImage` | embedded signature too (`appimagetool --sign`) |
| `SHA256SUMS` | checksums of the packages, signed as `SHA256SUMS.asc` |

gpg-agent asks for the passphrase with your usual pinentry. `sign.sh` checks every signature after writing it.

Verifying:

```bash
gpg --verify SHA256SUMS.asc SHA256SUMS && sha256sum -c SHA256SUMS
gpg --verify nullseek_0.1.0-1_amd64.deb.asc nullseek_0.1.0-1_amd64.deb
rpm --import pubkey.asc && rpm -K nullseek-0.1.0-1.x86_64.rpm
./NullSeek-0.1.0-x86_64.AppImage --appimage-signature
```

Signing apt, dnf or pacman repository metadata is not covered: these are standalone packages.

### CI

[`.github/workflows/build.yml`](./.github/workflows/build.yml) runs on every push to `master` (and by hand from the Actions tab): it runs the tests, builds the jar and checks that `createDistributable` still works.
The jar is in the Artifacts list on the run's Summary page, as `nullseek-<version>-<commit>`, kept for 14 days. When the tests fail, their reports are uploaded too.
The CI jar is unsigned. Release packages are built and signed locally with `packaging/build-all.sh --sign`, so the signing key never leaves this machine.
On the public repository each CI jar gets a keyless build provenance attestation, which proves which workflow run and commit built it. Check it with `gh attestation verify nullseek-<version>.jar --repo LivingWithHippos/nullseek-desktop`. Release files are checked with their GPG `.asc` signatures, as described above.

### Icons

`packaging/assets/icons` is generated from `core/.../drawable/logo.xml` by `packaging/tools/render-icons.sh` (needs `rsvg-convert`). Run it again only when the logo changes.

## Differences from Android

- No home screen widgets, billing, analytics, share targets or in-app language picker.
- No Share or Open with buttons: links can be copied or opened in the browser (or played on Kodi/VLC).
- Playlists and exported `.torrent` files are saved in the Downloads folder.
- Online status is checked every 10 seconds with a socket connection.
- Built-in download manager (Downloads tab): generated links can be downloaded by the app itself, using one resumable HTTP connection per file.
  "Download" saves to the default folder set in Settings → Downloads, and "Download to…" picks the folder and name for a single link.
  Unfinished downloads keep a `<name>.part` file next to the final one. On the next start they resume, or stay paused if "Resume downloads on startup" is off.
- DNS over HTTPS (Settings → Network): Cloudflare, Google, Quad9 or a custom server. It replaces the JVM resolver (`DohResolverProvider`, registered in `META-INF/services`), so it covers every connection, including the Ktor-based debrid clients. If the server can't be reached, the system DNS is used.
- Saved playlists hold only video and audio links. With "Attach subtitles to playlists" on, each video gets the subtitle with the same name as a `#EXTVLCOPT:sub-file=` line, which only VLC reads.
