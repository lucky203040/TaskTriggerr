@echo off
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle was not found. Install Gradle 9.4+ or open this folder in IntelliJ IDEA 2025.3+.
  pause
  exit /b 1
)
gradle build
pause
