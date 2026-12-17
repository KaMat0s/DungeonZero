@echo off
setlocal EnableExtensions
rem ===================================================================
rem  Dungeon Zero - run.bat
rem  Executa target\DungeonZero.jar (gere antes com scripts\build.bat).
rem ===================================================================
set "JAR=%~dp0..\target\DungeonZero.jar"

if not exist "%JAR%" (
    echo [ERRO] Arquivo nao encontrado: %JAR%
    echo        Gere o JAR primeiro com: scripts\build.bat
    exit /b 1
)
where java >nul 2>nul
if errorlevel 1 (
    echo [ERRO] Java nao encontrado no PATH. Instale o Java 17 ou superior,
    echo        ou use a versao portatil, que ja inclui o Java.
    exit /b 1
)
java -jar "%JAR%" %*
exit /b %errorlevel%
