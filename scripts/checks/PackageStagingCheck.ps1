#requires -Version 5.1
$ErrorActionPreference = 'Stop'
$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$fixture = Join-Path $root ('target/package-staging-[RC]-' + [guid]::NewGuid().ToString('N'))
$null = [IO.Directory]::CreateDirectory((Join-Path $fixture 'scripts'))
$runner = Join-Path $fixture 'scripts/package-release.ps1'
Copy-Item -LiteralPath (Join-Path $root 'scripts/package-release.ps1') -Destination $runner
$utf8 = [Text.UTF8Encoding]::new($false)
$inputs = @(
    'target/release/ChatServer-server.jar', 'target/release/ChatUser-user.jar',
    'target/release/ChatAdmin-admin.jar', 'target/release/lib/synthetic-dependency.jar',
    'certs/client-truststore.p12', 'certs/server-keystore.p12',
    'release/config.properties', 'release/run-server.bat', 'release/run-user.bat',
    'release/run-admin.bat', 'release/run-server.ps1', 'release/server-secret-store.ps1'
)
foreach ($name in $inputs) {
    $file = Join-Path $fixture $name
    $null = [IO.Directory]::CreateDirectory((Split-Path $file -Parent))
    [IO.File]::WriteAllText($file, 'Synthetic package input: ' + $name, $utf8)
}
function Snapshot {
    return (@(Get-ChildItem -LiteralPath $fixture -Recurse -Force | Sort-Object FullName | ForEach-Object {
        $relative = $_.FullName.Substring($fixture.Length)
        if ($_.PSIsContainer) { 'DIR ' + $relative }
        else { $relative + ' ' + (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash }
    }) -join "`n")
}
$before = Snapshot
$inputHashes = @{}
foreach ($name in $inputs) { $inputHashes[$name] = (Get-FileHash -LiteralPath (Join-Path $fixture $name)).Hash }
$checks = 0
function Check([bool]$Condition, [string]$Message) {
    if (-not $Condition) { throw $Message }
    $script:checks++
}
function Test-PackageForbiddenMaven { throw 'Maven must never run before rejecting overlapping output.' }
$badOutputs = @('target/release', 'target/release/nested', 'target', 'target/release/../release')
if ([Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT) { $badOutputs += 'TARGET/RELEASE' }
foreach ($output in $badOutputs) {
    $rejected = $false
    try { & $runner -OutDir $output -MavenCommand Test-PackageForbiddenMaven | Out-Null }
    catch {
        if ($_.Exception.Message -ne 'Package output must not overlap build staging.') { throw }
        $rejected = $true
    }
    Check $rejected ('Accepted staging overlap: ' + $output)
    Check ((Snapshot) -eq $before) ('Rejected output mutated source/staging: ' + $output)
}
# A build would run Maven clean, which deletes target/: reject output there before Maven.
$sibling = Join-Path $fixture 'target/release-sibling [RC]'
$null = [IO.Directory]::CreateDirectory($sibling)
$keptConfig = Join-Path $sibling 'config.properties'
[IO.File]::WriteAllText($keptConfig, 'db.password=keep-me', $utf8)
$keptHash = (Get-FileHash -LiteralPath $keptConfig).Hash
$rejected = $false
try { & $runner -OutDir $sibling -MavenCommand Test-PackageForbiddenMaven | Out-Null }
catch {
    if ($_.Exception.Message -ne 'Package output must not be inside target/ when building (Maven clean deletes it).') { throw }
    $rejected = $true
}
Check $rejected 'Accepted build output inside target/'
Check ((Get-FileHash -LiteralPath $keptConfig).Hash -eq $keptHash) 'Existing config.properties under target/ changed'
Remove-Item -LiteralPath $sibling -Recurse -Force
$before = Snapshot
# Positive controls must pass the real package script, including paths with [RC].
# All files are synthetic; no application, database, service or native tool runs.
foreach ($relative in @('dist/package [RC]', 'target/release-sibling [RC]', 'release')) {
    $output = [IO.Path]::GetFullPath((Join-Path $fixture $relative))
    $prefix = [IO.Path]::GetFullPath($fixture).TrimEnd([IO.Path]::DirectorySeparatorChar) + [IO.Path]::DirectorySeparatorChar
    if (-not $output.StartsWith($prefix, [StringComparison]::OrdinalIgnoreCase)) { throw 'Fixture output escaped fixture root.' }
    if ($relative -eq 'release') {
        & $runner -SkipBuild | Out-Null
    } else {
        & $runner -OutDir $output -SkipBuild | Out-Null
    }
    $expected = @{
        'ChatServer.jar' = 'target/release/ChatServer-server.jar'
        'ChatUser.jar' = 'target/release/ChatUser-user.jar'
        'ChatAdmin.jar' = 'target/release/ChatAdmin-admin.jar'
        'lib/synthetic-dependency.jar' = 'target/release/lib/synthetic-dependency.jar'
        'certs/client-truststore.p12' = 'certs/client-truststore.p12'
        'certs/server-keystore.p12' = 'certs/server-keystore.p12'
        'config.properties' = 'release/config.properties'
        'run-server.bat' = 'release/run-server.bat'
        'run-user.bat' = 'release/run-user.bat'
        'run-admin.bat' = 'release/run-admin.bat'
        'run-server.ps1' = 'release/run-server.ps1'
        'server-secret-store.ps1' = 'release/server-secret-store.ps1'
    }
    foreach ($item in $expected.GetEnumerator()) {
        $file = Join-Path $output $item.Key
        Check (Test-Path -LiteralPath $file -PathType Leaf) ('Missing package output: ' + $item.Key)
        Check ((Get-FileHash -LiteralPath $file).Hash -eq $inputHashes[$item.Value]) ('Package output differs: ' + $item.Key)
    }
}
foreach ($name in $inputs) {
    Check ((Get-FileHash -LiteralPath (Join-Path $fixture $name)).Hash -eq $inputHashes[$name]) ('Source input changed: ' + $name)
}
Write-Output "PASS PackageStagingCheck: $checks checks (overlap rejected before Maven/write; literal positive and sibling controls; synthetic files only)"
