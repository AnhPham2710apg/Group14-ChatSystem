[CmdletBinding()]
param(
    [ValidatePattern('^[a-z][a-z0-9_]{0,35}$')][string]$DatabasePrefix,
    [string]$EvidenceDir,
    [string]$Psql = 'psql',
    [string]$PgDump = 'pg_dump',
    [string]$PgRestore = 'pg_restore'
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
. (Join-Path $PSScriptRoot 'psql-native.ps1')
if (-not $env:PGHOST -or -not $env:PGUSER -or -not $env:PGDATABASE) {
    throw 'Set PGHOST, PGUSER and PGDATABASE for a disposable PostgreSQL 16 test cluster.'
}
foreach ($toolPath in @($PgDump, $PgRestore)) {
    $clientVersion = & $toolPath --version
    if ($LASTEXITCODE -ne 0 -or ($clientVersion -join ' ') -notmatch '\(PostgreSQL\)\s+16(?:\.|\s|$)') {
        throw "R03 requires PostgreSQL 16 backup and restore tools. $toolPath reported: $clientVersion"
    }
    Write-Output $clientVersion
}
if (-not $DatabasePrefix) { $DatabasePrefix = 'r03_' + [guid]::NewGuid().ToString('N').Substring(0,12) }
if (-not $EvidenceDir) { $EvidenceDir = Join-Path $root "target/$DatabasePrefix" }
$backupDir = New-Item -ItemType Directory -Path $EvidenceDir -Force
$backup = Join-Path $backupDir.FullName "v1-$DatabasePrefix.dump"
if (Test-Path -LiteralPath $backup) { throw "Backup already exists: $backup" }
$fresh = $DatabasePrefix + '_fresh'
$empty = $DatabasePrefix + '_empty'
$upgrade = $DatabasePrefix + '_upgrade'
$restore = $DatabasePrefix + '_restore'
$maintenanceDatabase = $env:PGDATABASE
$runner = Join-Path $PSScriptRoot 'v2-db.ps1'

function Invoke-Psql {
    Invoke-CheckedPsql -Psql $Psql -Arguments (@('-X','-w','-v','ON_ERROR_STOP=1')+$args) -FailureMessage 'R03 psql failed.'
}

function Assert-Equal($Actual, $Expected, [string]$Failure) {
    if ($Actual -ne $Expected) { throw $Failure }
}

function Read-V1Data {
    Invoke-Psql -At -c @'
SELECT concat_ws('|',
 (SELECT md5(string_agg((to_jsonb(u)-'auth_version')::text, ',' ORDER BY user_id)) FROM public.users u),
 (SELECT md5(string_agg((to_jsonb(m)-'client_message_id'-'sender_device_id')::text, ',' ORDER BY message_id)) FROM public.messages m),
 (SELECT md5(string_agg(to_jsonb(g)::text, ',' ORDER BY group_id)) FROM public.chat_groups g),
 (SELECT md5(string_agg(to_jsonb(p)::text, ',' ORDER BY conversation_id,user_id)) FROM public.conversation_participants p));
'@
}

function Read-MigrationLedger {
    Invoke-Psql -At -c "SELECT string_agg(to_jsonb(m)::text, ',' ORDER BY version) FROM public.v2_schema_migrations m"
}

function Test-ReleaseSchema {
    Invoke-Psql -f (Join-Path $PSScriptRoot 'checks/v2-demo-check.sql')
    Invoke-Psql -f (Join-Path $PSScriptRoot 'checks/group-key-schema-check.sql')
    Invoke-Psql -f (Join-Path $PSScriptRoot 'checks/r03-release-check.sql')
}

try {
    Assert-Equal (Invoke-Psql -At -c "SELECT current_setting('server_version_num')::int / 10000") '16' 'R03 requires PostgreSQL 16.'
    foreach ($name in @($fresh,$empty,$upgrade,$restore)) {
        Invoke-Psql -c "CREATE DATABASE $name"
    }
    $env:PGDATABASE = $empty
    & $runner -Mode Fresh -Psql $Psql
    Assert-Equal (Invoke-Psql -At -c @'
SELECT ((SELECT count(*) FROM public.v2_schema_migrations WHERE (version,name) IN
         ((1,'auth_version'),(2,'message_client_id'),(3,'group_key_epochs'))) = 3
    AND to_regclass('public.group_key_envelopes') IS NOT NULL
    AND NOT EXISTS (SELECT FROM public.users)
    AND NOT EXISTS (SELECT FROM public.messages));
'@) 't' 'The clean installation did not apply the release migrations or created demo data.'
    Write-Output 'PASS R03 fresh install without demo data.'

    $env:PGDATABASE = $fresh
    & $runner -Mode Fresh -Demo -Psql $Psql
    Test-ReleaseSchema
    $freshLedger = Read-MigrationLedger
    & $runner -Mode Migrate -Psql $Psql
    Assert-Equal (Read-MigrationLedger) $freshLedger 'Rerunning the fresh installation altered the migration ledger.'
    $refused = $false
    try { & $runner -Mode Fresh -Demo -Psql $Psql }
    catch {
        if ($_.Exception.Message -notmatch 'Fresh requires an empty') { throw }
        $refused = $true
    }
    if (-not $refused) { throw 'Fresh accepted a database with existing data.' }
    Write-Output 'PASS R03 fresh install, demo, rerun and populated database refusal.'

    $env:PGDATABASE = $upgrade
    Invoke-Psql -f (Join-Path $root 'script/01_create_database_postgres.sql')
    Invoke-Psql -f (Join-Path $root 'script/02_dummy_data_postgres.sql')
    Invoke-Psql -f (Join-Path $PSScriptRoot 'checks/v1-schema-check.sql')
    $before = Read-V1Data
    & $PgDump --no-password --format=custom --file $backup $upgrade
    if ($LASTEXITCODE -ne 0) { throw 'V1 backup failed.' }
    & $PgRestore --no-password --exit-on-error --single-transaction --dbname $restore $backup
    if ($LASTEXITCODE -ne 0) { throw 'Restoring the V1 backup failed.' }
    $env:PGDATABASE = $restore
    Assert-Equal (Read-V1Data) $before 'The V1 backup did not restore matching user, message, group and participant data.'
    Write-Output 'PASS R03 V1 backup and restore.'

    $env:PGDATABASE = $upgrade
    Invoke-Psql -f (Join-Path $root 'script/v2-migrations/001_auth_version.sql')
    Invoke-Psql -f (Join-Path $root 'script/v2-migrations/002_message_client_id.sql')
    $beforeFailure = Read-MigrationLedger
    # Only this generated database contains the deliberately conflicting table.
    Invoke-Psql -c 'CREATE TABLE public.group_key_envelopes (r03_test_marker integer)'
    $failed = $false
    try { & $runner -Mode Migrate -Psql $Psql }
    catch {
        if ($_.Exception.Message -notmatch '003_group_key_epochs[.]sql') { throw }
        $failed = $true
    }
    if (-not $failed) { throw 'The migration with a deliberately conflicting table should fail.' }
    Assert-Equal (Read-MigrationLedger) $beforeFailure 'A failed migration changed committed ledger entries.'
    Assert-Equal (Read-V1Data) $before 'A failed migration changed V1 data.'
    Assert-Equal (Invoke-Psql -At -c @'
SELECT (to_regclass('public.key_devices') IS NULL
    AND to_regclass('public.group_key_epochs') IS NULL
    AND to_regclass('public.group_epoch_members') IS NULL
    AND EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
        AND table_name='group_key_envelopes' AND column_name='r03_test_marker'));
'@) 't' 'The failed migration left partial DDL or removed the existing test fixture.'
    Invoke-Psql -c 'DROP TABLE public.group_key_envelopes'
    & $runner -Mode Migrate -Psql $Psql
    $upgradeLedger = Read-MigrationLedger
    & $runner -Mode Migrate -Psql $Psql
    Assert-Equal (Read-MigrationLedger) $upgradeLedger 'Rerunning the upgrade altered the migration ledger.'
    Assert-Equal (Read-V1Data) $before 'The completed upgrade changed stored V1 data.'
    Assert-Equal (Invoke-Psql -At -c 'SELECT NOT EXISTS (SELECT 1 FROM public.messages WHERE sender_device_id IS NOT NULL)') 't' 'The upgrade assigned a sender device to a V1 message.'
    Test-ReleaseSchema
    Write-Output "PASS R03 migration rollback, retry and V1 data preservation. Backup: $backup"
} finally {
    $env:PGDATABASE = $maintenanceDatabase
}
