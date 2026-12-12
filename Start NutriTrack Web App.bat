@echo off
setlocal
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo Java JDK was not found. Install a JDK and add its bin folder to PATH.
    pause
    exit /b 1
)

set "MYSQL_DRIVER=lib\mysql-connector-j-26.10.0.jar"
if not exist "%MYSQL_DRIVER%" (
    echo MySQL Connector/J was not found: %MYSQL_DRIVER%
    pause
    exit /b 1
)

if not exist "bin" mkdir "bin"
set "SOURCE_LIST=%TEMP%\nutritrack_sources_%RANDOM%.txt"
for /r "src" %%F in (*.java) do echo "%%~fF">>"%SOURCE_LIST%"

echo Compiling NutriTrack...
javac -encoding UTF-8 -cp "%MYSQL_DRIVER%" -d "bin" @"%SOURCE_LIST%"
set "COMPILE_STATUS=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>nul
if not "%COMPILE_STATUS%"=="0" (
    echo Compilation failed. Fix the errors above and try again.
    pause
    exit /b %COMPILE_STATUS%
)

if exist "USDA_API_KEY.local" (
    for /f "usebackq tokens=1,* delims==" %%A in ("USDA_API_KEY.local") do (
        if /i "%%A"=="USDA_API_KEY" set "USDA_API_KEY=%%B"
    )
)

if not defined USDA_API_KEY echo USDA_API_KEY is not set. Online USDA search will be unavailable; manual food entry still works.

start "NutriTrack Desktop + Web App" cmd /k java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackApp
