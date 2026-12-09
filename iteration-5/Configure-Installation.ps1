#requires -Version 5.1
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('Prepare', 'Install', 'Resume', 'Uninstall')][string]$Action,
    [Parameter(Mandatory)][ValidateSet('Desktop', 'Client', 'Server')][string]$Edition,
    [Parameter(Mandatory)][string]$AppDir,
    [int]$DbPort = 3307,
    [string]$HostName = 'localhost',
    [int]$RegistryPort = 1099,
    [int]$ServicePort = 1100,
    [string]$ServiceName = 'PersianLearningService',
    [ValidateSet('0', '1')][string]$Lan = '0',
    [string]$SetupStatus
)

$ErrorActionPreference = 'Stop'
$root = Join-Path ([Environment]::GetFolderPath('CommonApplicationData')) 'PersianLearning'
$homeDir = Join-Path $root $Edition
$dbRoot = Join-Path $homeDir 'database'
$dbData = Join-Path $dbRoot 'data'
$dbIni = Join-Path $dbRoot 'mysql.ini'
$readyFile = Join-Path $dbRoot 'ready'
$pendingFile = Join-Path $dbRoot 'pending'
$dbProperties = Join-Path $homeDir 'db.properties'
$mysqlService = 'PersianLearningV5' + $Edition + 'DB'
$mysqlServer = Join-Path $AppDir 'mysql\bin\mysqld.exe'
$mysqlClient = Join-Path $AppDir 'mysql\bin\mysql.exe'
$firewallName = 'PersianLearningV5-RMI'
$mysqlUser = 'persian_app_user'
$administrators = [Security.Principal.SecurityIdentifier]::new('S-1-5-32-544')
$system = [Security.Principal.SecurityIdentifier]::new('S-1-5-18')
$users = [Security.Principal.SecurityIdentifier]::new('S-1-5-32-545')
$newline = [Environment]::NewLine

function Write-Text([string]$Path, [string]$Value) {
    $tempFile = "$Path.new"
    [IO.File]::WriteAllText($tempFile, $Value, [Text.UTF8Encoding]::new($false))
    if ([IO.File]::Exists($Path)) { [IO.File]::Replace($tempFile, $Path, [NullString]::Value) }
    else { [IO.File]::Move($tempFile, $Path) }
}

function Protect-Directory([string]$Path, [string]$UserRights) {
    if (-not (Test-Path -LiteralPath $Path -PathType Container)) {
        $null = New-Item -ItemType Directory -Path $Path
    }
    $item = Get-Item -LiteralPath $Path -Force
    if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
        throw "The installer cannot use a redirected directory: $Path"
    }
    $security = Get-Acl -LiteralPath $Path
    $trustedOwner = $security.GetOwner([Security.Principal.SecurityIdentifier])
    if ($trustedOwner -notin @($administrators, $system, [Security.Principal.WindowsIdentity]::GetCurrent().User)) {
        throw "The installer cannot use a directory owned by another account: $Path"
    }
    $security.SetAccessRuleProtection($true, $false)
    foreach ($rule in @($security.Access)) { $security.RemoveAccessRuleSpecific($rule) }
    $security.SetOwner($administrators)
    foreach ($principal in @($administrators, $system)) {
        $security.AddAccessRule([Security.AccessControl.FileSystemAccessRule]::new(
            $principal, 'FullControl', 'ContainerInherit,ObjectInherit', 'None', 'Allow'))
    }
    if ($UserRights) {
        $security.AddAccessRule([Security.AccessControl.FileSystemAccessRule]::new(
            $users, $UserRights, 'ContainerInherit,ObjectInherit', 'None', 'Allow'))
    }
    Set-Acl -LiteralPath $Path -AclObject $security
}

function Get-OwnedService {
    $service = Get-Service -Name $mysqlService -ErrorAction SilentlyContinue
    if ($service) {
        $key = "HKLM:\SYSTEM\CurrentControlSet\Services\$mysqlService"
        $image = (Get-ItemProperty -LiteralPath $key -Name ImagePath).ImagePath
        $pattern = '^"?' + [regex]::Escape($mysqlServer) + '"?\s.+'
        if ($image -notmatch $pattern -or $image.IndexOf($dbIni, [StringComparison]::OrdinalIgnoreCase) -lt 0) {
            throw "The existing service $mysqlService belongs to a different installation."
        }
    }
    return $service
}

function Stop-OwnedService {
    $service = Get-OwnedService
    if ($service -and $service.Status -ne 'Stopped') {
        Stop-Service -InputObject $service
        $service.WaitForStatus('Stopped', [TimeSpan]::FromSeconds(30))
        return $true
    }
    return $false
}

