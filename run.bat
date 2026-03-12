@echo off

REM Barangay System - Run Script for Windows

echo ==========================================
echo Building Barangay System...
echo ==========================================

call mvn clean package -q

if %ERRORLEVEL% EQU 0 (
    echo.
    echo Build successful!
    echo.
    echo ==========================================
    echo Starting Barangay System...
    echo ==========================================
    echo.
    
    java -jar target/barangay-system.jar
) else (
    echo.
    echo Build failed. Please check the errors above.
    exit /b 1
)
