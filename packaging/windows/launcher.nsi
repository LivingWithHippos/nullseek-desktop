; NullSeek.exe: starts the bundled Java runtime on nullseek.jar, from its own folder, without a console.
; makensis -DVERSION=0.1.0 -DICON=... -DOUT=... launcher.nsi
Unicode true
!include FileFunc.nsh

Name "NullSeek"
OutFile "${OUT}"
Icon "${ICON}"
RequestExecutionLevel user
SilentInstall silent
SetCompressor /SOLID lzma

VIProductVersion "${VERSION}.0"
VIAddVersionKey "ProductName" "NullSeek"
VIAddVersionKey "FileDescription" "NullSeek"
VIAddVersionKey "CompanyName" "LivingWithHippos"
VIAddVersionKey "LegalCopyright" "GPL-3.0-only"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "ProductVersion" "${VERSION}"

Section
    ${GetParameters} $R0
    IfFileExists "$EXEDIR\runtime\bin\javaw.exe" +3
        MessageBox MB_ICONSTOP "NullSeek is incomplete: $EXEDIR\runtime\bin\javaw.exe is missing. Reinstall or unzip it again."
        Abort
    ; the working folder of the app
    SetOutPath "$EXEDIR"
    Exec '"$EXEDIR\runtime\bin\javaw.exe" -jar "$EXEDIR\nullseek.jar" $R0'
SectionEnd
