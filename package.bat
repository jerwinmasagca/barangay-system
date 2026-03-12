@echo off
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot
set JPACKAGE="%JAVA_HOME%\bin\jpackage.exe"
set JAR_FILE=target\barangay-system-0.0.1-SNAPSHOT.jar
set ICON_FILE=src\main\resources\com\barangay\assets\standAloneLogo.ico
set VERSION=1.0.0
set NAME="BarangaySystem"

echo ==========================================
echo Packaging Barangay System as Standalone...
echo ==========================================

REM Check if JAR exists
if not exist %JAR_FILE% (
    echo ERROR: %JAR_FILE% not found!
    echo Please build the project first using your IDE or Maven.
    pause
    exit /b 1
)

REM Create temporary input folder for jpackage to avoid including target folder clutter
if exist jpackage_input rmdir /s /q jpackage_input
mkdir jpackage_input
copy %JAR_FILE% jpackage_input\

REM Create dist directory if not exists
if not exist dist mkdir dist

REM Remove existing app directory if it exists to avoid jpackage error
if exist dist\%NAME% (
    echo Deleting existing %NAME% folder to ensure fresh package...
    rmdir /s /q dist\%NAME%
)

echo Using jpackage from: %JPACKAGE%
echo Main JAR: %JAR_FILE%
echo App Name: %NAME%
echo.

%JPACKAGE% ^
    --input jpackage_input ^
    --dest dist ^
    --name %NAME% ^
    --main-jar barangay-system-0.0.1-SNAPSHOT.jar ^
    --main-class com.barangay.BarangaySystemApp ^
    --type app-image ^
    --icon %ICON_FILE% ^
    --app-version %VERSION% ^
    --vendor "Barangay Santa Lucia" ^
    --description "Barangay Management System" ^
    --java-options "-Dprism.order=d3d,sw" ^
    --java-options "-XX:+UseG1GC"

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ==========================================
    echo Packaging successful!
    echo.
    echo Copying .env to the application folder...
    REM Copy .env to the location where the EXE will be
    if exist .env copy .env dist\%NAME%\
    
    echo ==========================================
    echo Check the 'dist' folder for the installer/app.
    echo ==========================================
) else (
    echo.
    echo ERROR: Packaging failed with exit code %ERRORLEVEL%.
)

REM Cleanup
if exist jpackage_input rmdir /s /q jpackage_input
pause
