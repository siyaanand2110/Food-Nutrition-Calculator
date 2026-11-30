@echo off
setlocal
cd /d "%~dp0"

if exist "USDA_API_KEY.local" (
    for /f "usebackq tokens=1,* delims==" %%A in ("USDA_API_KEY.local") do (
        if /i "%%A"=="USDA_API_KEY" set "USDA_API_KEY=%%B"
    )
)

if not defined USDA_API_KEY echo USDA_API_KEY is not set. Online USDA search will be unavailable; manual food entry still works.

start "NutriTrack Desktop + Web App" cmd /k java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackApp
