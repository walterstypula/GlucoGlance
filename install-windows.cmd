@echo off
if not exist "%~dp0tools\install-windows.ps1" (
    echo Unzip the whole folder first, then open this file from the unzipped folder.
    pause
    exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\install-windows.ps1"
pause
