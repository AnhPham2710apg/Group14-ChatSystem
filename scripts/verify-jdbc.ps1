param(
    [Parameter(Mandatory = $true)][string]$PostgresBin,
    [ValidateSet('JdbcFoundation', 'Registration', 'Authentication', 'AccountNetwork', 'Profile', 'Password', 'SocialDirectory', 'Friendship', 'Block', 'BlockChat', 'Completion')][string]$Check = 'JdbcFoundation',
    [string]$BCryptJar,
    [switch]$WithUi,
    [string]$JavaFxModules,
    [string]$JavaFxNative,
    [string]$ChatSource,
    [switch]$UiOnly
)
$ErrorActionPreference = 'Stop'
if($UiOnly -and (-not $WithUi -or $Check -ne 'Completion')){throw 'UiOnly requires -Check Completion -WithUi.'}
$projectDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$version = (& (Join-Path $PostgresBin 'postgres.exe') --version | Out-String).Trim()
if ($version -notmatch 'PostgreSQL\) 16\.') { throw 'PostgreSQL server 16 is required.' }
$compiler = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac.exe' } else { (Get-Command javac).Source }
$runtime = Join-Path (Split-Path $compiler) 'java.exe'
if ((& $compiler -version 2>&1 | Out-String) -notmatch 'javac 21(?:\.|\s)') { throw 'JDK 21 is required.' }
$driver = Join-Path $projectDir 'lib/postgresql-42.7.2.jar'
if (-not (Test-Path -LiteralPath $driver)) { throw 'Missing PostgreSQL JDBC driver in lib/.' }
$classPath = $driver
$dependencyDir = Join-Path $projectDir 'target/dependency'
if (-not (Test-Path (Join-Path $dependencyDir 'jakarta.mail-2.0.1.jar'))) {
    throw 'Run Maven dependency:copy-dependencies -DoutputDirectory=target/dependency before backend checks (SMTP runtime dependencies required).'
}
$classPath += [IO.Path]::PathSeparator + (Join-Path $dependencyDir '*')
if ($Check -ne 'JdbcFoundation') {
    if (-not $BCryptJar) {
        $BCryptJar = Join-Path $env:USERPROFILE '.m2/repository/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar'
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
    $schemaFiles=@('script/01_create_database_postgres.sql', 'script/02_dummy_data_postgres.sql', 'script/v2-migrations/001_auth_version.sql', 'script/v2-migrations/001_auth_version.sql')
    if($Check -eq 'Completion'){$schemaFiles+=@('script/v2-migrations/004_password_reset_pending.sql','script/v2-migrations/004_password_reset_pending.sql')}
    if($Check -eq 'BlockChat'){
        if(-not $ChatSource){throw 'BlockChat requires a pinned ChatSource; use verify-block-chat.ps1.'}
        $migration='script/v2-migrations/002_message_client_id.sql'
        if(-not (Test-Path -LiteralPath (Join-Path $projectDir $migration))){$migration=Join-Path $ChatSource $migration}
        $schemaFiles+=@($migration,$migration)
    }
    foreach ($file in $schemaFiles) {
        $schemaPath=if([IO.Path]::IsPathRooted($file)){$file}else{Join-Path $projectDir $file}
        & $psql @connection -f $schemaPath
        if ($LASTEXITCODE -ne 0) { throw "Schema/seed failed: $file" }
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
    if ($Check -in @('Authentication', 'AccountNetwork', 'Profile', 'Password', 'SocialDirectory', 'Friendship', 'Block', 'BlockChat')) {
        $sources += @(
            (Join-Path $projectDir 'src/main/java/com/group14/server/dao/LoginDao.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/dao/PasswordResetDao.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/LoginRequest.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/AuthenticationException.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/server/services/account/AuthenticationService.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java')
        )
    }
    if ($Check -in @('AccountNetwork','Profile','Password','SocialDirectory','Friendship','Block','BlockChat')) {
        $classPath += [IO.Path]::PathSeparator + (Join-Path $projectDir 'lib/gson-2.10.1.jar')
        $sources = @((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/server') -Filter *.java -Recurse).FullName) + @(
            (Join-Path $projectDir 'src/main/java/com/group14/common/config/AppConfig.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/common/security/TLSUtil.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/user/transport/ClientTransport.java')
            (Join-Path $projectDir 'src/main/java/com/group14/user/services/AccountClient.java')
            (Join-Path $projectDir 'src/main/java/com/group14/user/services/ProfileClient.java')
        ) + @((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/common/protocol') -Filter *.java).FullName) + @(
            (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/RegistrationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountNetworkCheck.java')
            (Join-Path $PSScriptRoot 'checks/AccountClientLifecycleCheck.java')
            (Join-Path $PSScriptRoot 'checks/ProfileCheck.java'),
            (Join-Path $PSScriptRoot 'checks/PasswordChangeCheck.java'),
            (Join-Path $PSScriptRoot 'checks/SocialDirectoryCheck.java'),
            (Join-Path $PSScriptRoot 'checks/FriendshipCheck.java'),
            (Join-Path $PSScriptRoot 'checks/DatabaseBarriers.java'),
            (Join-Path $PSScriptRoot 'checks/BlockCheck.java')
        )
    }
    $moduleArguments = @()
    if ($WithUi) {
        if ($Check -notin @('AccountNetwork','Profile','Password','SocialDirectory','Friendship','Block','BlockChat','Completion') -or -not $JavaFxModules -or -not $JavaFxNative) {
            throw 'WithUi requires AccountNetwork/Profile/Password/SocialDirectory/Friendship/Block, JavaFxModules and JavaFxNative.'
        }
        $moduleArguments = @('--module-path', $JavaFxModules, '--add-modules', 'javafx.controls,javafx.fxml')
        $sources = @((Get-ChildItem (Join-Path $projectDir 'src/main/java') -Filter *.java -Recurse).FullName) + @(
            (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/RegistrationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AuthenticationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountNetworkCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountClientLifecycleCheck.java'),
            (Join-Path $PSScriptRoot 'checks/ProfileCheck.java'),
            (Join-Path $PSScriptRoot 'checks/PasswordChangeCheck.java'),
            (Join-Path $PSScriptRoot 'checks/SocialDirectoryCheck.java'),
            (Join-Path $PSScriptRoot 'checks/FriendshipCheck.java'),
            (Join-Path $PSScriptRoot 'checks/DatabaseBarriers.java'),
            (Join-Path $PSScriptRoot 'checks/BlockCheck.java'),
            (Join-Path $PSScriptRoot 'checks/AccountUiCheck.java')
        )
    }
    if($Check -eq 'BlockChat'){
        foreach($relative in (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'checks/chat-integration-files.txt'))){
            if($relative.EndsWith('.java') -and -not (Test-Path -LiteralPath (Join-Path $projectDir $relative))){$sources+=Join-Path $ChatSource $relative}
        }
        $sources+=Join-Path $PSScriptRoot 'checks/BlockChatCheck.java'
    }
    if($Check -eq 'Completion'){
        $sources = @((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/server') -Filter *.java -Recurse).FullName) + @(
            (Join-Path $projectDir 'src/main/java/com/group14/common/config/AppConfig.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/common/security/TLSUtil.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/user/transport/ClientTransport.java')
        ) + @((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/common/protocol') -Filter *.java).FullName) + @(
            (Join-Path $projectDir 'src/main/java/com/group14/user/services/AccountClient.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/user/services/SocialClient.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/user/services/LlmClient.java'),
            (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'),
            (Join-Path $PSScriptRoot 'checks/CompletionCheck.java')
        )
        if($WithUi){
            $sources=@((Get-ChildItem (Join-Path $projectDir 'src/main/java') -Filter *.java -Recurse).FullName)+@(
                (Join-Path $PSScriptRoot 'checks/JdbcFoundationCheck.java'),
                (Join-Path $PSScriptRoot 'checks/CompletionCheck.java'),
                (Join-Path $PSScriptRoot 'checks/AccountNetworkCheck.java'),
                (Join-Path $PSScriptRoot 'checks/AccountUiCheck.java'),
                (Join-Path $PSScriptRoot 'checks/CompletionUiCheck.java')
            )
        }
    }
    & $compiler --release 21 -encoding UTF-8 @moduleArguments -cp $classPath -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'JDBC source/check compilation failed.' }
    $env:JDBC_CHECK_URL = "jdbc:postgresql://127.0.0.1:$port/postgres"
    $env:JDBC_CHECK_USER = 'jdbc_check'
    $env:JDBC_CHECK_PASSWORD = $password
    & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) JdbcFoundationCheck
    if ($LASTEXITCODE -ne 0) { throw 'JDBC integration check failed.' }
    if($Check -eq 'Completion' -and -not $UiOnly){
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) CompletionCheck
        if($LASTEXITCODE -ne 0){throw 'Completion integration checks failed.'}
    }
    if($Check -notin @('BlockChat','Completion')){
        if ($Check -ne 'JdbcFoundation') {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) RegistrationCheck
            if ($LASTEXITCODE -ne 0) { throw 'Registration integration check failed.' }
        }
        if ($Check -in @('Authentication', 'AccountNetwork', 'Profile', 'Password', 'SocialDirectory', 'Friendship', 'Block', 'BlockChat')) {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AuthenticationCheck
            if ($LASTEXITCODE -ne 0) { throw 'Authentication integration check failed.' }
        }
        if ($Check -in @('AccountNetwork','Profile','Password','SocialDirectory','Friendship','Block','BlockChat')) {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AccountClientLifecycleCheck
            if ($LASTEXITCODE -ne 0) { throw 'Account client lifecycle check failed.' }
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) AccountNetworkCheck
            if ($LASTEXITCODE -ne 0) { throw 'Account network integration check failed.' }
        }
        if ($Check -in @('Profile','Password','SocialDirectory','Friendship','Block','BlockChat')) {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) ProfileCheck
            if ($LASTEXITCODE -ne 0) { throw 'Profile integration check failed.' }
        }
        if ($Check -eq 'Password') {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) PasswordChangeCheck
            if ($LASTEXITCODE -ne 0) { throw 'Password integration check failed.' }
        }
        if ($Check -in @('SocialDirectory','Friendship','Block','BlockChat')) {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) SocialDirectoryCheck
            if ($LASTEXITCODE -ne 0) { throw 'Social directory integration check failed.' }
        }
        if ($Check -in @('Friendship','Block','BlockChat')) {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) FriendshipCheck
            if ($LASTEXITCODE -ne 0) { throw 'Friendship integration check failed.' }
        }
        if ($Check -eq 'Block') {
            & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) BlockCheck
            if ($LASTEXITCODE -ne 0) { throw 'Block integration check failed.' }
        }
    }
    if($Check -eq 'BlockChat'){
        & $runtime -cp ($classes + [IO.Path]::PathSeparator + $classPath) BlockChatCheck
        if($LASTEXITCODE -ne 0){throw 'Block/chat integration check failed.'}
    }
    if ($WithUi) {
        if(-not $UiOnly){
            & $runtime "-Djava.library.path=$JavaFxNative" @moduleArguments -cp ($classes + [IO.Path]::PathSeparator + $classPath + [IO.Path]::PathSeparator + (Join-Path $projectDir 'src/main/resources')) AccountUiCheck
            if ($LASTEXITCODE -ne 0) { throw 'Account UI integration check failed.' }
        }
        if($Check -eq 'Completion'){
            & $runtime "-Djava.library.path=$JavaFxNative" @moduleArguments -cp ($classes + [IO.Path]::PathSeparator + $classPath + [IO.Path]::PathSeparator + (Join-Path $projectDir 'src/main/resources')) CompletionUiCheck
            if($LASTEXITCODE -ne 0){throw 'Completion UI checks failed.'}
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