function Remove-OwnedService {
    if (Get-OwnedService) {
        $null = Stop-OwnedService
        $result = Invoke-Child "$env:SystemRoot\System32\sc.exe" @('delete', $mysqlService)
        if ($result.ExitCode -ne 0) { throw "Windows could not remove the service $mysqlService." }
    }
}

function Test-FreePort([int]$Port) {
    $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Any, $Port)
    $listener.ExclusiveAddressUse = $true
    try { $listener.Start() }
    catch [Net.Sockets.SocketException] { throw "TCP port $Port is in use or reserved. Choose a different port." }
    finally { $listener.Stop() }
}

function Assert-Settings {
    if ($Edition -ne 'Client' -and ($DbPort -lt 1024 -or $DbPort -gt 65535)) {
        throw 'Enter a MySQL port between 1024 and 65535.'
    }
    if ($Edition -ne 'Desktop') {
        if ($HostName -notmatch '^[a-zA-Z0-9](?:[a-zA-Z0-9.-]{0,251}[a-zA-Z0-9])?$') {
            throw 'Enter an IPv4 address or DNS name for the server.'
        }
        if ($RegistryPort -lt 1 -or $RegistryPort -gt 65535 -or $ServiceName -notmatch '^[A-Za-z0-9_.-]{1,80}$') {
            throw 'Enter a valid registry port and a service name containing letters, numbers, dots, underscores, or hyphens.'
        }
    }
    if ($Edition -eq 'Server' -and ($ServicePort -lt 1 -or $ServicePort -gt 65535 -or
        $RegistryPort -eq $ServicePort -or $DbPort -in @($RegistryPort, $ServicePort))) {
        throw 'Enter distinct, valid MySQL, RMI registry, and RMI service ports.'
    }
}

function Invoke-Child([string]$Program, [string[]]$Arguments, [string]$InputText = '') {
    $start = [Diagnostics.ProcessStartInfo]::new()
    $start.FileName = $Program
    $start.Arguments = (($Arguments | ForEach-Object { '"' + $_ + '"' }) -join ' ')
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.RedirectStandardInput = $true
    $process = [Diagnostics.Process]::Start($start)
    try {
        $stdout = $process.StandardOutput.ReadToEndAsync()
        $stderr = $process.StandardError.ReadToEndAsync()
        if ($InputText) {
            $bytes = [Text.Encoding]::UTF8.GetBytes($InputText)
            $process.StandardInput.BaseStream.Write($bytes, 0, $bytes.Length)
        }
        $process.StandardInput.Close()
        if (-not $process.WaitForExit(120000)) {
            $process.Kill()
            throw "$(Split-Path -Leaf $Program) did not finish within two minutes."
        }
        [PSCustomObject]@{ ExitCode = $process.ExitCode; Text = $stdout.Result + $newline + $stderr.Result }
    } finally {
        $process.Dispose()
    }
}

function New-Password {
    $bytes = New-Object byte[] 32
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) }
    finally { $random.Dispose() }
    return 'Pl5!' + [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
}

