@echo off
setlocal
pushd "%~dp0" || exit /b 1
set "CODE=1"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
    "%JAVA_HOME%\bin\javac.exe" -version 2>&1 | findstr /b /c:"javac 21." >nul && goto pret
)
set "JAVA_HOME=%LOCALAPPDATA%\Programs\PyCharm 2025.2.3\jbr"
if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo Java 21 introuvable. Installez un JDK 21 et configurez JAVA_HOME.
    goto fin
)
:pret
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo [1/3] Verification de Java 21
javac -version
if errorlevel 1 goto fin
if /i "%~1"=="verification" goto verifier
echo [2/3] Telechargement de Maven et des bibliotheques de Hotelia
call "%~dp0mvnw.cmd" -B -ntp test-compile
if errorlevel 1 goto erreur
echo [3/3] Tests des regles et des vues JavaFX
call "%~dp0mvnw.cmd" -B -ntp "-Dtest=ReglesTest,InterfaceTest" test
if errorlevel 1 goto erreur
echo Installation et tests termines. Consultez README.md pour configurer MySQL.
set "CODE=0"
goto fin
:verifier
if not exist "pom.xml" goto fin
if not exist "mvnw.cmd" goto fin
if not exist ".mvn\wrapper\maven-wrapper.jar" goto fin
echo Projet et lanceur Maven trouves.
set "CODE=0"
goto fin
:erreur
echo Echec de Maven. Consultez le message ci-dessus et verifiez votre connexion Internet.
:fin
popd
if "%~1"=="" pause
exit /b %CODE%
