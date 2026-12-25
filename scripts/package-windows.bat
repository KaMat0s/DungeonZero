@echo off
setlocal EnableExtensions
rem ===================================================================
rem  Dungeon Zero - package-windows.bat
rem  Gera a versao portatil com runtime Java proprio:
rem    target\dist\DungeonZero\DungeonZero.exe (+ app\, runtime\, LEIA-ME.txt)
rem    target\DungeonZero-Windows-x64-Portable.zip
rem  Requisitos: Windows 64 bits, JDK 17+ (com jpackage) e Maven.
rem ===================================================================
set "PROJECT_DIR=%~dp0.."
pushd "%PROJECT_DIR%" || (echo [ERRO] Pasta do projeto nao encontrada. & exit /b 1)
set "APP_NAME=DungeonZero"
set "APP_VERSION=1.4.4"

echo [1/5] Verificando JDK e jpackage...
where jpackage >nul 2>nul
if errorlevel 1 (
    echo [ERRO] jpackage nao encontrado. Instale um JDK 17+ completo e coloque a pasta bin no PATH.
    popd & exit /b 1
)
if /i not "%PROCESSOR_ARCHITECTURE%"=="AMD64" (
    if /i not "%PROCESSOR_ARCHITEW6432%"=="AMD64" (
        echo [ERRO] Este pacote e para Windows 64 bits.
        popd & exit /b 1
    )
)

echo [2/5] Compilando, testando e gerando o JAR...
call "%~dp0build.bat"
if errorlevel 1 (popd & exit /b 1)

echo [3/5] Preparando arquivos de entrada...
if exist "target\jpackage-input" rmdir /s /q "target\jpackage-input"
if exist "target\dist" rmdir /s /q "target\dist"
mkdir "target\jpackage-input" || (popd & exit /b 1)
copy /y "target\DungeonZero.jar" "target\jpackage-input\" >nul || (popd & exit /b 1)

echo [4/5] Gerando a versao portatil com runtime Java (jpackage)...
jpackage --type app-image ^
  --name %APP_NAME% ^
  --app-version %APP_VERSION% ^
  --vendor "Kaique Matos Costa" ^
  --description "Dungeon Zero - RPG roguelike de fantasia sombria" ^
  --copyright "Copyright (c) 2026 Kaique Matos Costa" ^
  --input "target\jpackage-input" ^
  --main-jar DungeonZero.jar ^
  --main-class dungeonzero.Main ^
  --icon "packaging\icon\dungeonzero.ico" ^
  --add-modules java.desktop,java.logging ^
  --java-options "-XX:MaxGCPauseMillis=8" ^
  --java-options "-Xms256m" ^
  --jlink-options "--strip-debug --no-man-pages --no-header-files" ^
  --dest "target\dist"
if errorlevel 1 (
    echo [ERRO] O jpackage falhou. Veja as mensagens acima.
    popd & exit /b 1
)
copy /y "packaging\LEIA-ME.txt" "target\dist\%APP_NAME%\" >nul
copy /y "packaging\LICENCAS-TERCEIROS.txt" "target\dist\%APP_NAME%\" >nul
copy /y "packaging\Criar atalho na Area de Trabalho.bat" "target\dist\%APP_NAME%\" >nul

if not exist "target\dist\%APP_NAME%\%APP_NAME%.exe" (
    echo [ERRO] %APP_NAME%.exe nao foi gerado.
    popd & exit /b 1
)
if not exist "target\dist\%APP_NAME%\runtime" (
    echo [ERRO] A pasta runtime nao foi gerada.
    popd & exit /b 1
)

echo [5/5] Compactando...
if exist "target\%APP_NAME%-Windows-x64-Portable.zip" del /q "target\%APP_NAME%-Windows-x64-Portable.zip"
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "Compress-Archive -Path 'target\dist\%APP_NAME%' -DestinationPath 'target\%APP_NAME%-Windows-x64-Portable.zip' -Force"
if errorlevel 1 (
    echo [ERRO] Falha ao gerar o ZIP.
    popd & exit /b 1
)

echo.
echo [OK] Versao portatil: %CD%\target\dist\%APP_NAME%\%APP_NAME%.exe
echo [OK] ZIP:            %CD%\target\%APP_NAME%-Windows-x64-Portable.zip
echo      Teste rapido:   "target\dist\%APP_NAME%\%APP_NAME%.exe" --smoke-test
popd
exit /b 0
