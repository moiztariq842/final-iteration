#requires -Version 5.1
[CmdletBinding()]
param(
    [string]$JdkHome = $env:JAVA_HOME,
    [string]$InnoCompiler,
    [string]$Dependencies,
    [string]$Output,
    [switch]$CompileOnly,
    [switch]$IncludeSource
)

$ErrorActionPreference = 'Stop'
if (-not $JdkHome) { throw 'Set JAVA_HOME or pass -JdkHome for a JDK 21 installation.' }
if (-not $Dependencies) { $Dependencies = Join-Path $PSScriptRoot 'build\downloads' }
if (-not $Output) { $Output = Join-Path $PSScriptRoot 'dist' }
$repo = Split-Path -Parent $PSScriptRoot
$iteration4 = Join-Path $repo 'iteration-4'
$work = Join-Path $PSScriptRoot ('build\' + [Guid]::NewGuid().ToString('N'))
$null = New-Item -ItemType Directory -Path $work -Force
$javac = Join-Path $JdkHome 'bin\javac.exe'
$java = Join-Path $JdkHome 'bin\java.exe'
$jar = Join-Path $JdkHome 'bin\jar.exe'

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$(Split-Path -Leaf $Program) failed (exit $LASTEXITCODE)." }
}

function Compile([string]$Source, [string]$Target, [int]$Release, [string]$ClassPath) {
    $classes = Join-Path $work $Target
    $null = New-Item -ItemType Directory -Path $classes
    $list = Join-Path $work "$Target.sources"
    $files = Get-ChildItem -LiteralPath $Source -Recurse -File -Filter '*.java' | Sort-Object FullName
    if (-not $files) { throw "No Java sources found in $Source." }
    [IO.File]::WriteAllLines($list, [string[]]($files | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }))
    $args = @('-encoding', 'UTF-8', '--release', "$Release", '-d', $classes)
    if ($ClassPath) { $args += @('-cp', $ClassPath) }
    Invoke-Checked $javac ($args + "@$list")
}

function Package([string]$Target, [string]$Destination, [string]$MainClass) {
    $args = @('--create', '--file', $Destination)
    if ($MainClass) { $args += @('--main-class', $MainClass) }
    Invoke-Checked $jar ($args + @('-C', (Join-Path $work $Target), '.'))
}

function Run-Tests([string]$Source, [string]$Target, [string]$ClassPath, [int]$Release) {
    Write-Host "Running $Target"
    Compile $Source $Target $Release "$ClassPath;$junit"
    $testClasses = Join-Path $work $Target
    Invoke-Checked $java @('-Djava.awt.headless=true', '-jar', $junit, 'execute',
        '--class-path', "$ClassPath;$testClasses", '--scan-class-path', $testClasses,
        '--exclude-classname', '.*MySQL.*DAOTest', '--details=summary', '--disable-banner')
}

function Expand-Payload([string]$Archive, [string]$Destination, [int]$StripComponents) {
    $null = New-Item -ItemType Directory -Path $Destination
    Invoke-Checked (Get-Command tar.exe -ErrorAction Stop).Source @('-xf', $Archive, '-C', $Destination,
        '--strip-components', "$StripComponents")
}

if (-not (Test-Path -LiteralPath $javac -PathType Leaf)) { throw 'Set JAVA_HOME or pass -JdkHome for a JDK 21 installation.' }
Invoke-Checked $javac @('-version')
$connector = Join-Path $iteration4 'persian-server\lib\mysql-connector-j-8.3.0.jar'
$junit = Join-Path $repo 'lib\junit-platform-console-standalone-1.10.2.jar'

foreach ($edition in @('Desktop', 'Client', 'Server')) {
    $null = New-Item -ItemType Directory -Path (Join-Path $work "$edition\lib") -Force
}

Write-Host 'Building the desktop app and the distributed contract, client, and server'
Compile (Join-Path $repo 'src\main\java') 'desktop-classes' 8 $connector
Compile (Join-Path $iteration4 'persian-contract\src\main\java') 'contract-classes' 17 ''
$contract = Join-Path $work 'contract-classes'
Compile (Join-Path $iteration4 'persian-server\src\main\java') 'server-classes' 17 "$contract;$connector"
Compile (Join-Path $iteration4 'persian-client\src\main\java') 'client-classes' 17 $contract

Package 'desktop-classes' (Join-Path $work 'Desktop\lib\persian-desktop.jar') 'edu.persianlearningapp.presentationlayer.App'
Package 'contract-classes' (Join-Path $work 'Client\lib\persian-contract.jar') ''
Package 'client-classes' (Join-Path $work 'Client\lib\persian-client.jar') 'edu.persianlearningapp.client.ClientMain'
Package 'server-classes' (Join-Path $work 'Server\lib\persian-server.jar') 'edu.persianlearningapp.server.ServerMain'
Copy-Item -LiteralPath (Join-Path $work 'Client\lib\persian-contract.jar') -Destination (Join-Path $work 'Server\lib')
foreach ($edition in @('Desktop', 'Server')) {
    Copy-Item -LiteralPath $connector -Destination (Join-Path $work "$edition\lib")
}
Copy-Item -LiteralPath (Join-Path $repo 'database\schema.sql') -Destination (Join-Path $work 'Desktop\schema.sql')
Copy-Item -LiteralPath (Join-Path $iteration4 'persian-server\database\schema.sql') -Destination (Join-Path $work 'Server\schema.sql')

