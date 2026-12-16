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

if not defined NUTRITRACK_WEB_PORT set "NUTRITRACK_WEB_PORT=8081"
if not exist "build" mkdir "build"
if not exist "build\web-classes" mkdir "build\web-classes"
set "SOURCE_LIST=%TEMP%\nutritrack-web-%RANDOM%.txt"
setlocal EnableDelayedExpansion
(for /r "src" %%F in (*.java) do (
    set "SOURCE=%%F"
    echo "!SOURCE:\=/!"
)) > "%SOURCE_LIST%"
endlocal
javac -encoding UTF-8 -d "build\web-classes" @"%SOURCE_LIST%"
set "COMPILE_STATUS=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>nul
if not "%COMPILE_STATUS%"=="0" (
    echo NutriTrack Web could not be compiled.
    exit /b %COMPILE_STATUS%
)

java -Dnutritrack.web.port=%NUTRITRACK_WEB_PORT% -cp "build\web-classes;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackServer
