@echo off
REM Builds the Windows installer (BeamBox-1.0.exe) with jpackage.
REM Before running this:
REM   1. run build.bat so BeamBox.jar exists
REM   2. install the WiX Toolset 3.x (jpackage needs it to make .exe installers)
REM      https://github.com/wixtoolset/wix3/releases   (and restart the terminal)
REM   3. you need JDK 17 or newer

if not exist BeamBox.jar (
    echo BeamBox.jar not found. Run build.bat first.
    pause
    exit /b 1
)

if exist input rmdir /s /q input
mkdir input
copy BeamBox.jar input\ > nul

jpackage ^
  --type exe ^
  --name BeamBox ^
  --app-version 1.0 ^
  --vendor "Your Name" ^
  --description "BeamBox - LAN File Transfer" ^
  --input input ^
  --main-jar BeamBox.jar ^
  --main-class beambox.Main ^
  --icon beambox.ico ^
  --win-shortcut ^
  --win-menu ^
  --win-dir-chooser ^
  --win-per-user-install ^
  --dest installer

echo.
echo If it worked, your installer is in the "installer" folder.
pause
