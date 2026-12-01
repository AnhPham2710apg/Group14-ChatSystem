param(
    [Parameter(Mandatory = $true)][string]$PostgresBin,
    [ValidateSet('JdbcFoundation', 'Registration', 'Authentication', 'AccountNetwork',
        'Conversation', 'Message', 'MessageHistory', 'M2')][string]$Check = 'JdbcFoundation',
    [string]$BCryptJar,
    [switch]$WithUi,
    [string]$JavaFxModules,
    [string]$JavaFxNative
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
$chatChecks = @('Conversation', 'Message', 'MessageHistory')
$backendChecks = @('AccountNetwork', 'M2') + $chatChecks
if ($Check -ne 'JdbcFoundation') {
    if (-not $BCryptJar) {
        $BCryptJar = Join-Path $projectDir 'lib/jbcrypt-0.4.jar'
        if (-not (Test-Path -LiteralPath $BCryptJar)) {
            $BCryptJar = Join-Path $env:USERPROFILE '.m2/repository/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar'
        }
    }
    if (-not (Test-Path -LiteralPath $BCryptJar)) { throw 'Run Maven first or supply -BCryptJar for jbcrypt 0.4.' }
    $classPath += [IO.Path]::PathSeparator + $BCryptJar
}
$work = Join-Path $projectDir ('target/jdbc-check-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $work -Force | Out-Null
$data = Join-Path $work 'data'
$passwordFile = Join-Path $work 'password.tmp'
$password = [guid]::NewGuid().ToString('N')
[IO.File]::WriteAllText($passwordFile, $password, [Text.UTF8Encoding]::new($false))
$previousEnvironment = @{}
foreach ($name in @('PGPASSWORD', 'JDBC_CHECK_URL', 'JDBC_CHECK_USER', 'JDBC_CHECK_PASSWORD')) {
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
    $connection = @('-X', '-w', '-h', '127.0.0.1', '-p', "$port", '-U', 'jdbc_check', '-d', 'postgres', '-v', 'ON_ERROR_STOP=1')
    $sqlFiles = @('script/01_create_database_postgres.sql', 'script/02_dummy_data_postgres.sql',
        'script/v2-migrations/001_auth_version.sql', 'script/v2-migrations/001_auth_version.sql')
    if ($Check -eq 'M2' -or $Check -in $chatChecks) {
        $sqlFiles += @('script/v2-migrations/002_message_client_id.sql', 'script/v2-migrations/002_message_client_id.sql')
    }
    foreach ($file in $sqlFiles) {
        & $psql @connection -f (Join-Path $projectDir $file)
        if ($LASTEXITCODE -ne 0) { throw "Schema/seed failed: $file" }
    }
    if ($Check -eq 'M2') {
        & $psql @connection -d template1 -c 'CREATE DATABASE m2_seed TEMPLATE postgres'
        if ($LASTEXITCODE -ne 0) { throw 'Could not preserve the pristine M2 test database.' }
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
    if ($Check -eq 'Authentication' -or $Check -in $backendChecks) {
        $sources += @(
            (Join-Path $projectDir 'src/main/java/com/group14/server/dao/LoginDao.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/LoginRequest.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/AuthenticationException.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/AuthenticationService.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java')
        )
    }
    if ($Check -in $backendChecks) {
        $classPath += [IO.Path]::PathSeparator + (Join-Path $projectDir 'lib/gson-2.10.1.jar')
        $sources = @((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/server') -Filter *.java -Recurse).FullName) + @(
            (Join-Path $projectDir 'src/main/java/com/group14/common/config/AppConfig.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/common/security/TLSUtil.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/user/transport/ClientTransport.java')
            (Join-Path $projectDir 'src/main/java/com/group14/user/services/AccountClient.java')
        ) + @((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/common/protocol') -Filter *.java).FullName) + @(
            (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/RegistrationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountNetworkCheck.java')
            (Join-Path $PSScriptRoot 'checks/AccountClientLifecycleCheck.java')
        )
        if ($Check -in $chatChecks) {
            $sources += (Join-Path $PSScriptRoot "checks/${Check}Check.java")
        }
    }
    $moduleArguments = @()
    if ($WithUi) {
        if ($Check -notin @('AccountNetwork', 'M2') -or -not $JavaFxModules -or -not $JavaFxNative) {
            throw 'WithUi requires AccountNetwork or M2, JavaFxModules and JavaFxNative.'
        }
        $moduleArguments = @('--module-path', $JavaFxModules, '--add-modules', 'javafx.controls,javafx.fxml')
        $sources = @((Get-ChildItem (Join-Path $projectDir 'src/main/java') -Filter *.java -Recurse).FullName) + @(
            (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/RegistrationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountNetworkCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountClientLifecycleCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountUiCheck.java')
        )
    }
    $m2Checks = @('Conversation', 'Message', 'MessageHistory', 'GroupCreate', 'AdminM1', 'AdminNetwork', 'M2Network')
    if ($Check -eq 'M2') {
        $sources += @($m2Checks | ForEach-Object { Join-Path $PSScriptRoot "checks/${_}Check.java" })
    }
    if ($Check -eq 'M2' -and $WithUi) {
        $sources += (Join-Path $PSScriptRoot 'checks/M2UiCheck.java')
    }
    & $compiler --release 21 -encoding UTF-8 @moduleArguments -cp $classPath -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'JDBC source/check compilation failed.' }
    $env:JDBC_CHECK_URL = "jdbc:postgresql://127.0.0.1:$port/postgres"
    $env:JDBC_CHECK_USER = 'jdbc_check'
    $env:JDBC_CHECK_PASSWORD = $password
    & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) JdbcFoundationCheck
    if ($LASTEXITCODE -ne 0) { throw 'JDBC integration check failed.' }
    if ($Check -ne 'JdbcFoundation') {
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) RegistrationCheck
        if ($LASTEXITCODE -ne 0) { throw 'Registration integration check failed.' }
    }
    if ($Check -eq 'Authentication' -or $Check -in $backendChecks) {
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AuthenticationCheck
        if ($LASTEXITCODE -ne 0) { throw 'Authentication integration check failed.' }
    }
    if ($Check -in @('AccountNetwork', 'M2')) {
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AccountClientLifecycleCheck
        if ($LASTEXITCODE -ne 0) { throw 'Account client lifecycle check failed.' }
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AccountNetworkCheck
        if ($LASTEXITCODE -ne 0) { throw 'Account network integration check failed.' }
    }
    if ($Check -in $chatChecks) {
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) "${Check}Check"
        if ($LASTEXITCODE -ne 0) { throw "$Check integration check failed." }
    }
    if ($Check -eq 'M2') {
        foreach ($suite in $m2Checks) {
            $databaseName = 'check_' + $suite.ToLowerInvariant()
            & $psql @connection -d template1 -c "CREATE DATABASE $databaseName TEMPLATE m2_seed"
            if ($LASTEXITCODE -ne 0) { throw "Could not create the test database for $suite." }
            $env:JDBC_CHECK_URL = "jdbc:postgresql://127.0.0.1:$port/$databaseName"
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) "${suite}Check"
            if ($LASTEXITCODE -ne 0) { throw "$suite integration check failed." }
        }
        $env:JDBC_CHECK_URL = "jdbc:postgresql://127.0.0.1:$port/postgres"
    }
    if ($WithUi) {
        & $runtime "-Djava.library.path=$JavaFxNative" @moduleArguments -cp ($classes + [IO.Path]::PathSeparator + $classPath + [IO.Path]::PathSeparator + (Join-Path $projectDir 'src/main/resources')) AccountUiCheck
        if ($LASTEXITCODE -ne 0) { throw 'Account UI integration check failed.' }
        if ($Check -eq 'M2') {
            & $psql @connection -d template1 -c 'CREATE DATABASE check_m2ui TEMPLATE m2_seed'
            if ($LASTEXITCODE -ne 0) { throw 'Could not create the M2 UI test database.' }
            $env:JDBC_CHECK_URL = "jdbc:postgresql://127.0.0.1:$port/check_m2ui"
            & $runtime "-Djava.library.path=$JavaFxNative" @moduleArguments -cp ($classes + [IO.Path]::PathSeparator + $classPath + [IO.Path]::PathSeparator + (Join-Path $projectDir 'src/main/resources')) com.group14.user.M2UiCheck
            if ($LASTEXITCODE -ne 0) { throw 'M2 UI integration check failed.' }
        }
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
