@echo off
setlocal
cd /d "%~dp0"

start "NutriTrack Desktop + Web App" cmd /k java -cp "bin;lib\mysql-connector-j-26.10.0.jar" nutritrack.NutriTrackApp
