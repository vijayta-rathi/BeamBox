@echo off
REM Compiles BeamBox and packs it into BeamBox.jar
REM Needs a JDK (not only a JRE). Check with:  javac -version

if exist out rmdir /s /q out
mkdir out

dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
if errorlevel 1 (
    echo.
    echo Compile failed. Read the error above.
    pause
    exit /b 1
)
del sources.txt

copy /y assets\beambox-logo.png out\ > nul
if errorlevel 1 exit /b 1

jar --create --file BeamBox.jar --main-class beambox.Main -C out .
echo.
echo Done. Start the app with:  java -jar BeamBox.jar
pause
