@echo off
setlocal
cd /d "%~dp0"

if not defined USDA_API_KEY if exist "USDA_API_KEY.local" (
    for /f "usebackq tokens=1,* delims==" %%A in ("USDA_API_KEY.local") do (
        if /i "%%A"=="USDA_API_KEY" set "USDA_API_KEY=%%B"
    )
)

if not exist "lib\mysql-connector-j-26.10.0.jar" (
    echo MySQL Connector/J is missing from lib.
    exit /b 1
)

if not exist "build" mkdir "build"
if not exist "build\desktop-classes" mkdir "build\desktop-classes"
set "SOURCE_LIST=%TEMP%\nutritrack-desktop-%RANDOM%.txt"
setlocal EnableDelayedExpansion
(for /r "src" %%F in (*.java) do (
    set "SOURCE=%%F"
    echo "!SOURCE:\=/!"
)) > "%SOURCE_LIST%"
endlocal
javac --release 21 -encoding UTF-8 -d "build\desktop-classes" @"%SOURCE_LIST%"
set "COMPILE_STATUS=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>nul
if not "%COMPILE_STATUS%"=="0" (
    echo NutriTrack Desktop could not be compiled.
    exit /b %COMPILE_STATUS%
)

java -Dnutritrack.skipWebStartup=true -cp "build\desktop-classes;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackApp
