@echo off
for /f "tokens=1" %%p in ('jps -l ^| findstr fabrication-app.jar') do taskkill /PID %%p /F
pause
