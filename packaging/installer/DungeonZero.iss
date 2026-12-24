; Dungeon Zero - instalador (Inno Setup 6.3+)
; Instala a versão portátil (target\dist\DungeonZero, com o Java próprio) na pasta do usuário, sem pedir
; administrador e sem usar o Windows Installer (MSI): o MSI antigo podia parar em arquivos travados de outros
; programas no disco com mais espaço livre (ex.: Wallpaper Engine). Cria atalhos e desinstalador.
; Compilar: ISCC.exe /DAppVersion=1.4.2 packaging\installer\DungeonZero.iss

#ifndef AppVersion
  #define AppVersion "dev"
#endif

[Setup]
AppId={{3D6A9C42-7E1B-4F58-9B0D-6C2E8A41F7B3}
AppName=Dungeon Zero
AppVersion={#AppVersion}
AppVerName=Dungeon Zero {#AppVersion}
AppPublisher=Kaique Matos Costa
AppPublisherURL=https://github.com/KaMat0s/DungeonZero
DefaultDirName={localappdata}\Programs\Dungeon Zero
DefaultGroupName=Dungeon Zero
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\..\target\installer
OutputBaseFilename=DungeonZero-Setup
SetupIconFile=..\icon\dungeonzero.ico
UninstallDisplayIcon={app}\DungeonZero.exe
UninstallDisplayName=Dungeon Zero
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
; Só fecha o próprio jogo (se estiver aberto) ao atualizar; nunca mexe em arquivos de outros programas.
CloseApplications=yes
CloseApplicationsFilter=DungeonZero.exe
RestartApplications=no

[Languages]
Name: "brazilianportuguese"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"

[Tasks]
Name: "desktopicon"; Description: "Criar atalho na Área de Trabalho"; GroupDescription: "Atalhos:"

[Files]
Source: "..\..\target\dist\DungeonZero\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
; O script de atalho da versão portátil não é necessário na versão instalada.
Source: "..\LEIA-ME.txt"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\LICENCAS-TERCEIROS.txt"; DestDir: "{app}"; Flags: ignoreversion

[InstallDelete]
; Atualização: remove arquivos de versões anteriores que não existem mais.
Type: filesandordirs; Name: "{app}\app"
Type: filesandordirs; Name: "{app}\runtime"

[Icons]
Name: "{autoprograms}\Dungeon Zero"; Filename: "{app}\DungeonZero.exe"; WorkingDir: "{app}"
Name: "{autodesktop}\Dungeon Zero"; Filename: "{app}\DungeonZero.exe"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\DungeonZero.exe"; Description: "Jogar Dungeon Zero agora"; WorkingDir: "{app}"; Flags: nowait postinstall skipifsilent

[Code]
{ Versões até a 1.0.6 usavam um instalador MSI (Windows Installer). Se uma delas estiver instalada, oferece
  removê-la para não ficarem dois "Dungeon Zero" e atalhos apontando para a versão antiga. As partidas salvas e as
  opções ficam em %APPDATA%\DungeonZero e não são tocadas. }
function FindOldMsiProduct(var ProductCode: String): Boolean;
var
  Keys: TArrayOfString;
  I: Integer;
  Base, Name, Publisher: String;
begin
  Result := False;
  Base := 'SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall\';
  if RegGetSubkeyNames(HKLM64, Base, Keys) then
    for I := 0 to GetArrayLength(Keys) - 1 do
      if RegQueryStringValue(HKLM64, Base + Keys[I], 'DisplayName', Name) and (Name = 'DungeonZero') and
         RegQueryStringValue(HKLM64, Base + Keys[I], 'Publisher', Publisher) and (Publisher = 'Kaique Matos Costa') then
      begin
        ProductCode := Keys[I];
        Result := True;
        Exit;
      end;
end;

function InitializeSetup(): Boolean;
var
  Code: String;
  ResultCode: Integer;
begin
  Result := True;
  if FindOldMsiProduct(Code) then
    if MsgBox('Foi encontrada uma versão antiga do Dungeon Zero, instalada pelo instalador anterior.' + #13#10 +
              'Removê-la agora? Suas partidas salvas e opções são mantidas.', mbConfirmation, MB_YESNO) = IDYES then
      Exec(ExpandConstant('{sys}\msiexec.exe'), '/x ' + Code + ' /qb', '', SW_SHOW, ewWaitUntilTerminated, ResultCode);
end;
