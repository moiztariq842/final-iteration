#if Edition == "Desktop"
  #define DbDefault "3307"
  #define HasDatabase 1
#elif Edition == "Server"
  #define DbDefault "3308"
  #define HasDatabase 1
#elif Edition == "Client"
  #define HasDatabase 0
#else
  #error Select Desktop, Client, or Server with /DEdition.
#endif

#define ProductTitle "Persian Learning - " + Edition

[Setup]
AppId=PersianLearning.V5.{#Edition}
AppName={#ProductTitle}
AppVersion=5.0.0
DefaultDirName={autopf}\PersianLearning\{#Edition}
DisableDirPage=yes
DisableProgramGroupPage=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0.22000
PrivilegesRequired=admin
OutputDir={#ReleaseRoot}
OutputBaseFilename=PersianLearning-{#Edition}-Setup
Compression=lzma2/fast
SolidCompression=yes
SetupLogging=yes
SetupMutex=Global\PersianLearningV5Setup
AllowCancelDuringInstall=no
RestartApplications=no
UninstallDisplayIcon={app}\jre\bin\java.exe
WizardStyle=modern

[Files]
Source: "Configure-Installation.ps1"; Flags: dontcopy
Source: "Configure-Installation.ps1"; DestDir: "{app}"; Flags: ignoreversion
Source: "THIRD-PARTY.md"; DestDir: "{app}"; Flags: ignoreversion
Source: "{#StageRoot}\{#Edition}\lib\*"; DestDir: "{app}\lib"; Flags: ignoreversion
Source: "{#JreRoot}\*"; DestDir: "{app}\jre"; Flags: ignoreversion recursesubdirs createallsubdirs
#if HasDatabase
Source: "{#VcRedist}"; DestName: "vc_redist.x64.exe"; Flags: dontcopy
Source: "{#MySqlRoot}\*"; DestDir: "{app}\mysql"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "{#StageRoot}\{#Edition}\schema.sql"; DestDir: "{app}"; Flags: ignoreversion
Source: "Launch-Local.cmd"; DestDir: "{app}"; Flags: ignoreversion
#endif

#if Edition == "Server"
[Tasks]
Name: "lan"; Description: "Allow connections from the classroom LAN (private and domain networks)"; Flags: unchecked
#endif

[Icons]
#if Edition == "Client"
Name: "{commonprograms}\{#ProductTitle}"; Filename: "{app}\jre\bin\javaw.exe"; Parameters: "-Dfile.encoding=UTF-8 -cp ""{app}\lib\*"" edu.persianlearningapp.client.ClientMain"; WorkingDir: "{commonappdata}\PersianLearning\Client"
#else
Name: "{commonprograms}\{#ProductTitle}"; Filename: "{app}\Launch-Local.cmd"; Parameters: "{#Edition}"; WorkingDir: "{commonappdata}\PersianLearning\{#Edition}"; IconFilename: "{app}\jre\bin\java.exe"
#endif

[Code]
var
  DatabasePage, NetworkPage: TInputQueryWizardPage;
  RestartDatabase: Boolean;
  SetupCompleted: Boolean;

function Quoted(const Value: String): String;
begin
  Result := '"' + Value + '"';
end;

function Setting(const Key, Fallback: String): String;
begin
  Result := ExpandConstant('{param:' + Key + '|}');
  if Result = '' then
    Result := GetIniString('setup', Key, Fallback,
      ExpandConstant('{commonappdata}\PersianLearning\{#Edition}\setup.ini'));
end;

procedure InitializeWizard;
var
  PreviousPage: Integer;
begin
  PreviousPage := wpSelectDir;
#if HasDatabase
  DatabasePage := CreateInputQueryPage(PreviousPage, 'Local database',
    'Choose the port for this edition''s bundled MySQL.',
    'Use the suggested port or enter an unused port.');
  DatabasePage.Add('MySQL port:', False);
  DatabasePage.Values[0] := Setting('DbPort', '{#DbDefault}');
  PreviousPage := DatabasePage.ID;
#endif
#if Edition != "Desktop"
  NetworkPage := CreateInputQueryPage(PreviousPage, 'Server connection',
    'Set the address and ports for the distributed app.',
    'For two machines, enter the server''s classroom LAN address. Use localhost for one machine.');
  NetworkPage.Add('Server address:', False);
  NetworkPage.Values[0] := Setting('HostName', 'localhost');
  NetworkPage.Add('Registry port:', False);
  NetworkPage.Values[1] := Setting('RegistryPort', '1099');
  NetworkPage.Add('Service name:', False);
  NetworkPage.Values[2] := Setting('ServiceName', 'PersianLearningService');
#if Edition == "Server"
  NetworkPage.Add('Service port:', False);
  NetworkPage.Values[3] := Setting('ServicePort', '1100');
#endif
#endif
end;

function ValidPort(const Value: String; Minimum: Integer): Boolean;
var
  Index, Port: Integer;
begin
  Result := False;
  for Index := 1 to Length(Value) do
    if (Value[Index] < '0') or (Value[Index] > '9') then
      Exit;
  Port := StrToIntDef(Value, -1);
  Result := (Port >= Minimum) and (Port <= 65535);
end;

function ValidToken(const Value, Punctuation: String; MaxLength: Integer): Boolean;
var
  Index: Integer;
  Ch: Char;
begin
  Result := False;
  if (Value = '') or (Length(Value) > MaxLength) then
    Exit;
  for Index := 1 to Length(Value) do begin
    Ch := Value[Index];
    if not (((Ch >= 'a') and (Ch <= 'z')) or ((Ch >= 'A') and (Ch <= 'Z')) or
      ((Ch >= '0') and (Ch <= '9')) or (Pos(Ch, Punctuation) > 0)) then
      Exit;
  end;
  Result := True;
end;

function ValidateSettings: String;
begin
  Result := '';
#if HasDatabase
  if not ValidPort(DatabasePage.Values[0], 1024) then begin
    Result := 'Enter a MySQL port between 1024 and 65535.';
    Exit;
  end;
#endif
#if Edition != "Desktop"
  if not ValidToken(NetworkPage.Values[0], '.-', 253) then
    Result := 'Enter an IPv4 address or DNS name for the server.'
  else if not ValidPort(NetworkPage.Values[1], 1) then
    Result := 'Enter a registry port between 1 and 65535.'
  else if not ValidToken(NetworkPage.Values[2], '._-', 80) then
    Result := 'Enter a service name using letters, digits, dots, underscores, or hyphens.'
#if Edition == "Server"
  else if not ValidPort(NetworkPage.Values[3], 1) then
    Result := 'Enter a service port between 1 and 65535.'
  else if (StrToInt(NetworkPage.Values[1]) = StrToInt(NetworkPage.Values[3])) or
    (StrToInt(DatabasePage.Values[0]) = StrToInt(NetworkPage.Values[1])) or
    (StrToInt(DatabasePage.Values[0]) = StrToInt(NetworkPage.Values[3])) then
    Result := 'Choose three distinct ports.';
#else
    ;
#endif
#endif
end;

function NextButtonClick(CurPageID: Integer): Boolean;
var
  MessageText: String;
begin
  Result := True;
  if CurPageID = wpReady then begin
    MessageText := ValidateSettings;
    Result := MessageText = '';
    if not Result then
      SuppressibleMsgBox(MessageText, mbError, MB_OK, IDOK);
  end;
end;

function RunConfiguration(const Operation: String; IncludeSettings: Boolean;
  var ExitCode: Integer): String;
var
  ScriptPath, StatusPath, Arguments: String;
  Lines: TArrayOfString;
begin
  Result := '';
  StatusPath := ExpandConstant('{tmp}\persian-setup-status.txt');
  DeleteFile(StatusPath);
  if Operation = 'Uninstall' then
    ScriptPath := ExpandConstant('{app}\Configure-Installation.ps1')
  else
    ScriptPath := ExpandConstant('{tmp}\Configure-Installation.ps1');
  Arguments := '-NoLogo -NoProfile -NonInteractive -ExecutionPolicy Bypass -File ' + Quoted(ScriptPath) +
    ' -Action ' + Operation + ' -Edition {#Edition} -AppDir ' + Quoted(ExpandConstant('{app}')) +
    ' -SetupStatus ' + Quoted(StatusPath);
  if IncludeSettings then begin
#if HasDatabase
    Arguments := Arguments + ' -DbPort ' + DatabasePage.Values[0];
#endif
#if Edition != "Desktop"
    Arguments := Arguments + ' -HostName ' + Quoted(NetworkPage.Values[0]) +
      ' -RegistryPort ' + NetworkPage.Values[1] + ' -ServiceName ' + Quoted(NetworkPage.Values[2]);
#endif
#if Edition == "Server"
    Arguments := Arguments + ' -ServicePort ' + NetworkPage.Values[3];
    if WizardIsTaskSelected('lan') then
      Arguments := Arguments + ' -Lan 1';
#endif
  end;
  if not Exec(ExpandConstant('{sys}\WindowsPowerShell\v1.0\powershell.exe'),
    Arguments, ExpandConstant('{tmp}'), SW_HIDE, ewWaitUntilTerminated, ExitCode) then begin
    Result := 'Windows PowerShell could not start the installer configuration.';
    Exit;
  end;
  if (ExitCode <> 0) and (ExitCode <> 10) then begin
    if LoadStringsFromFile(StatusPath, Lines) and (GetArrayLength(Lines) > 0) then
      Result := Lines[0]
    else
      Result := 'Installer configuration failed (exit ' + IntToStr(ExitCode) + ').';
  end;
end;

#if HasDatabase
function RuntimeInstalled: Boolean;
var
  Installed, Major, Minor: Cardinal;
  Key: String;
begin
  Key := 'SOFTWARE\Microsoft\VisualStudio\14.0\VC\Runtimes\x64';
  Result := RegQueryDWordValue(HKLM64, Key, 'Installed', Installed) and (Installed = 1) and
    RegQueryDWordValue(HKLM64, Key, 'Major', Major) and
    RegQueryDWordValue(HKLM64, Key, 'Minor', Minor) and ((Major > 14) or ((Major = 14) and (Minor >= 29)));
end;

function EnsureRuntime(var NeedsRestart: Boolean): String;
var
  ExitCode: Integer;
begin
  Result := '';
  if RuntimeInstalled then
    Exit;
  ExtractTemporaryFile('vc_redist.x64.exe');
  if not Exec(ExpandConstant('{tmp}\vc_redist.x64.exe'), '/install /quiet /norestart',
    ExpandConstant('{tmp}'), SW_HIDE, ewWaitUntilTerminated, ExitCode) then begin
    Result := 'The bundled Microsoft Visual C++ runtime installer could not start.';
    Exit;
  end;
  if (ExitCode = 3010) or (ExitCode = 1641) then begin
    NeedsRestart := True;
    Result := 'Restart Windows to finish installing the Microsoft Visual C++ runtime, then run Setup again.';
  end else if not RuntimeInstalled then
    Result := 'Microsoft Visual C++ runtime installation failed (exit ' + IntToStr(ExitCode) + ').';
end;
#endif

function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  ExitCode: Integer;
begin
  Result := ValidateSettings;
  if Result <> '' then
    Exit;
#if HasDatabase
  Result := EnsureRuntime(NeedsRestart);
  if Result <> '' then
    Exit;
#endif
  ExtractTemporaryFile('Configure-Installation.ps1');
  Result := RunConfiguration('Prepare', True, ExitCode);
  RestartDatabase := RestartDatabase or ((Result = '') and (ExitCode = 10));
end;

procedure CurStepChanged(CurStep: TSetupStep);
var
  ResultMessage: String;
  ExitCode: Integer;
begin
  if CurStep = ssPostInstall then begin
    WizardForm.StatusLabel.Caption := 'Configuring {#ProductTitle}...';
    ResultMessage := RunConfiguration('Install', True, ExitCode);
    if ResultMessage <> '' then
      RaiseException(ResultMessage);
  end else if CurStep = ssDone then
    SetupCompleted := True;
end;

procedure DeinitializeSetup;
var
  ExitCode: Integer;
begin
  if RestartDatabase and not SetupCompleted then
    Log(RunConfiguration('Resume', False, ExitCode));
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
var
  ResultMessage: String;
  ExitCode: Integer;
begin
  if CurUninstallStep = usUninstall then begin
    ResultMessage := RunConfiguration('Uninstall', False, ExitCode);
    if ResultMessage <> '' then
      RaiseException(ResultMessage);
  end;
end;