$server = Join-Path $work 'server-classes'
$client = Join-Path $work 'client-classes'
Push-Location $repo
try {
    Run-Tests (Join-Path $repo 'src\test\java') 'desktop-tests' "$(Join-Path $work 'desktop-classes');$connector" 8
    Run-Tests (Join-Path $iteration4 'persian-server\src\test\java') 'server-tests' "$contract;$server;$connector" 17
    Run-Tests (Join-Path $iteration4 'persian-verification\src\test\java') 'rmi-tests' "$contract;$server;$client;$connector" 17
} finally {
    Pop-Location
}
Write-Host "Staged application artifacts in $work"
if ($CompileOnly) { return }

$manifest = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'dependencies.json') -Raw | ConvertFrom-Json
$releaseSources = @()
if ($IncludeSource) {
    $releaseSources = foreach ($source in $manifest.sourceArchives) {
        $file = Join-Path $Dependencies $source.file
        if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Download $($source.file) from $($source.url)." }
        if ((Get-FileHash -LiteralPath $file).Hash -ne $source.hash) { throw "Checksum mismatch for $($source.file)." }
        $file
    }
}
$payload = @{}
foreach ($dependency in $manifest.dependencies) {
    $file = Join-Path $Dependencies $dependency.file
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
        throw "Missing $($dependency.file). See $($dependency.url) and the build instructions."
    }
    if ((Get-FileHash -LiteralPath $file -Algorithm $dependency.algorithm).Hash -ne $dependency.hash) {
        throw "Checksum mismatch for $($dependency.file)."
    }
    $payload[$dependency.id] = (Resolve-Path -LiteralPath $file).Path
}
if (-not $InnoCompiler) {
    $InnoCompiler = (Get-Command ISCC.exe -ErrorAction SilentlyContinue).Source
    if (-not $InnoCompiler) {
        $candidates = @(
            (Join-Path $env:ProgramFiles 'Inno Setup 7\ISCC.exe'),
            (Join-Path $env:LOCALAPPDATA 'Programs\Inno Setup 7\ISCC.exe'),
            (Join-Path $PSScriptRoot 'build\tools\Inno\ISCC.exe')
        )
        $InnoCompiler = $candidates | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
    }
}
if (-not $InnoCompiler -or -not (Test-Path -LiteralPath $InnoCompiler -PathType Leaf)) {
    throw 'Pass -InnoCompiler with the full path to ISCC.exe.'
}

$jre = Join-Path $work 'jre'
$mysql = Join-Path $work 'mysql'
Expand-Payload $payload.jre $jre 1
Expand-Payload $payload.mysql $mysql 1
if (-not (Test-Path -LiteralPath (Join-Path $jre 'bin\javaw.exe')) -or
    -not (Test-Path -LiteralPath (Join-Path $mysql 'bin\mysqld.exe'))) {
    throw 'The extracted JRE or MySQL payload is incomplete.'
}

$release = Join-Path $work 'release'
$null = New-Item -ItemType Directory -Path $release
foreach ($edition in @('Desktop', 'Client', 'Server')) {
    Write-Host "Packaging $edition"
    Invoke-Checked $InnoCompiler @('/Qp', "/DEdition=$edition", "/DStageRoot=$work", "/DJreRoot=$jre",
        "/DMySqlRoot=$mysql", "/DVcRedist=$($payload.vc)", "/DReleaseRoot=$release",
        (Join-Path $PSScriptRoot 'Installer.iss'))
}

$null = New-Item -ItemType Directory -Path $Output -Force
$executables = Get-ChildItem -LiteralPath $release -File -Filter '*.exe' | Sort-Object Name
if ($executables.Count -ne 3) { throw 'Expected three setup executables.' }
$checksums = foreach ($file in $executables) {
    $hash = (Get-FileHash -LiteralPath $file.FullName).Hash.ToLowerInvariant()
    Move-Item -LiteralPath $file.FullName -Destination $Output -Force
    "$hash  $($file.Name)"
}
[IO.File]::WriteAllLines((Join-Path $Output 'SHA256SUMS.txt'), [string[]]$checksums)
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'README.md'), (Join-Path $PSScriptRoot 'THIRD-PARTY.md') -Destination $Output
if ($IncludeSource) {
    $sourceOutput = Join-Path $Output 'third-party-source'
    $null = New-Item -ItemType Directory -Path $sourceOutput -Force
    Copy-Item -LiteralPath $releaseSources -Destination $sourceOutput
}
Write-Host "Built the three offline installers in $Output"
