@echo off
setlocal
cd /d "%~dp0"

if exist "USDA_API_KEY.local" (
    for /f "usebackq tokens=1,* delims==" %%A in ("USDA_API_KEY.local") do (
        if /i "%%A"=="USDA_API_KEY" set "USDA_API_KEY=%%B"
    )
)

if not defined USDA_API_KEY echo USDA_API_KEY is not set. Online USDA search will be unavailable; manual food entry still works.

if not exist "lib\mysql-connector-j-26.10.0.jar" (
    echo MySQL Connector/J was not found at lib\mysql-connector-j-26.10.0.jar.
    pause
    exit /b 1
)

rem Build into a clean output folder so old or duplicate .class files cannot
rem shadow the source currently in src.
if exist "bin" rmdir /s /q "bin"
mkdir "bin"
set "SOURCE_LIST=%TEMP%\nutritrack-sources-%RANDOM%.txt"
setlocal EnableDelayedExpansion
(for /r "src" %%F in (*.java) do (
    set "SOURCE=%%F"
    echo "!SOURCE:\=/!"
)) > "%SOURCE_LIST%"
endlocal
javac -encoding UTF-8 -d "bin" @"%SOURCE_LIST%"
set "COMPILE_STATUS=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>nul
if not "%COMPILE_STATUS%"=="0" (
    echo NutriTrack could not be compiled. Fix the compiler errors above and retry.
    pause
    exit /b %COMPILE_STATUS%
)

echo NutriTrack source compiled successfully. Starting the updated application...

start "NutriTrack Desktop + Web App" cmd /k java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackApp
