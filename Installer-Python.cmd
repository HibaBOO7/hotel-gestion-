@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if exist ".venv\Scripts\python.exe" goto deps
if exist "%LOCALAPPDATA%\Programs\Python\Python310\python.exe" (
 "%LOCALAPPDATA%\Programs\Python\Python310\python.exe" -m venv .venv
) else (
 py -3 -m venv .venv
)
if errorlevel 1 goto fail
:deps
".venv\Scripts\python.exe" -m pip install -r hotelia_python\requirements.txt
if errorlevel 1 goto fail
exit /b 0
:fail
echo Installation failed. Check Python 3.10+ and your internet connection.
pause
exit /b 1
