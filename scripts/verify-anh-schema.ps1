param([string]$PostgresBin)
$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if (-not $PostgresBin) {
    foreach ($major in 16,17) {
        $candidate = "C:/Program Files/PostgreSQL/$major/bin"
        if (Test-Path -LiteralPath (Join-Path $candidate 'initdb.exe')) { $PostgresBin = $candidate; break }
    }
}
if (-not $PostgresBin) { throw 'PostgreSQL binaries not found. Pass -PostgresBin; PostgreSQL 16 is the project target.' }
$workRoot = [IO.Path]::GetFullPath((Join-Path $projectDir '../temp'))
$checkDir = Join-Path $workRoot ('anh-pg-check-' + [guid]::NewGuid().ToString('N'))
$dataDir = Join-Path $checkDir 'data'
New-Item -ItemType Directory -Force $checkDir | Out-Null
$passwordPath = Join-Path $checkDir 'password.tmp'
$temporaryPassword = [guid]::NewGuid().ToString('N')
[IO.File]::WriteAllText($passwordPath,$temporaryPassword,[Text.UTF8Encoding]::new($false))
$previousPassword = $env:PGPASSWORD
$env:PGPASSWORD = $temporaryPassword
$started = $false
$port = 58814
try {
    & (Join-Path $PostgresBin 'postgres.exe') --version
    & (Join-Path $PostgresBin 'initdb.exe') -D $dataDir -U anh_review --pwfile=$passwordPath --auth=scram-sha-256 --encoding=UTF8 --locale=C
    if ($LASTEXITCODE -ne 0) { throw 'Temporary cluster initialization failed.' }
    & (Join-Path $PostgresBin 'pg_ctl.exe') -D $dataDir -l (Join-Path $checkDir 'server.log') -o "-h 127.0.0.1 -p $port" -w start
    if ($LASTEXITCODE -ne 0) { throw 'Temporary cluster startup failed. Check whether port 58814 is available.' }
    $started = $true
    & (Join-Path $PostgresBin 'psql.exe') -X -h 127.0.0.1 -p $port -U anh_review -d postgres -v ON_ERROR_STOP=1 -f (Join-Path $projectDir 'docs/v1/schema-a-draft.sql') -f (Join-Path $projectDir 'docs/v1/schema-a-check.sql')
    if ($LASTEXITCODE -ne 0) { throw 'Schema verification failed.' }
    Write-Host "PASS: temporary PostgreSQL cluster at $checkDir; project databases were not used."
} finally {
    if ($started) {
        & (Join-Path $PostgresBin 'pg_ctl.exe') -D $dataDir -m fast -w stop
        if ($LASTEXITCODE -ne 0) { Write-Warning "Temporary cluster did not stop; inspect $dataDir" }
    }
    $env:PGPASSWORD = $previousPassword
    Remove-Item -LiteralPath $passwordPath -ErrorAction SilentlyContinue
}
