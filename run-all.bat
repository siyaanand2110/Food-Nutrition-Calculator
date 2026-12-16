@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"
title NutriTrack - Desktop + Web

echo ============================================================
echo  NutriTrack - Desktop + Web
echo ============================================================

where java >nul 2>nul || (echo ERROR: Java was not found on PATH. Install Java 21 and reopen this window.& pause & exit /b 1)
where javac >nul 2>nul || (echo ERROR: javac was not found. Install a JDK that supports --release 21 and reopen this window.& pause & exit /b 1)
echo Java runtime:
java -version
echo Compiler compatibility is checked by compiling with --release 21.
if not exist "lib\mysql-connector-j-26.10.0.jar" (echo ERROR: Missing lib\mysql-connector-j-26.10.0.jar.& pause & exit /b 1)
if not exist "web\index.html" (echo ERROR: Web entry point web\index.html is missing.& pause & exit /b 1)

if not defined USDA_API_KEY if exist "USDA_API_KEY.local" (
    for /f "usebackq tokens=1,* delims==" %%A in ("USDA_API_KEY.local") do (
        if /i "%%A"=="USDA_API_KEY" set "USDA_API_KEY=%%B"
    )
)

if not defined NUTRITRACK_WEB_PORT set "NUTRITRACK_WEB_PORT=8081"
call "%~dp0build-java.bat"
if errorlevel 1 (
    echo ERROR: Compilation failed. Neither application was started.
    pause
    exit /b 1
)
echo Compilation succeeded for all Java sources under src.

echo Starting the Swing desktop application in a separate process...
start "NutriTrack Desktop" java -Dnutritrack.skipWebStartup=true -cp "build\desktop-classes;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackApp
if errorlevel 1 (echo ERROR: Could not start the desktop application.& pause & exit /b 1)

echo Starting the Java web server on port %NUTRITRACK_WEB_PORT%...
start "NutriTrack Web Server" java -Dnutritrack.web.port=%NUTRITRACK_WEB_PORT% -cp "build\desktop-classes;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackServer
if errorlevel 1 (echo ERROR: Could not start the web server process.& pause & exit /b 1)

set "WEB_URL=http://localhost:%NUTRITRACK_WEB_PORT%/"
echo Waiting for %WEB_URL% to respond...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$u='%WEB_URL%'; $ready=$false; for($i=0;$i -lt 40;$i++){ try { $r=Invoke-WebRequest -Uri $u -UseBasicParsing -TimeoutSec 2; if($r.StatusCode -ge 200 -and $r.StatusCode -lt 400 -and $r.Content -match 'NutriTrack'){$ready=$true; break} } catch {}; Start-Sleep -Milliseconds 500 }; if(-not $ready){exit 1}"
if errorlevel 1 (
    echo ERROR: The web server did not become ready. Check the NutriTrack Web Server window.
    pause
    exit /b 1
)

echo Web server is ready.
echo Web URL: %WEB_URL%
echo Opening %WEB_URL%
start "" "%WEB_URL%"
echo Both applications have been started. Their processes run independently.
exit /b 0
