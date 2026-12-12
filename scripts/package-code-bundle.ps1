#requires -Version 5.1
[CmdletBinding()]
param(
    [string]$OutDir = 'C:/Users/Minh/Desktop/chatServer-bundle',
    [switch]$SkipBuild
)
$ErrorActionPreference = 'Stop'

function Invoke-Git {
    & git @args
    if ($LASTEXITCODE -ne 0) { throw "git $($args[0]) failed." }
}

# Run from the checkout to package. This also allows rehearsing against an older commit.
$root = [IO.Path]::GetFullPath((Invoke-Git rev-parse --show-toplevel))
$rootPrefix = $root + [IO.Path]::DirectorySeparatorChar
$OutDir = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutDir)
$comparison = [StringComparison]::OrdinalIgnoreCase

function Assert-OutputDirectory {
    $destination = $OutDir.TrimEnd('\', '/')
    if ($destination.Equals($root, $comparison) -or $destination.StartsWith($rootPrefix, $comparison)) {
        throw 'OutDir must be outside the repository.'
    }
    for ($directory = [IO.DirectoryInfo]::new($OutDir); $null -ne $directory; $directory = $directory.Parent) {
        $item = Get-Item -LiteralPath $directory.FullName -Force -ErrorAction SilentlyContinue
        if ($item -and ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw "OutDir cannot use a reparse point: $($directory.FullName)"
        }
        if ($item -and -not $item.PSIsContainer) {
            throw "OutDir requires a directory: $($directory.FullName)"
        }
    }
    if ((Test-Path -LiteralPath $OutDir) -and (Get-ChildItem -LiteralPath $OutDir -Force | Select-Object -First 1)) {
        throw "OutDir is not empty: $OutDir"
    }
}

Assert-OutputDirectory
Push-Location -LiteralPath $root
$scratch = $null
$tempRoot = [IO.Path]::GetFullPath([IO.Path]::GetTempPath())
try {
    $sha = Invoke-Git rev-parse HEAD
    $candidates = 'pom.xml', 'src', 'scripts', 'script', 'README.md', 'config.properties', 'release', 'certs', 'lib', '.gitignore', '.mvn', 'mvnw', 'mvnw.cmd', 'docker-compose.yml'
    $sourcePaths = @(Invoke-Git ls-tree --name-only $sha -- @candidates)
    $dirty = @(Invoke-Git status --porcelain --untracked-files=all -- @candidates)
    if ($dirty.Count) { throw "Commit or revert changes in bundle source paths first: $($dirty -join ', ')" }
    $specialEntries = @(Invoke-Git ls-tree -r $sha -- @sourcePaths | Where-Object { $_ -match '^(120000|160000) ' })
    if ($specialEntries.Count) { throw 'Bundle sources cannot include symlinks or submodules.' }

    $scratch = [IO.Directory]::CreateDirectory((Join-Path $tempRoot "chat-code-$([guid]::NewGuid())")).FullName
    $bundle = Join-Path $scratch 'bundle'
    $source = Join-Path $bundle 'src'
    [IO.Directory]::CreateDirectory($source) | Out-Null
    $sourceZip = Join-Path $scratch 'source.zip'
    Invoke-Git archive --format=zip "--output=$sourceZip" $sha -- @sourcePaths
    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::ExtractToDirectory($sourceZip, $source)

    $release = Join-Path $bundle 'release'
    $releaseStage = Join-Path $source '.bundle-release'
    $target = Join-Path $source 'target'
    if ($SkipBuild) {
        $staging = Join-Path $root 'target/release'
        if (-not (Test-Path -LiteralPath $staging -PathType Container)) {
            throw 'SkipBuild requires target/release from a release build of the selected commit.'
        }
        [IO.Directory]::CreateDirectory($target) | Out-Null
        Copy-Item -LiteralPath $staging -Destination (Join-Path $target 'release') -Recurse
    }
    & (Join-Path $source 'scripts/package-release.ps1') -OutDir $releaseStage -SkipBuild:$SkipBuild
    Move-Item -LiteralPath $releaseStage -Destination $release
    if ((Split-Path $target -Parent) -ne $source) { throw 'Unexpected Maven target path.' }
    Remove-Item -LiteralPath $target -Recurse -Force

    $database = Join-Path $bundle 'script'
    Copy-Item -LiteralPath (Join-Path $source 'script') -Destination $database -Recurse
    foreach ($helper in 'v2-db.ps1', 'psql-native.ps1') {
        Copy-Item -LiteralPath (Join-Path $source "scripts/$helper") -Destination $database
    }
    $checks = [IO.Directory]::CreateDirectory((Join-Path $database 'checks')).FullName
    foreach ($check in 'v2-schema-check.sql', 'release-migration-check.sql') {
        Copy-Item -LiteralPath (Join-Path $source "scripts/checks/$check") -Destination $checks
    }

    @"
# Chat System V2 (Windows, Java 21, PostgreSQL 16)

Source commit: $sha

This ZIP contains build and runtime files. For the documentation and AI logs
linked from src/README.md, open the repository at the same revision:
https://github.com/AnhPham2710apg/Group14-ChatSystem/tree/$sha
Group members need access to the private repository.

## Database

Create an empty PostgreSQL 16 database. Set PGHOST, PGUSER and PGDATABASE,
and configure pgpass for psql. From the extracted bundle directory, run:

    powershell -NoProfile -ExecutionPolicy Bypass -File script/v2-db.ps1 -Mode Fresh

The helper applies script/01_create_database_postgres.sql, then migrations
001 through 007 in filename order, and checks the schema. Add -Demo to load
script/02_dummy_data_postgres.sql after 01 and before the migrations.
For a local Admin demo, choose -Demo on the first Fresh run, then use
username admin and the demo password documented on line 2 of that SQL file.
Fresh without -Demo creates no demo accounts. For an existing compatible
V1 database, back up first and use -Mode Migrate without -Demo.

## Start the applications

In release/config.properties, set db.url, db.user and db.password.
For optional mail and AI, run src/scripts/configure-live-services.ps1
on the server machine before launching run-server.bat. Launch the server first, then either client:

    cd release
    .\run-server.bat
    .\run-user.bat
    .\run-admin.bat

The two PKCS#12 files in release/certs and src/certs are repository dev TLS
stores generated by src/scripts/gen-dev-certs.ps1 for local demos.

## Verify the source build

    cd src
    mvn --batch-mode --no-transfer-progress clean verify
"@ | Set-Content -LiteralPath (Join-Path $bundle 'README-RUN.md') -Encoding UTF8

    # Pin the checked-in demo stores so a replacement private store cannot slip into a bundle.
    $devStores = @{
        'client-truststore.p12' = '8BF94386DA5D1D57E2ED9B2F4C1A77C75717D322A6E173C1D4D0AE5515511BCB'
        'server-keystore.p12' = '8B739A5BD766ABF626CA4BE7182F72B4288C76E90A16C78892FD02A2E607939C'
    }
    $manifest = foreach ($file in (Get-ChildItem -LiteralPath $bundle -File -Recurse -Force | Sort-Object FullName)) {
        $relative = $file.FullName.Substring($bundle.Length + 1).Replace('\', '/')
        $hash = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash
        if ($file.Name -match '(^\.env|\.(p12|jks|pfx|key|pem|dpapi)$|^server-secrets(?:\..*)?\.json$)') {
            if ($relative -notmatch '^(src|release)/certs/[^/]+$' -or $hash -ne $devStores[$file.Name]) {
                throw "Unexpected credential file: $relative"
            }
        }
        '{0}  {1}' -f $hash.ToLowerInvariant(), $relative
    }
    # LF so that sha256sum -c also accepts the manifest outside Windows.
    [IO.File]::WriteAllText((Join-Path $bundle 'SHA256SUMS.txt'), (($manifest -join "`n") + "`n"))
    $zipName = "ChatSystem-V2-code-$($sha.Substring(0, 7)).zip"
    $stagedZip = Join-Path $scratch $zipName
    $archive = [IO.Compression.ZipFile]::Open($stagedZip, [IO.Compression.ZipArchiveMode]::Create)
    try {
        foreach ($file in (Get-ChildItem -LiteralPath $bundle -File -Recurse -Force | Sort-Object FullName)) {
            $entry = $file.FullName.Substring($bundle.Length + 1).Replace('\', '/')
            [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $file.FullName, $entry) | Out-Null
        }
    } finally {
        $archive.Dispose()
    }

    Assert-OutputDirectory
    [IO.Directory]::CreateDirectory($OutDir) | Out-Null
    $zip = Join-Path $OutDir $zipName
    [IO.File]::Move($stagedZip, $zip)
    Write-Output "SHA-256: $((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash)  $zip"
} finally {
    Pop-Location
    if ($scratch -and (Split-Path $scratch -Parent) -eq $tempRoot.TrimEnd('\', '/')) {
        Remove-Item -LiteralPath $scratch -Recurse -Force
    }
}