function Write-MySqlSettings {
    $basedir = (Split-Path -Parent (Split-Path -Parent $mysqlServer)).Replace('\', '/')
    $dataDir = $dbData.Replace('\', '/')
    Write-Text $dbIni @"
[mysqld]
basedir="$basedir"
datadir="$dataDir"
bind-address=127.0.0.1
port=$DbPort
mysqlx=OFF
character-set-server=utf8mb4
collation-server=utf8mb4_unicode_ci
"@
}

function Set-MySqlLogin([string]$Path, [string]$UserName, [string]$Password) {
    $escaped = $Password.Replace('\', '\\').Replace('"', '\"')
    Write-Text $Path @"
[client]
protocol=TCP
host=127.0.0.1
port=$DbPort
user=$UserName
password="$escaped"
"@
}

function Invoke-MySql([string]$Login, [string]$Sql) {
    Invoke-Child $mysqlClient @("--defaults-file=$Login", '--no-login-paths', '--batch', '--skip-column-names',
        '--default-character-set=utf8mb4', '--connect-timeout=2', '--get-server-public-key',
        '--connect-expired-password') ($Sql + $newline)
}

function Start-DatabaseService {
    if (-not (Get-OwnedService)) {
        Test-FreePort $DbPort
        $result = Invoke-Child $mysqlServer @('--install', $mysqlService, "--defaults-file=$dbIni")
        if ($result.ExitCode -ne 0 -or -not (Get-OwnedService)) {
            throw "MySQL could not register the service $mysqlService."
        }
    }
    Start-Service -Name $mysqlService
}

function Clear-PendingDatabase {
    if (-not (Test-Path -LiteralPath $pendingFile) -or (Test-Path -LiteralPath $readyFile)) { return }
    Remove-OwnedService
    if (Test-Path -LiteralPath $dbData) {
        $data = Get-Item -LiteralPath $dbData -Force
        if ($data.FullName -ne [IO.Path]::GetFullPath($dbData) -or
            ($data.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw 'The unfinished database directory is redirected.'
        }
        $quarantine = Join-Path $dbRoot ('unfinished-' + [Guid]::NewGuid().ToString('N'))
        Move-Item -LiteralPath $data.FullName -Destination $quarantine
    }
    Remove-Item -LiteralPath $pendingFile
}

function Initialize-Database([string]$Login) {
    Write-Text $pendingFile 'Setup is creating a new database.'
    $init = Invoke-Child $mysqlServer @("--defaults-file=$dbIni", '--initialize', '--console')
    $temporary = [regex]::Match($init.Text, 'temporary password is generated for root@localhost:\s+(\S+)')
    if ($init.ExitCode -ne 0 -or -not $temporary.Success) {
        throw "MySQL could not initialize the data directory (exit $($init.ExitCode))."
    }
    Set-MySqlLogin $Login 'root' $temporary.Groups[1].Value
    Start-DatabaseService
    $until = [DateTime]::UtcNow.AddSeconds(30)
    do {
        $probe = Invoke-MySql $Login 'SELECT 1;'
        if ($probe.ExitCode -eq 0 -or $probe.Text -match 'ERROR 1820') { break }
        Start-Sleep -Milliseconds 500
    } while ([DateTime]::UtcNow -lt $until)
    if ($probe.ExitCode -ne 0 -and $probe.Text -notmatch 'ERROR 1820') {
        throw 'MySQL did not accept the initial local connection.'
    }
    $appPassword = New-Password
    $adminPassword = New-Password
    $schema = [IO.File]::ReadAllText((Join-Path $AppDir 'schema.sql'))
    $sql = @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$adminPassword';
$schema
CREATE USER '$mysqlUser'@'127.0.0.1' IDENTIFIED BY '$appPassword';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
  ON persian_app.* TO '$mysqlUser'@'127.0.0.1';
"@
    $result = Invoke-MySql $Login $sql
    if ($result.ExitCode -ne 0) { throw 'MySQL rejected the database schema or account setup.' }
    Set-MySqlLogin (Join-Path $dbRoot 'administrator.cnf') 'root' $adminPassword
    Write-Text $dbProperties @"
DB_HOST=127.0.0.1
DB_PORT=$DbPort
DB_NAME=persian_app
DB_USER=$mysqlUser
DB_PASSWORD=$appPassword
"@
}

function Verify-Database([string]$Login) {
    $line = Get-Content -LiteralPath $dbProperties | Where-Object { $_.StartsWith('DB_PASSWORD=') }
    if (-not $line) { throw 'The existing app database credentials are missing.' }
    Set-MySqlLogin $Login $mysqlUser $line.Substring('DB_PASSWORD='.Length)
    $until = [DateTime]::UtcNow.AddSeconds(15)
    do {
        $result = Invoke-MySql $Login 'SELECT COUNT(*) FROM persian_app.chapters;'
        if ($result.ExitCode -eq 0 -or $result.Text -notmatch 'ERROR 2003') { break }
        Start-Sleep -Milliseconds 500
    } while ([DateTime]::UtcNow -lt $until)
    if ($result.ExitCode -ne 0) { throw 'The application account could not read its MySQL database.' }
}

function Set-LanFirewall {
    $rule = Get-NetFirewallRule -Name $firewallName -ErrorAction SilentlyContinue
    if ($Lan -eq '0') {
        if ($rule) { Remove-NetFirewallRule -InputObject $rule }
        return
    }
    $settings = @{
        Enabled = 'True'; Direction = 'Inbound'; Action = 'Allow'; Profile = @('Private', 'Domain')
        Program = (Join-Path $AppDir 'jre\bin\java.exe'); Protocol = 'TCP'
        LocalPort = @("$RegistryPort", "$ServicePort"); RemoteAddress = 'LocalSubnet'
    }
    if ($rule) { Set-NetFirewallRule -Name $firewallName @settings | Out-Null }
    else {
        New-NetFirewallRule -Name $firewallName -DisplayName 'Persian Learning RMI (classroom LAN)' @settings | Out-Null
    }
}

function Write-AppSettings {
    $setup = '[setup]' + $newline
    if ($Edition -ne 'Client') {
        $setup += "DbPort=$DbPort" + $newline
        Write-Text (Join-Path $homeDir 'config.properties') 'dal.factory=edu.persianlearningapp.dataaccesslayer.MySQLDAOFactory'
    }
    if ($Edition -ne 'Desktop') {
        $setup += "HostName=$HostName" + $newline + "RegistryPort=$RegistryPort" + $newline + "ServiceName=$ServiceName" + $newline
    }
    if ($Edition -eq 'Client') {
        Write-Text (Join-Path $homeDir 'client.properties') @"
server.host=$HostName
server.registryPort=$RegistryPort
server.serviceName=$ServiceName
server.pollSeconds=5
server.timeoutMillis=10000
"@
    }
    if ($Edition -eq 'Server') {
        $setup += "ServicePort=$ServicePort" + $newline
        Protect-Directory (Join-Path $homeDir 'logs') 'Modify'
        Write-Text (Join-Path $homeDir 'server.properties') @"
rmi.hostname=$HostName
rmi.registryPort=$RegistryPort
rmi.servicePort=$ServicePort
rmi.serviceName=$ServiceName
"@
    }
    Write-Text (Join-Path $homeDir 'setup.ini') $setup
}

function Install-Edition {
    Protect-Directory $root 'ReadAndExecute'
    Protect-Directory $homeDir 'ReadAndExecute'
    if ($Edition -eq 'Client') {
        Write-AppSettings
        return
    }
    Protect-Directory $dbRoot ''
    Clear-PendingDatabase
    $newDatabase = -not (Test-Path -LiteralPath $readyFile)
    if ($newDatabase -and (Test-Path -LiteralPath $dbData)) {
        throw 'An unrecognized MySQL data directory already exists. Setup left it in place.'
    }
    $databaseAdmin = Join-Path $dbRoot 'administrator.cnf'
    $existingService = [bool](Get-OwnedService)
    if ($newDatabase -and $existingService) { throw "The service $mysqlService has no initialized database record." }
    $configFiles = @($dbIni, $dbProperties, $databaseAdmin, (Join-Path $homeDir 'config.properties'),
        (Join-Path $homeDir 'server.properties'), (Join-Path $homeDir 'setup.ini'))
    $original = @{}
    foreach ($file in $configFiles) {
        if (Test-Path -LiteralPath $file) { $original[$file] = [IO.File]::ReadAllText($file) }
    }
    $login = Join-Path $dbRoot ('setup-' + [Guid]::NewGuid().ToString('N') + '.cnf')
    try {
        Write-MySqlSettings
        if ($newDatabase) { Initialize-Database $login }
        else {
            Start-DatabaseService
            Write-Text $dbProperties ([regex]::Replace($original[$dbProperties], '(?m)^DB_PORT=\d+', "DB_PORT=$DbPort"))
            Write-Text $databaseAdmin ([regex]::Replace($original[$databaseAdmin], '(?m)^port=\d+', "port=$DbPort"))
        }
        Verify-Database $login
        Write-AppSettings
        if ($Edition -eq 'Server') { Set-LanFirewall }
        if ($newDatabase) { Move-Item -LiteralPath $pendingFile -Destination $readyFile }
    } catch {
        if ($newDatabase) {
            Clear-PendingDatabase
            if ($Edition -eq 'Server') {
                $Lan = '0'
                Set-LanFirewall
            }
        } elseif ($existingService) {
            $null = Stop-OwnedService
        } else {
            Remove-OwnedService
        }
        foreach ($file in $configFiles) {
            if ($original.ContainsKey($file)) { Write-Text $file $original[$file] }
            elseif (Test-Path -LiteralPath $file) { Remove-Item -LiteralPath $file }
        }
        throw
    } finally {
        if (Test-Path -LiteralPath $login) { Remove-Item -LiteralPath $login }
    }
}

try {
    switch ($Action) {
        'Prepare' {
            Assert-Settings
            $resume = $false
            try {
                if ($Edition -ne 'Client') {
                    $resume = Stop-OwnedService
                    Test-FreePort $DbPort
                }
                if ($Edition -eq 'Server') {
                    Test-FreePort $RegistryPort
                    Test-FreePort $ServicePort
                }
            } catch {
                if ($resume) { Start-Service -Name $mysqlService }
                throw
            }
            if ($resume) { exit 10 }
        }
        'Install' {
            Assert-Settings
            Install-Edition
        }
        'Resume' {
            if ($Edition -ne 'Client' -and (Get-OwnedService)) { Start-Service -Name $mysqlService }
        }
        'Uninstall' {
            if ($Edition -eq 'Server') {
                $Lan = '0'
                Set-LanFirewall
            }
            if ($Edition -ne 'Client') { Remove-OwnedService }
        }
    }
    exit 0
} catch {
    $message = $_.Exception.Message
    if ($SetupStatus) { [IO.File]::WriteAllText($SetupStatus, $message, [Text.UTF8Encoding]::new($true)) }
    Write-Error $message -ErrorAction Continue
    exit 1
}
