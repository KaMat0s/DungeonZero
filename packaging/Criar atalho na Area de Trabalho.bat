@echo off
rem Cria o atalho "Dungeon Zero" na Area de Trabalho apontando para o DungeonZero.exe desta pasta.
rem Copiar so o DungeonZero.exe para a Area de Trabalho nao funciona: ele precisa das pastas app e runtime.
setlocal
set "EXE=%~dp0DungeonZero.exe"
if not exist "%EXE%" (
    echo DungeonZero.exe nao foi encontrado nesta pasta.
    echo Deixe este arquivo dentro da pasta DungeonZero, junto do jogo.
    if not defined CI pause
    exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -Command "$d=[Environment]::GetFolderPath('Desktop'); $s=(New-Object -ComObject WScript.Shell).CreateShortcut((Join-Path $d 'Dungeon Zero.lnk')); $s.TargetPath=$env:EXE; $s.WorkingDirectory=(Split-Path $env:EXE); $s.IconLocation=$env:EXE; $s.Save()"
if errorlevel 1 (
    echo Nao foi possivel criar o atalho.
    if not defined CI pause
    exit /b 1
)
echo Atalho "Dungeon Zero" criado na Area de Trabalho.
if not defined CI timeout /t 3 >nul
exit /b 0
