@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if not exist "%JAVA_HOME%\bin\javac.exe" set "JAVA_HOME=%LOCALAPPDATA%\Programs\PyCharm 2025.2.3\jbr"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "HOTEL_USER=hotelia"
set "HOTEL_URL=jdbc:mysql://localhost:3306/hotel_management?connectTimeout=4000&socketTimeout=15000"
set "DRIVER=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar"
if not exist "%DRIVER%" (
  echo Run Installer-Hotelia.cmd first.
  pause
  exit /b 1
)
java -cp "%DRIVER%" database\CheckMysql.java
if errorlevel 1 pause
