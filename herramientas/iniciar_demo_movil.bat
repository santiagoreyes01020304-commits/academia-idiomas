@echo off
chcp 65001 >nul
title AcademiaIdiomas - Demo en el telefono
cd /d "%~dp0..\frontend"

echo.
echo  ============================================================
echo    AcademiaIdiomas Enterprise - Demo en el telefono
echo  ============================================================
echo.
echo  1. El backend debe estar encendido en IntelliJ (puerto 8080).
echo  2. El telefono debe estar en la MISMA red Wi-Fi que esta PC.
echo  3. Si Windows pregunta por el Firewall, marque "Redes privadas"
echo     y pulse "Permitir acceso".
echo.
echo  Abra en el navegador del telefono una de estas direcciones:
echo.
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /c:"IPv4"') do (
  for /f "tokens=* delims= " %%b in ("%%a") do echo       http://%%b:4200
)
echo.
echo  Para detener la demo, cierre esta ventana.
echo  ------------------------------------------------------------
echo.
call npx ng serve --host 0.0.0.0 --port 4200 --proxy-config proxy.conf.json
pause
