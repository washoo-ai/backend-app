@echo off
title System Lux - Reiniciar base de datos local
cd /d "%~dp0"

echo ATENCION: se borrara TODA la base de datos local (carpeta "data").
echo Al volver a iniciar el backend se creara una base nueva y vacia.
echo.
set /p CONFIRMA=Escribe SI para continuar: 
if /i not "%CONFIRMA%"=="SI" (
  echo Cancelado.
  pause
  exit /b 0
)

if exist data rmdir /s /q data
echo Base de datos local eliminada.
pause
