@echo off
cd /d "%~dp0"
where java >nul 2>&1 || (echo Java not found. Install Temurin JDK 17, then try again. & pause & exit /b 1)
java -version
if not exist config\local.env (
  copy /y config\local.env.example config\local.env >nul
  echo Created config\local.env. Open it, set DB_PASSWORD, save, then run setup.bat again.
  pause & exit /b 1
)
powershell -NoProfile -Command "try{(New-Object Net.Sockets.TcpClient).Connect('localhost',3306)}catch{exit 1}"
if errorlevel 1 (echo MySQL is not reachable on port 3306. Start the MySQL service. & pause & exit /b 1)
set "MVN=mvnw.cmd"
where mvn >nul 2>&1 && set "MVN=mvn"
call %MVN% -DskipTests clean package
if errorlevel 1 (echo Build failed. Read the errors above. & pause & exit /b 1)
echo Setup complete. Now run start.bat
pause
