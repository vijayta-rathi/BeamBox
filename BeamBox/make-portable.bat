@echo off
REM BACKUP PLAN if WiX will not install: makes a folder with BeamBox.exe inside
REM (no installer). Zip the folder or wrap it with Inno Setup to get an installer.

if not exist BeamBox.jar (
    echo BeamBox.jar not found. Run build.bat first.
    pause
    exit /b 1
)

if exist input rmdir /s /q input
mkdir input
copy BeamBox.jar input\ > nul

jpackage ^
  --type app-image ^
  --name BeamBox ^
  --app-version 1.0 ^
  --input input ^
  --main-jar BeamBox.jar ^
  --main-class beambox.Main ^
  --icon beambox.ico ^
  --dest portable

echo.
echo Done. Run portable\BeamBox\BeamBox.exe
pause
