; NullSeek setup: per-user install, no admin rights needed.
; makensis -DVERSION=0.1.0 -DICON=... -DLICENSE=... -DSTAGE=<folder with NullSeek.exe> -DOUT=... installer.nsi
Unicode true
!include MUI2.nsh
!include FileFunc.nsh

!define APP "NullSeek"
!define PUBLISHER "LivingWithHippos"
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP}"

Name "${APP} ${VERSION}"
OutFile "${OUT}"
InstallDir "$LOCALAPPDATA\Programs\${APP}"
InstallDirRegKey HKCU "Software\${APP}" "InstallDir"
RequestExecutionLevel user
SetCompressor /SOLID lzma

VIProductVersion "${VERSION}.0"
VIAddVersionKey "ProductName" "${APP}"
VIAddVersionKey "FileDescription" "${APP} setup"
VIAddVersionKey "CompanyName" "${PUBLISHER}"
VIAddVersionKey "LegalCopyright" "GPL-3.0-only"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "ProductVersion" "${VERSION}"

!define MUI_ICON "${ICON}"
!define MUI_UNICON "${ICON}"
!define MUI_ABORTWARNING
!define MUI_FINISHPAGE_RUN "$INSTDIR\NullSeek.exe"

!insertmacro MUI_PAGE_LICENSE "${LICENSE}"
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"

; Waits until NullSeek is closed: Windows can't replace or delete the files of a running app.
; Java opens the jar without delete sharing, so renaming it fails while the app runs.
; Silent runs (/S) give up instead of asking.
!macro WAIT_FOR_APP_CLOSED UN
Function ${UN}WaitForAppClosed
    IfFileExists "$INSTDIR\nullseek.jar" 0 done
    check:
        ClearErrors
        Rename "$INSTDIR\nullseek.jar" "$INSTDIR\nullseek.jar.check"
        IfErrors running
        Rename "$INSTDIR\nullseek.jar.check" "$INSTDIR\nullseek.jar"
        Goto done
    running:
        MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION "NullSeek is running. Close it, then press Retry." /SD IDCANCEL IDRETRY check
        SetErrorLevel 2
        Quit
    done:
FunctionEnd
!macroend
!insertmacro WAIT_FOR_APP_CLOSED ""
!insertmacro WAIT_FOR_APP_CLOSED "un."

Section "${APP}" SecApp
    SectionIn RO
    Call WaitForAppClosed
    SetOutPath "$INSTDIR"
    ; an upgrade replaces the runtime as a whole, files of the old Java version would stay otherwise
    RMDir /r "$INSTDIR\runtime"
    File /r "${STAGE}\*"
    WriteUninstaller "$INSTDIR\Uninstall.exe"
    CreateShortcut "$SMPROGRAMS\${APP}.lnk" "$INSTDIR\NullSeek.exe"

    WriteRegStr HKCU "Software\${APP}" "InstallDir" "$INSTDIR"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayName" "${APP}"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayVersion" "${VERSION}"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "Publisher" "${PUBLISHER}"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayIcon" "$INSTDIR\NullSeek.exe"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "InstallLocation" "$INSTDIR"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "URLInfoAbout" "https://github.com/LivingWithHippos/nullseek-desktop"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
    WriteRegStr HKCU "${UNINSTALL_KEY}" "QuietUninstallString" '"$INSTDIR\Uninstall.exe" /S'
    WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoModify" 1
    WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoRepair" 1
    ${GetSize} "$INSTDIR" "/S=0K" $0 $1 $2
    IntFmt $0 "0x%08X" $0
    WriteRegDWORD HKCU "${UNINSTALL_KEY}" "EstimatedSize" "$0"
SectionEnd

Section /o "Desktop shortcut" SecDesktop
    CreateShortcut "$DESKTOP\${APP}.lnk" "$INSTDIR\NullSeek.exe"
SectionEnd

!insertmacro MUI_FUNCTION_DESCRIPTION_BEGIN
    !insertmacro MUI_DESCRIPTION_TEXT ${SecApp} "The app and its Java runtime."
    !insertmacro MUI_DESCRIPTION_TEXT ${SecDesktop} "A NullSeek shortcut on the desktop."
!insertmacro MUI_FUNCTION_DESCRIPTION_END

; removes only what the setup installed, the folder too when nothing else is left in it.
; Settings and the database in %APPDATA%\NullSeek are kept.
Section "Uninstall"
    Call un.WaitForAppClosed
    Delete "$SMPROGRAMS\${APP}.lnk"
    Delete "$DESKTOP\${APP}.lnk"
    RMDir /r "$INSTDIR\runtime"
    Delete "$INSTDIR\NullSeek.exe"
    Delete "$INSTDIR\nullseek.jar"
    Delete "$INSTDIR\nullseek.ico"
    Delete "$INSTDIR\LICENSE.txt"
    Delete "$INSTDIR\Uninstall.exe"
    RMDir "$INSTDIR"
    DeleteRegKey HKCU "${UNINSTALL_KEY}"
    DeleteRegKey HKCU "Software\${APP}"
SectionEnd
