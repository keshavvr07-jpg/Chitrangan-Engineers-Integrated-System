@echo off
cd /d "%~dp0"
if not exist target\fabrication-app.jar call setup.bat
if not exist target\fabrication-app.jar exit /b 1
echo Starting. When you see "Started FabricationApplication", open http://localhost:8080/
java -jar target\fabrication-app.jar
pause
