#requires -Version 5.1
# R01 (#132): dong ChatServer.jar, ChatUser.jar, ChatAdmin.jar + lib/ + certs/ vao release/.
# Cau hinh nam ngoai JAR: release/config.properties (sua DB/host/port khong can build lai).
[CmdletBinding()]
param(
    [string]$OutDir = 'release',
    [switch]$SkipBuild,
    [string]$MavenCommand = 'mvn'
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$root = [IO.Path]::GetFullPath($root)
$OutDir = [IO.Path]::GetFullPath($(if([IO.Path]::IsPathRooted($OutDir)){$OutDir}else{Join-Path $root $OutDir}))
$rootPrefix = $root.TrimEnd([IO.Path]::DirectorySeparatorChar)+[IO.Path]::DirectorySeparatorChar
if(-not $OutDir.StartsWith($rootPrefix,[StringComparison]::OrdinalIgnoreCase)){throw 'Package output must stay inside the project, below its root.'}
Push-Location $root
try {
    if (-not $SkipBuild) {
        # JavaFX ban Windows (classifier win) bat ke may build la gi.
        $mvnArgs = @('--batch-mode', '--no-transfer-progress', '-Prelease', '-Djavafx.platform=win', 'clean', 'package')
        if (Get-Command $MavenCommand -ErrorAction SilentlyContinue) {
            & $MavenCommand @mvnArgs
        } else {
            Write-Host 'Khong thay mvn, build bang Docker maven:3.9-eclipse-temurin-21.'
            $m2 = Join-Path $HOME '.m2'
            & docker run --rm -v "${root}:/src" -v "${m2}:/root/.m2" -w /src maven:3.9-eclipse-temurin-21 mvn @mvnArgs
        }
        if ($LASTEXITCODE -ne 0) { throw 'Maven build failed.' }
    }
    $built = Join-Path $root 'target/release'
    New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
    foreach ($app in 'Server', 'User', 'Admin') {
        Copy-Item -LiteralPath (Join-Path $built "Chat$app-$($app.ToLower()).jar") -Destination (Join-Path $OutDir "Chat$app.jar") -Force
    }
    $lib = Join-Path $OutDir 'lib'
    $lib = [IO.Path]::GetFullPath($lib)
    if(-not $lib.StartsWith($OutDir.TrimEnd([IO.Path]::DirectorySeparatorChar)+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'Library replacement escaped package output.'}
    if (Test-Path -LiteralPath $lib) { Remove-Item -LiteralPath $lib -Recurse -Force }
    Copy-Item -LiteralPath (Join-Path $built 'lib') -Destination $lib -Recurse
    # Chung chi dev (scripts/gen-dev-certs.ps1). May chi chay client chi can client-truststore.p12.
    $certs = Join-Path $OutDir 'certs'
    New-Item -ItemType Directory -Force -Path $certs | Out-Null
    Copy-Item -Path 'certs/*.p12' -Destination $certs -Force
    if (-not (Test-Path -LiteralPath (Join-Path $OutDir 'config.properties'))) {
        Copy-Item -LiteralPath (Join-Path $root 'release/config.properties') -Destination $OutDir
    }
    foreach($app in 'server','user','admin'){Copy-Item -LiteralPath (Join-Path $root "release/run-$app.bat") -Destination $OutDir -Force}
    foreach($helper in 'run-server.ps1','server-secret-store.ps1'){Copy-Item -LiteralPath (Join-Path $root ('release/'+$helper)) -Destination $OutDir -Force}
    Write-Host "Da dong goi vao $((Resolve-Path $OutDir).Path): ChatServer.jar, ChatUser.jar, ChatAdmin.jar, lib/, certs/, config.properties"
} finally {
    Pop-Location
}
