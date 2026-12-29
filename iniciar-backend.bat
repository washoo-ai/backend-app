@echo off
title System Lux - Backend
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
  echo.
  echo [ERROR] No se encontro Java. Instala JDK 17 o superior:
  echo         https://adoptium.net
  echo.
  pause
  exit /b 1
)

REM Perfil local: base de datos H2 en la carpeta "data" (se crea sola la primera vez)
set SPRING_PROFILES_ACTIVE=local

REM ---- Correo para recordatorios ----
set RECORDATORIOS_ACTIVOS=false

echo ============================================================
echo  System Lux - Backend  (http://localhost:8080)
echo  Primera vez: descarga dependencias (necesita internet) y
echo  crea la base de datos y el usuario inicial automaticamente.
echo  Usuario: admin   Clave inicial: configurada localmente
echo ============================================================
echo  Recordatorios: %RECORDATORIOS_ACTIVOS%
echo ============================================================
echo.

call mvnw.cmd spring-boot:run

echo.
echo El backend se detuvo.
pause
