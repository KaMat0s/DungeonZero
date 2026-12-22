@echo off
setlocal EnableExtensions
rem ===================================================================
rem  Dungeon Zero - package-installer.bat  (opcional)
rem  Gera target\installer\DungeonZero-Setup.exe com Inno Setup a partir
rem  da versao portatil (target\dist\DungeonZero, com Java proprio):
rem  instala na pasta do usuario (sem administrador e sem Windows
rem  Installer/MSI), cria atalhos no menu Iniciar e na Area de Trabalho e
rem  o desinstalador do Windows.
rem  Requisitos: Inno Setup 6.3+ (ISCC.exe). Se a versao portatil ainda
rem  nao existir, ela e gerada antes (scripts\package-windows.bat).
rem ===================================================================
set "PROJECT_DIR=%~dp0.."
pushd "%PROJECT_DIR%" || (echo [ERRO] Pasta do projeto nao encontrada. & exit /b 1)
set "APP_VERSION=1.1.0"

echo [1/3] Procurando o Inno Setup...
set "ISCC="
for %%P in ("%ProgramFiles(x86)%\Inno Setup 6\ISCC.exe" "%ProgramFiles%\Inno Setup 6\ISCC.exe" "%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe") do (
    if exist "%%~P" set "ISCC=%%~P"
)
if not defined ISCC (
    where ISCC >nul 2>nul && set "ISCC=ISCC"
)
if not defined ISCC (
    echo [ERRO] Inno Setup 6 nao encontrado. Instale em https://jrsoftware.org/isdl.php
    echo        ou pelo Chocolatey: choco install innosetup
    echo        A versao portatil nao precisa de instalador: use scripts\package-windows.bat
    popd & exit /b 1
)

echo [2/3] Versao portatil...
if not exist "target\dist\DungeonZero\DungeonZero.exe" (
    call "%~dp0package-windows.bat"
    if errorlevel 1 (popd & exit /b 1)
)

echo [3/3] Gerando o instalador...
if exist "target\installer" rmdir /s /q "target\installer"
"%ISCC%" /Q /DAppVersion=%APP_VERSION% "packaging\installer\DungeonZero.iss"
if errorlevel 1 (
    echo [ERRO] O Inno Setup falhou. Veja as mensagens acima.
    popd & exit /b 1
)
if not exist "target\installer\DungeonZero-Setup.exe" (
    echo [ERRO] DungeonZero-Setup.exe nao foi gerado.
    popd & exit /b 1
)
echo.
echo [OK] Instalador: %CD%\target\installer\DungeonZero-Setup.exe
popd
exit /b 0
