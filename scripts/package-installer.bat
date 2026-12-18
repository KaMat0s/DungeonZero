@echo off
setlocal EnableExtensions
rem ===================================================================
rem  Dungeon Zero - package-installer.bat  (opcional)
rem  Gera target\installer\DungeonZero-Setup.exe com runtime Java,
rem  atalho no menu Iniciar, opcao de atalho na Area de Trabalho e
rem  desinstalacao pelo Windows.
rem  Requisitos: Windows 64 bits, JDK 17+ (jpackage), Maven e WiX Toolset
rem  (WiX 3.x para JDK 17-23: candle.exe/light.exe; JDK 24+ aceita WiX 4/5: wix.exe).
rem ===================================================================
set "PROJECT_DIR=%~dp0.."
pushd "%PROJECT_DIR%" || (echo [ERRO] Pasta do projeto nao encontrada. & exit /b 1)
set "APP_NAME=DungeonZero"
set "APP_VERSION=1.0.0"
rem UUID fixo: permite que versoes novas atualizem a instalacao anterior.
set "UPGRADE_UUID=5f0b6c1e-8d2a-4b7e-9c3f-2a6d1e4b8c70"

echo [1/4] Verificando ferramentas...
where jpackage >nul 2>nul
if errorlevel 1 (
    echo [ERRO] jpackage nao encontrado. Instale um JDK 17+ e coloque a pasta bin no PATH.
    popd & exit /b 1
)
set "HAS_WIX="
where candle >nul 2>nul && where light >nul 2>nul && set "HAS_WIX=3"
where wix >nul 2>nul && set "HAS_WIX=4+"
if not defined HAS_WIX (
    echo [ERRO] WiX Toolset nao encontrado no PATH.
    echo        Instale o WiX 3.14 ^(https://wixtoolset.org^) ou, no Chocolatey: choco install wixtoolset
    echo        A versao portatil nao precisa do WiX: use scripts\package-windows.bat
    popd & exit /b 1
)
echo       WiX %HAS_WIX% encontrado.

echo [2/4] Compilando, testando e gerando o JAR...
call "%~dp0build.bat"
if errorlevel 1 (popd & exit /b 1)
if exist "target\jpackage-input" rmdir /s /q "target\jpackage-input"
if exist "target\installer" rmdir /s /q "target\installer"
mkdir "target\jpackage-input" || (popd & exit /b 1)
copy /y "target\DungeonZero.jar" "target\jpackage-input\" >nul
copy /y "packaging\LEIA-ME.txt" "target\jpackage-input\" >nul

echo [3/4] Gerando o instalador (jpackage --type exe)...
jpackage --type exe ^
  --name %APP_NAME% ^
  --app-version %APP_VERSION% ^
  --vendor "Kaique Matos Costa" ^
  --description "Dungeon Zero - RPG roguelike de fantasia sombria" ^
  --copyright "Copyright (c) 2026 Kaique Matos Costa" ^
  --input "target\jpackage-input" ^
  --main-jar DungeonZero.jar ^
  --main-class dungeonzero.Main ^
  --icon "packaging\icon\dungeonzero.ico" ^
  --add-modules java.desktop ^
  --jlink-options "--strip-debug --no-man-pages --no-header-files" ^
  --win-menu ^
  --win-menu-group "Dungeon Zero" ^
  --win-shortcut ^
  --win-shortcut-prompt ^
  --win-dir-chooser ^
  --win-upgrade-uuid %UPGRADE_UUID% ^
  --dest "target\installer"
if errorlevel 1 (
    echo [ERRO] O jpackage falhou ao gerar o instalador. Veja as mensagens acima.
    popd & exit /b 1
)

echo [4/4] Renomeando para DungeonZero-Setup.exe...
if not exist "target\installer\%APP_NAME%-%APP_VERSION%.exe" (
    echo [ERRO] Instalador nao encontrado em target\installer.
    popd & exit /b 1
)
move /y "target\installer\%APP_NAME%-%APP_VERSION%.exe" "target\installer\DungeonZero-Setup.exe" >nul
echo.
echo [OK] Instalador: %CD%\target\installer\DungeonZero-Setup.exe
popd
exit /b 0
