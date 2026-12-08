param(
    [Parameter(Mandatory = $true)][string]$PostgresBin,
    [ValidateSet('JdbcFoundation', 'Registration', 'Authentication', 'AccountNetwork', 'Profile', 'Password', 'SocialDirectory', 'Friendship', 'Block', 'BlockChat', 'Completion', 'Revocation', 'Acceptance', 'DirectChat', 'AccountUi', 'DirectFailure', 'M2', 'GroupSend', 'UiUnification', 'LiveServices', 'LiveServicesUi', 'CodeA', 'E03Epoch', 'G06', 'E2eeDevice', 'E2eeSend', 'E2eeRace', 'RetryOffline')][string]$Check = 'JdbcFoundation',
    [string]$BCryptJar,
    [switch]$WithUi,
    [string]$JavaFxModules,
    [string]$JavaFxNative,
    [string]$ChatSource,
    [switch]$UiOnly,
    [switch]$AllowLiveServices,
    [switch]$UseFixtureProviders
)
$ErrorActionPreference = 'Stop'
if($UseFixtureProviders -and $Check -ne 'LiveServicesUi'){throw 'UseFixtureProviders requires -Check LiveServicesUi.'}
if($Check -eq 'LiveServicesUi' -and (-not $WithUi -or $UiOnly)){throw 'LiveServicesUi requires -WithUi and does not use -UiOnly.'}
if($Check -in @('LiveServices','LiveServicesUi') -and -not $UseFixtureProviders){
    if(-not $AllowLiveServices){throw "$Check requires explicit -AllowLiveServices; sends one reset email and makes two generation requests."}
    if($Check -eq 'LiveServices' -and ($WithUi -or $UiOnly)){throw 'LiveServices is a backend live acceptance runner; use LiveServicesUi for explicit UI acceptance.'}
    if($Check -eq 'LiveServicesUi' -and (-not $WithUi -or $UiOnly)){throw 'LiveServicesUi requires -WithUi and does not use -UiOnly.'}
    foreach($name in @('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_SMTP_PASSWORD','CHAT_TEST_INBOX','CHAT_LLM_KEY','CHAT_LLM_MODEL')){
        if([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name,'Process'))){throw "Missing live setting: $name"}
    }
}
if($UiOnly -and (-not $WithUi -or $Check -notin @('Completion','Revocation','Acceptance','DirectChat','AccountUi','DirectFailure','M2','GroupSend','UiUnification','CodeA'))){throw 'UiOnly requires -Check Completion/Revocation/Acceptance/DirectChat/AccountUi/DirectFailure/M2/GroupSend/UiUnification -WithUi.'}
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
if ($Check -eq 'RetryOffline') {
    $appClasses = Join-Path $projectDir 'target/classes'
    if (-not (Test-Path (Join-Path $appClasses 'com/group14/server/ServerMain.class'))) { throw 'Build with Maven before running RetryOffline.' }
    $classPath = $appClasses + [IO.Path]::PathSeparator + $classPath
} elseif ($Check -ne 'JdbcFoundation') {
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
    $schemaFiles=@('script/01_create_database_postgres.sql','script/02_dummy_data_postgres.sql')
    if($Check -eq 'JdbcFoundation'){$schemaFiles+=@('script/v2-migrations/001_auth_version.sql','script/v2-migrations/001_auth_version.sql')}
    else{$schemaFiles+=@((Get-ChildItem (Join-Path $projectDir 'script/v2-migrations') -Filter '*.sql'|Sort-Object Name).FullName)}
    if($Check -eq 'E2eeDevice'){
        $schemaFiles+=@('script/v2-migrations/007_message_sender_device.sql','scripts/checks/release-migration-check.sql')
    }
    if($Check -eq 'BlockChat' -and -not $ChatSource){throw 'BlockChat requires a pinned ChatSource; use verify-block-chat.ps1.'}
    foreach ($file in $schemaFiles) {
        $schemaPath=if([IO.Path]::IsPathRooted($file)){$file}else{Join-Path $projectDir $file}
        & $psql @connection -f $schemaPath
        if ($LASTEXITCODE -ne 0) { throw "Schema/seed failed: $file" }
    }
    $classes = Join-Path $work 'classes'
    New-Item -ItemType Directory -Path $classes | Out-Null
    $baseRuns=@('JdbcFoundation','Registration','Authentication','AccountClientLifecycle','AccountNetwork')
    $profileRuns=$baseRuns+@('Profile')
    $socialRuns=$profileRuns+@('SocialDirectory')
    $revocationRuns=$profileRuns+@('PasswordChange','AdminM1','AdminNetwork','SessionRevocation')
    $runs=switch($Check){
        'LiveServices' {@('JdbcFoundation','LiveServices')}
        'LiveServicesUi' {@('JdbcFoundation')}
        'CodeA' {@('JdbcFoundation','AdminFinal','ProviderBoundary')}
        'AccountUi' {@('JdbcFoundation')}
        'GroupSend' {@('JdbcFoundation','DirectChat','GroupSend','M2Network')}
        'E03Epoch' {@('JdbcFoundation','E03Epoch')}
        'G06' {@('JdbcFoundation','E03Epoch','G06Network')}
        'E2eeDevice' {@('JdbcFoundation','E2eeDevice')}
        'E2eeSend' {@('JdbcFoundation','E2eeSend')}
        'E2eeRace' {@('JdbcFoundation','E2eeMembershipRace')}
        'RetryOffline' {@('RetryOffline')}
        'UiUnification' {@('JdbcFoundation')}
        'M2' {@('JdbcFoundation','M2Network')}
        'DirectFailure' {@('JdbcFoundation','DirectFailure')}
        'DirectChat' {@('JdbcFoundation','DirectChat')}
        'JdbcFoundation' {@('JdbcFoundation')}
        'Registration' {@('JdbcFoundation','Registration')}
        'Authentication' {@('JdbcFoundation','Registration','Authentication')}
        'AccountNetwork' {$baseRuns}
        'Profile' {$profileRuns}
        'Password' {$profileRuns+@('PasswordChange')}
        'SocialDirectory' {$socialRuns}
        'Friendship' {$socialRuns+@('Friendship')}
        'Block' {$socialRuns+@('Friendship','Block')}
        'BlockChat' {@('JdbcFoundation','BlockChat')}
        'Completion' {@('JdbcFoundation','Completion')}
        'Revocation' {$revocationRuns}
        'Acceptance' {$revocationRuns+@('SocialDirectory','Friendship','Block','Completion','Acceptance')}
    }
    $uiRuns=@()
    $moduleArguments=@()
    if($Check -eq 'UiUnification' -and -not $WithUi){throw 'UiUnification requires -WithUi.'}
    if($WithUi){
        if(-not $JavaFxModules -or -not $JavaFxNative){throw 'WithUi requires JavaFxModules and JavaFxNative.'}
        $moduleArguments=@('--module-path',$JavaFxModules,'--add-modules','javafx.controls,javafx.fxml')
        if(-not $UiOnly -or $Check -eq 'AccountUi'){$uiRuns+=@('AccountUi')}
        if($Check -in @('Revocation','Acceptance')){$uiRuns+=@('RevocationUi')}
        if($Check -eq 'CodeA'){$uiRuns=@('CodeAUi')}
        if($Check -eq 'LiveServicesUi'){$uiRuns=@('LiveServicesUi')}
        if($Check -eq 'UiUnification'){$uiRuns=@('AccountUi','DirectChatUi','GroupSendUi','M2Ui','M2WorkspaceUi','CompletionUi','DirectFailureUi')}
        if($Check -eq 'GroupSend'){$uiRuns+=@('DirectChatUi','GroupSendUi','M2Ui','M2WorkspaceUi','DirectFailureUi')}
        if($Check -eq 'M2'){$uiRuns+=@('M2Ui','M2WorkspaceUi')}
        if($Check -eq 'DirectFailure'){$uiRuns+=@('DirectFailureUi')}
        if($Check -eq 'DirectChat'){$uiRuns+=@('DirectChatUi')}
        if($Check -in @('Completion','Acceptance')){$uiRuns+=@('CompletionUi')}
    }
    if($Check -eq 'RetryOffline'){$sources=@()}
    elseif($WithUi){$sources=@((Get-ChildItem (Join-Path $projectDir 'src/main/java') -Filter *.java -Recurse).FullName)}
    elseif($Check -eq 'JdbcFoundation'){
        $sources=@((Join-Path $projectDir 'src/main/java/com/group14/common/config/AppConfig.java'),(Join-Path $projectDir 'src/main/java/com/group14/server/persistence/JdbcDatabase.java'))
    }else{
        $sources=@((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/server') -Filter *.java -Recurse).FullName)+@(
            (Join-Path $projectDir 'src/main/java/com/group14/common/config/AppConfig.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/common/security/TLSUtil.java'),
            (Join-Path $projectDir 'src/main/java/com/group14/user/transport/ClientTransport.java')
        )+@((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/common/protocol') -Filter *.java).FullName)+@(
            (Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/user/services') -Filter *.java).FullName
        )
    }
    if($Check -in @('E2eeDevice','E2eeSend','E2eeRace') -and -not $WithUi){
        $sources+=@((Get-ChildItem (Join-Path $projectDir 'src/main/java/com/group14/user/crypto') -Filter *.java -Recurse).FullName)
    }
    $compileChecks=@($runs)+@($uiRuns)
    if($Check -in @('E2eeSend','E2eeRace','RetryOffline')){$compileChecks+=@('E2eeDevice')}
    if($WithUi){$compileChecks+=@('AccountNetwork')}
    foreach($name in ($compileChecks|Select-Object -Unique)){$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}
    if($Check -ne 'JdbcFoundation'){$sources+=Join-Path $PSScriptRoot 'checks/DatabaseBarriers.java'}
    if($Check -eq 'BlockChat'){
        foreach($relative in (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'checks/chat-integration-files.txt'))){
            if($relative.EndsWith('.java') -and -not (Test-Path -LiteralPath (Join-Path $projectDir $relative))){$sources+=Join-Path $ChatSource $relative}
        }
    }
    if($Check -in @('DirectFailure','GroupSend','UiUnification','CodeA','RetryOffline')){$sources+=Join-Path $PSScriptRoot 'checks/TlsFaultRelay.java'}
    $sources=@($sources|Select-Object -Unique)
    & $compiler --release 21 -encoding UTF-8 @moduleArguments -cp $classPath -d $classes @sources
    if($LASTEXITCODE -ne 0){throw 'JDBC source/check compilation failed.'}
    $env:JDBC_CHECK_URL="jdbc:postgresql://127.0.0.1:$port/postgres"
    $env:JDBC_CHECK_USER='jdbc_check'
    $env:JDBC_CHECK_PASSWORD=$password
    $runtimeClassPath=$classes+[IO.Path]::PathSeparator+$classPath
    foreach($name in $runs){
        if($UiOnly -and $name -ne 'JdbcFoundation'){continue}
        & $runtime -cp $runtimeClassPath ($name+'Check')
        if($LASTEXITCODE -ne 0){throw ($name+' integration check failed.')}
    }
    foreach($name in $uiRuns){
        $uiMain=if($name -eq 'M2Ui'){'com.group14.user.M2UiCheck'}else{$name+'Check'}
        [string[]]$uiArguments=@()
        if($UseFixtureProviders){$uiArguments+= '--fixture-providers'}
        & $runtime "-Djava.library.path=$JavaFxNative" @moduleArguments -cp ($runtimeClassPath+[IO.Path]::PathSeparator+(Join-Path $projectDir 'src/main/resources')) $uiMain @uiArguments
        if($LASTEXITCODE -ne 0){throw ($name+' UI integration check failed.')}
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
