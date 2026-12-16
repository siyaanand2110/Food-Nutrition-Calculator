@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

where javac >nul 2>nul || (echo ERROR: javac was not found on PATH.& exit /b 1)
if not exist "lib\mysql-connector-j-26.10.0.jar" (
    echo ERROR: Missing lib\mysql-connector-j-26.10.0.jar.
    exit /b 1
)
if not exist "build\desktop-classes" mkdir "build\desktop-classes"

set "SOURCE_LIST=%TEMP%\nutritrack-all-%RANDOM%-%RANDOM%.txt"
type nul > "%SOURCE_LIST%"
for /r "src" %%F in (*.java) do (
    set "SOURCE=%%F"
    echo "!SOURCE:\=/!" >> "%SOURCE_LIST%"
)

echo Compiling every Java source under src into build\desktop-classes...
javac --release 21 -encoding UTF-8 -cp "lib\mysql-connector-j-26.10.0.jar" -d "build\desktop-classes" @"%SOURCE_LIST%"
set "COMPILE_STATUS=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>nul
if not "%COMPILE_STATUS%"=="0" exit /b %COMPILE_STATUS%

echo NutriTrack Java compilation succeeded.
exit /b 0
