@echo off
cd /d "%~dp0"
if not exist config\database.properties (
  echo Copy config\database.properties.example to config\database.properties and edit the database settings first.
  pause
  exit /b 1
)
set "APP_JAR=school-management.jar"
if not exist "%APP_JAR%" set "APP_JAR=target\school-management-1.0.0.jar"
if exist runtime\bin\java.exe (
  runtime\bin\java.exe -jar "%APP_JAR%"
) else if exist dist\runtime\bin\java.exe (
  dist\runtime\bin\java.exe -jar "%APP_JAR%"
) else (
  java -jar "%APP_JAR%"
)
if errorlevel 1 pause
