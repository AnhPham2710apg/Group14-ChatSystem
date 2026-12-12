param(
    [Parameter(Mandatory=$true)][ValidateSet('Fresh','Migrate')][string]$Mode,
    [switch]$Demo,
    [string]$Psql = 'psql'
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
if (-not $env:PGDATABASE -or -not $env:PGHOST -or -not $env:PGUSER) {
    throw 'Set PGDATABASE, PGHOST and PGUSER explicitly; never default to a database.'
}
if ($Demo -and $Mode -ne 'Fresh') { throw '-Demo is for a fresh demo database only.' }
# The checkout uses scripts/ and the extracted bundle uses script/.
$checks = foreach ($name in 'v2-schema-check.sql', 'release-migration-check.sql') {
    $path = Join-Path $PSScriptRoot "checks/$name"
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        throw "Missing V2 schema check: $path"
    }
    $path
}
$connection = @('-X', '-w', '-v', 'ON_ERROR_STOP=1')
. (Join-Path $PSScriptRoot 'psql-native.ps1')
function Invoke-PsqlFile([string]$path) {
    Invoke-CheckedPsql -Psql $Psql -Arguments ($connection + @('-f',$path)) -FailureMessage "PostgreSQL script failed: $path"
}
function Invoke-PsqlScalar([string]$query) {
    $result = Invoke-CheckedPsql -Psql $Psql -Arguments ($connection + @('-At','-c',$query)) -FailureMessage 'PostgreSQL preflight failed.'
    return [string]($result | Select-Object -Last 1)
}
$major = Invoke-PsqlScalar "SELECT current_setting('server_version_num')::int / 10000"
if ($major -ne '16') { throw "PostgreSQL 16 server required; found $major" }
if ($Mode -eq 'Fresh') {
    $relations = Invoke-PsqlScalar "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND c.relkind IN ('r','p','v','m','S','f')"
    if ($relations -ne '0') { throw 'Fresh requires an empty public schema; no DROP or reset is performed.' }
    Invoke-PsqlFile (Join-Path $root 'script/01_create_database_postgres.sql')
    if ($Demo) { Invoke-PsqlFile (Join-Path $root 'script/02_dummy_data_postgres.sql') }
}
$migrations = @(Get-ChildItem -LiteralPath (Join-Path $root 'script/v2-migrations') -File -Filter '*.sql' | Sort-Object Name)
if ($migrations.Count -eq 0) { throw 'No V2 migrations found.' }
foreach ($migration in $migrations) { Invoke-PsqlFile $migration.FullName }
foreach ($check in $checks) { Invoke-PsqlFile $check }
Write-Output "PASS: $Mode V2 migration and structural checks on PostgreSQL 16."
