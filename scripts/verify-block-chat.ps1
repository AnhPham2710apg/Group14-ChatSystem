param(
    [Parameter(Mandatory=$true)][string]$PostgresBin,
    [string]$ChatRef
)
$ErrorActionPreference='Stop'
$projectDir=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if(-not $ChatRef){$ChatRef=(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'checks/chat-integration-ref.txt') -Raw).Trim()}
if($ChatRef -notmatch '^[0-9a-f]{40}$'){throw 'ChatRef must be an exact commit SHA.'}
& git cat-file -e ($ChatRef+'^{commit}') 2>$null
if($LASTEXITCODE -ne 0){& git fetch --no-tags origin $ChatRef;if($LASTEXITCODE -ne 0){throw 'Pinned chat commit unavailable.'}}
$sources=Join-Path $projectDir ('target/block-chat-source-'+[guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $sources -Force | Out-Null
$files=@(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'checks/chat-integration-files.txt'))
$archive=Join-Path $sources 'source.tar'
& git archive --format=tar ('--output='+$archive) $ChatRef @files
if($LASTEXITCODE -ne 0){throw 'Cannot archive pinned chat sources.'}
& tar -xf $archive -C $sources
if($LASTEXITCODE -ne 0){throw 'Cannot extract pinned chat sources.'}
Write-Output "TEST ONLY chat dependency $ChatRef, exported under $sources; tracked source takes precedence; export supplies only missing files."
& (Join-Path $PSScriptRoot 'verify-jdbc.ps1') -PostgresBin $PostgresBin -Check BlockChat -ChatSource $sources
