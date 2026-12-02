param(
    [Parameter(Mandatory = $true)][string]$PostgresBin,
    [ValidateSet('JdbcFoundation', 'Registration', 'Authentication', 'Conversation', 'Message', 'R03')][string]$Check = 'JdbcFoundation',
    [string]$BCryptJar
)
$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$version = (& (Join-Path $PostgresBin 'postgres.exe') --version | Out-String).Trim()
if ($version -notmatch 'PostgreSQL\) 16\.') { throw 'PostgreSQL server 16 is required.' }
$compiler = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac.exe' } else { (Get-Command javac).Source }
$runtime = Join-Path (Split-Path $compiler) 'java.exe'
if ((& $compiler -version 2>&1 | Out-String) -notmatch 'javac 21(?:\.|\s)') { throw 'JDK 21 is required.' }
$driver = Join-Path $projectDir 'lib/postgresql-42.7.2.jar'
if (-not (Test-Path -LiteralPath $driver)) { throw 'Missing PostgreSQL JDBC driver in lib/.' }
$classPath = $driver
if ($Check -notin @('JdbcFoundation', 'R03')) {
    if (-not $BCryptJar) {
        $BCryptJar = Join-Path $env:USERPROFILE '.m2/repository/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar'
    }
    if (-not (Test-Path -LiteralPath $BCryptJar)) { throw 'Run Maven first or supply -BCryptJar for jbcrypt 0.4.' }
    $classPath += [IO.Path]::PathSeparator + $BCryptJar
}
if ($Check -in 'Conversation', 'Message') { $classPath += [IO.Path]::PathSeparator + (Join-Path $projectDir 'lib/gson-2.10.1.jar') }
$work = Join-Path $projectDir ('target/jdbc-check-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $work -Force | Out-Null
$data = Join-Path $work 'data'
$passwordFile = Join-Path $work 'password.tmp'
$password = [guid]::NewGuid().ToString('N')
[IO.File]::WriteAllText($passwordFile, $password, [Text.UTF8Encoding]::new($false))
$previousEnvironment = @{}
foreach ($name in @('PGPASSWORD', 'PGHOST', 'PGPORT', 'PGUSER', 'PGDATABASE',
        'JDBC_CHECK_URL', 'JDBC_CHECK_USER', 'JDBC_CHECK_PASSWORD')) {
    $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
$listener.Start()
$port = $listener.LocalEndpoint.Port
$listener.Stop()
$pgctl = Join-Path $PostgresBin 'pg_ctl.exe'
try {
    & (Join-Path $PostgresBin 'initdb.exe') -D $data -U jdbc_check --pwfile=$passwordFile --auth=scram-sha-256 --encoding=UTF8 --locale=C --no-sync
    if ($LASTEXITCODE -ne 0) { throw 'initdb failed.' }
    # Redirect both streams so the background server does not hold PowerShell's native pipeline open.
    $startArguments = @(
        '-D', ('"' + $data + '"'),
        '-l', ('"' + (Join-Path $work 'server.log') + '"'),
        '-o', ('"-h 127.0.0.1 -p ' + $port + '"'),
        '-w', 'start'
    )
    $start = Start-Process -FilePath $pgctl -ArgumentList $startArguments -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $work 'pg-start.out') -RedirectStandardError (Join-Path $work 'pg-start.err')
    $null = $start.Handle
    if (-not $start.WaitForExit(30000)) { throw 'PostgreSQL start timed out; inspect the evidence directory.' }
    if ($start.ExitCode -ne 0) { throw 'PostgreSQL start failed; inspect pg-start.err.' }
    $env:PGPASSWORD = $password
    $psql = Join-Path $PostgresBin 'psql.exe'
    if ($Check -eq 'R03') {
        $env:PGHOST = '127.0.0.1'
        $env:PGPORT = "$port"
        $env:PGUSER = 'jdbc_check'
        $env:PGDATABASE = 'postgres'
        $pgDump = Join-Path $PostgresBin 'pg_dump.exe'
        $pgRestore = Join-Path $PostgresBin 'pg_restore.exe'
        & (Join-Path $PSScriptRoot 'verify-v2-release-db.ps1') -EvidenceDir $work -Psql $psql -PgDump $pgDump -PgRestore $pgRestore
        return
    }
    $connection = @('-X', '-w', '-h', '127.0.0.1', '-p', "$port", '-U', 'jdbc_check', '-d', 'postgres', '-v', 'ON_ERROR_STOP=1')
    foreach ($file in @('script/01_create_database_postgres.sql', 'script/02_dummy_data_postgres.sql')) {
        & $psql @connection -f (Join-Path $projectDir $file)
        if ($LASTEXITCODE -ne 0) { throw "Schema/seed failed: $file" }
    }
    if ($Check -eq 'Message') {
        # C02 can cot client_message_id cua migration 002 (format runner F06).
        & $psql @connection -f (Join-Path $projectDir 'script/v2-migrations/002_message_client_id.sql')
        if ($LASTEXITCODE -ne 0) { throw 'Migration 002 failed.' }
    }
    $classes = Join-Path $work 'classes'
    New-Item -ItemType Directory -Path $classes | Out-Null
    $sources = @(
        (Join-Path $projectDir 'src/main/java/com/group14/common/config/AppConfig.java'),
        (Join-Path $projectDir 'src/main/java/com/group14/server/persistence/JdbcDatabase.java'),
        (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java')
    )
    if ($Check -ne 'JdbcFoundation') {
        $sources += @(
            (Join-Path $projectDir 'src/main/java/com/group14/server/models/AccountIdentity.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/dao/UserDao.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/RegistrationRequest.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/RegistrationException.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/RegistrationService.java'),
            (Join-Path $PSScriptRoot 'checks/RegistrationCheck.java')
        )
    }
    if ($Check -eq 'Authentication') {
        $sources += @(
            (Join-Path $projectDir 'src/main/java/com/group14/server/dao/LoginDao.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/LoginRequest.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/AuthenticationException.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/AuthenticationService.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java')
        )
    }
    if ($Check -in 'Conversation', 'Message') {
        # C01 chay qua ChatServer TLS that: can protocol, security, network, session va client transport.
        $main = Join-Path $projectDir 'src/main/java/com/group14'
        $sources = @(Get-ChildItem -Recurse -Filter *.java -Path (Join-Path $main 'common/config'), (Join-Path $main 'common/protocol'),
            (Join-Path $main 'common/security'), (Join-Path $main 'server'), (Join-Path $main 'user/transport') | ForEach-Object FullName)
        $sources += @((Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'), (Join-Path $PSScriptRoot "checks/${Check}Check.java"))
    }
    & $compiler --release 21 -encoding UTF-8 -cp $classPath -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'JDBC source/check compilation failed.' }
    $env:JDBC_CHECK_URL = "jdbc:postgresql://127.0.0.1:$port/postgres"
    $env:JDBC_CHECK_USER = 'jdbc_check'
    $env:JDBC_CHECK_PASSWORD = $password
    & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) JdbcFoundationCheck
    if ($LASTEXITCODE -ne 0) { throw 'JDBC integration check failed.' }
    if ($Check -in 'Conversation', 'Message') {
        Push-Location $projectDir
        try { & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) "${Check}Check" } finally { Pop-Location }
        if ($LASTEXITCODE -ne 0) { throw "$Check integration check failed." }
    }
    if ($Check -notin 'JdbcFoundation', 'Conversation', 'Message') {
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) RegistrationCheck
        if ($LASTEXITCODE -ne 0) { throw 'Registration integration check failed.' }
    }
    if ($Check -eq 'Authentication') {
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AuthenticationCheck
        if ($LASTEXITCODE -ne 0) { throw 'Authentication integration check failed.' }
    }
    Write-Output "PASS fresh PostgreSQL 16 JDBC verification; evidence $work"
} finally {
    if (Test-Path -LiteralPath (Join-Path $data 'postmaster.pid')) {
        & $pgctl -D $data -m fast -w stop
        if ($LASTEXITCODE -ne 0) { Write-Warning "Inspect temporary server: $data" }
    }
    foreach ($name in $previousEnvironment.Keys) {
        [Environment]::SetEnvironmentVariable($name, $previousEnvironment[$name], 'Process')
    }
    Remove-Item -LiteralPath $passwordFile -ErrorAction SilentlyContinue
}
