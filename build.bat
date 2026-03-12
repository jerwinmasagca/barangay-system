@echo off
REM Simple build script that skips the problematic dependency

echo ==========================================
echo Building Barangay System (Offline Mode)...
echo ==========================================

REM Try to find Maven in common locations
set MAVEN_CMD=mvn

REM Check if mvn is in PATH
where mvn >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo Maven not found in PATH, checking common locations...
    
    REM Check common Maven installation paths
    if exist "C:\Program Files\Apache\maven\bin\mvn.cmd" (
        set MAVEN_CMD="C:\Program Files\Apache\maven\bin\mvn.cmd"
    ) else if exist "C:\Program Files\Maven\bin\mvn.cmd" (
        set MAVEN_CMD="C:\Program Files\Maven\bin\mvn.cmd"
    ) else if exist "%USERPROFILE%\apache-maven\bin\mvn.cmd" (
        set MAVEN_CMD="%USERPROFILE%\apache-maven\bin\mvn.cmd"
    ) else (
        echo ERROR: Maven not found!
        echo Please install Maven or add it to your PATH
        echo.
        echo You can also build from your IDE (IntelliJ/Eclipse)
        pause
        exit /b 1
    )
)

echo Using Maven: %MAVEN_CMD%
echo.

REM Clean and compile
%MAVEN_CMD% clean compile

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ==========================================
    echo Compilation successful!
    echo ==========================================
    echo.
    echo Now packaging...
    %MAVEN_CMD% package -DskipTests
    
    if %ERRORLEVEL% EQU 0 (
        echo.
        echo ==========================================
        echo Build successful!
        echo Starting application...
        echo ==========================================
        echo.
        java -jar target\barangay-system.jar
    ) else (
        echo.
        echo Package failed. Check errors above.
        pause
    )
) else (
    echo.
    echo Compilation failed. Check errors above.
    pause
)
