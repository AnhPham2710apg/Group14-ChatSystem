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
$OutDir = [IO.Path]::GetFullPath($(if([IO.Path]::IsPathRooted($OutDir)){$OutDir}else{Join-Path $root $OutDir})).TrimEnd([IO.Path]::DirectorySeparatorChar)
$rootPrefix = $root.TrimEnd([IO.Path]::DirectorySeparatorChar)+[IO.Path]::DirectorySeparatorChar
if(-not $OutDir.StartsWith($rootPrefix,[StringComparison]::OrdinalIgnoreCase)){throw 'Package output must stay inside the project, below its root.'}
# Reject staging itself, its children and its ancestors before Maven or any write.
# Otherwise lib replacement can remove the source tree used by Copy-Item.
$built = [IO.Path]::GetFullPath((Join-Path $root 'target/release')).TrimEnd([IO.Path]::DirectorySeparatorChar)
$builtPrefix = $built + [IO.Path]::DirectorySeparatorChar
$outputPrefix = $OutDir + [IO.Path]::DirectorySeparatorChar
if ($OutDir.Equals($built, [StringComparison]::OrdinalIgnoreCase) -or
    $OutDir.StartsWith($builtPrefix, [StringComparison]::OrdinalIgnoreCase) -or
    $built.StartsWith($outputPrefix, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Package output must not overlap build staging.'
}
# Maven clean deletes all of target/, so a build must not write output there:
# an existing config.properties in e.g. target/release-sibling would be lost.
$target = [IO.Path]::GetFullPath((Join-Path $root 'target')).TrimEnd([IO.Path]::DirectorySeparatorChar)
if (-not $SkipBuild -and $OutDir.StartsWith($target + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Package output must not be inside target/ when building (Maven clean deletes it).'
}
$lib = Join-Path $OutDir 'lib'
$certs = Join-Path $OutDir 'certs'
foreach ($directory in $lib, $certs) {
    while ($directory.StartsWith($rootPrefix, [StringComparison]::OrdinalIgnoreCase)) {
        $item = Get-Item -LiteralPath $directory -Force -ErrorAction SilentlyContinue
        if ($item -and ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Package output cannot use reparse points: $directory"
        }
        $directory = Split-Path $directory -Parent
    }
}
# Chi hai store dev duoc vao goi. Khong tu xoa store la cua nguoi dung trong OutDir cu.
$allowedCerts = @('client-truststore.p12', 'server-keystore.p12')
function Assert-CertInventory([string]$dir, [switch]$Exact) {
    $items = @(Get-ChildItem -LiteralPath $dir -Force -ErrorAction SilentlyContinue)
    $links = @($items | Where-Object { $_.Attributes -band [IO.FileAttributes]::ReparsePoint } | ForEach-Object Name)
    if ($links.Count) { throw "certs/ trong goi khong duoc chua link: $($links -join ', ')." }
    $names = @($items | ForEach-Object Name)
    $extra = @($names | Where-Object { $allowedCerts -notcontains $_ })
    if ($extra.Count) { throw "certs/ trong goi co file ngoai allowlist: $($extra -join ', '). Chon -OutDir khac hoac tu don $dir." }
    if ($Exact -and @($allowedCerts | Where-Object { $names -notcontains $_ }).Count) { throw "certs/ trong goi thieu store: $dir" }
}
Assert-CertInventory $certs
Push-Location -LiteralPath $root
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
    New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
    foreach ($app in 'Server', 'User', 'Admin') {
        Copy-Item -LiteralPath (Join-Path $built "Chat$app-$($app.ToLower()).jar") -Destination (Join-Path $OutDir "Chat$app.jar") -Force
    }
    if (Test-Path -LiteralPath $lib) { Remove-Item -LiteralPath $lib -Recurse -Force }
    Copy-Item -LiteralPath (Join-Path $built 'lib') -Destination $lib -Recurse
    # Chung chi dev (scripts/gen-dev-certs.ps1). May chi chay client chi can client-truststore.p12.
    New-Item -ItemType Directory -Force -Path $certs | Out-Null
    foreach ($certificate in $allowedCerts) {
        Copy-Item -LiteralPath (Join-Path $root "certs/$certificate") -Destination $certs -Force
    }
    Assert-CertInventory $certs -Exact
    if (-not (Test-Path -LiteralPath (Join-Path $OutDir 'config.properties'))) {
        Copy-Item -LiteralPath (Join-Path $root 'release/config.properties') -Destination $OutDir
    }
    $templates = Join-Path $root 'release'
    if (-not $OutDir.Equals($templates, [StringComparison]::OrdinalIgnoreCase)) {
        foreach ($file in 'run-server.bat','run-user.bat','run-admin.bat','run-server.ps1','server-secret-store.ps1') {
            Copy-Item -LiteralPath (Join-Path $templates $file) -Destination $OutDir -Force
        }
    }
    Write-Host "Da dong goi vao $((Resolve-Path -LiteralPath $OutDir).Path): ChatServer.jar, ChatUser.jar, ChatAdmin.jar, lib/, certs/, config.properties"
} finally {
    Pop-Location
}
