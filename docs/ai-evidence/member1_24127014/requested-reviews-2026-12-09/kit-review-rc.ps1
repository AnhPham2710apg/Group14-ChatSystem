#requires -Version 5.1
[CmdletBinding()]
param([string]$PostgresBin,[switch]$Run)
$ErrorActionPreference='Stop'
$folder=(Resolve-Path -LiteralPath $PSScriptRoot).Path
$manifest=Get-Content -LiteralPath (Join-Path $folder 'manifest.json') -Raw|ConvertFrom-Json
if($manifest.files.Count -ne 4){throw 'Expected source archive and three role ZIPs'}
foreach($f in $manifest.files){
 if([IO.Path]::GetFileName($f.file) -ne $f.file){throw 'Manifest path must be a local filename'}
 $file=Join-Path $folder $f.file
 if((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $f.sha256){throw "SHA256 differs: $($f.file)"}
 Write-Output ('PASS SHA256 '+$f.file)
}
if(-not $Run){Write-Output 'Integrity only. Use -Run -PostgresBin <PG16/bin> for independent full RC; requires JAVA_HOME=JDK21 and Windows desktop.';return}
if(-not $PostgresBin -or -not $env:JAVA_HOME){throw 'Set JAVA_HOME to JDK21 and pass -PostgresBin for PostgreSQL16 binaries'}
$tools=@('postgres.exe','initdb.exe','pg_ctl.exe','psql.exe','pg_dump.exe','pg_restore.exe')
foreach($name in $tools){if(-not(Test-Path -LiteralPath (Join-Path $PostgresBin $name) -PathType Leaf)){throw "Missing PostgreSQL16 tool $name"}}
Add-Type -AssemblyName System.IO.Compression.FileSystem
$work=Join-Path $folder ('run-'+[guid]::NewGuid().ToString('N'))
[IO.Compression.ZipFile]::ExtractToDirectory((Join-Path $folder 'source-848f421.zip'),$work)
$source=Join-Path $work 'source'
if(-not(Test-Path -LiteralPath (Join-Path $source 'scripts/psql-native.ps1'))){throw 'Native psql helper missing'}
Write-Output "Source ref: $($manifest.sourceRef)"
Write-Output "Review workspace: $source"
& (Join-Path $source 'scripts/verify-full-rc.ps1') -PostgresBin $PostgresBin -UserZip (Join-Path $folder 'User [RC].zip') -ServerZip (Join-Path $folder 'Server [RC].zip') -AdminZip (Join-Path $folder 'Admin [RC].zip') -RuntimeRef $manifest.sourceRef
Write-Output 'Full RC runner returned successfully. Record reviewer/head/hashes/evidence and limits before acceptance; this script does not approve or close GitHub tasks.'