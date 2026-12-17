@echo off
setlocal EnableExtensions
rem ===================================================================
rem  Dungeon Zero - build.bat
rem  Verifica pre-requisitos, executa os testes e gera target\DungeonZero.jar
rem  Funciona a partir de qualquer pasta (usa caminhos relativos ao script).
rem ===================================================================
set "PROJECT_DIR=%~dp0.."
pushd "%PROJECT_DIR%" || (echo [ERRO] Pasta do projeto nao encontrada. & exit /b 1)

echo [1/3] Verificando pre-requisitos...
where java >nul 2>nul
if errorlevel 1 (
    echo [ERRO] Java nao encontrado no PATH. Instale o JDK 17 ou superior.
    popd & exit /b 1
)
where mvn >nul 2>nul
if errorlevel 1 (
    echo [ERRO] Maven nao encontrado no PATH. Instale o Maven 3.8+ ou use o Maven do IntelliJ.
    popd & exit /b 1
)
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VER=%%~v"
for /f "delims=." %%m in ("%JAVA_VER%") do set "JAVA_MAJOR=%%m"
if not defined JAVA_MAJOR (
    echo [AVISO] Nao foi possivel ler a versao do Java; o Maven validara o Java 17+.
    goto :build
)
if "%JAVA_MAJOR%"=="1" (
    echo [ERRO] Java %JAVA_VER% detectado. E necessario o Java 17 ou superior.
    popd & exit /b 1
)
if %JAVA_MAJOR% LSS 17 (
    echo [ERRO] Java %JAVA_VER% detectado. E necessario o Java 17 ou superior.
    popd & exit /b 1
)
echo       Java %JAVA_VER% encontrado.

:build

echo [2/3] Executando testes e gerando o JAR...
call mvn -B -ntp clean package
if errorlevel 1 (
    echo [ERRO] Falha na compilacao ou nos testes. Veja as mensagens acima.
    popd & exit /b 1
)

echo [3/3] Conferindo o resultado...
if not exist "target\DungeonZero.jar" (
    echo [ERRO] target\DungeonZero.jar nao foi gerado.
    popd & exit /b 1
)
echo.
echo [OK] JAR gerado: %CD%\target\DungeonZero.jar
popd
exit /b 0
