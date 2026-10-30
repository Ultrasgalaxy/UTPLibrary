@echo off
title UTP Library - Spring Boot
cd /d "%~dp0"
echo.
echo ============================================
echo   UTP Library - Iniciando la aplicacion
echo ============================================
echo.
echo   Espera hasta ver "Tomcat started on port 8080"
echo   Despues abre el navegador en:
echo.
echo       http://localhost:8080
echo.
echo   (No cierres esta ventana mientras uses la app)
echo.
call mvnw.cmd spring-boot:run
echo.
echo ============================================
echo   UTP Library se detuvo.
echo ============================================
pause