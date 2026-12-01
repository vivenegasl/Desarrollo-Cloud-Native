@echo off
REM ==============================================================================
REM Script de Ejecucion Local: TicketFlow Securitizado (Sumativa 2 - Duoc UC)
REM ==============================================================================

echo ==============================================================================
echo INICIANDO MICROSERVICIO SECURITIZADO - SPRING BOOT + AZURE AD DUAL MODE
echo ==============================================================================

set MAVEN_CMD="C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd"

if not exist %MAVEN_CMD% (
    echo [AVISO] No se encontro Maven en NetBeans, intentando comando 'mvn' del sistema...
    set MAVEN_CMD=mvn
)

cd /d "%~dp0..\ticket-service"

echo Compilando y ejecutando microservicio en perfil dev (puerto 8080)...
%MAVEN_CMD% spring-boot:run -Dspring-boot.run.profiles=dev

pause
