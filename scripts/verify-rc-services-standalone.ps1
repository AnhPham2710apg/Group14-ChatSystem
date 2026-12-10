#requires -Version 5.1
[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$PostgresBin,
      [Parameter(Mandatory=$true)][string]$UserZip,
      [Parameter(Mandatory=$true)][string]$ServerZip,
      [switch]$AllowLiveServices,[switch]$UseFixtureProviders,[switch]$CheckStaleCallbacks,[switch]$CheckMailFailure,
      [string]$RuntimeRef='735dfc311fa970dc2c6d9494a9655a9351f29b3e')
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'psql-native.ps1')
if($CheckStaleCallbacks -and (-not $UseFixtureProviders -or $AllowLiveServices)){throw 'Stale callback checks require fixture providers only; live mode is forbidden'}
if($CheckMailFailure -and (-not $UseFixtureProviders -or $AllowLiveServices)){throw 'Mail failure checks require fixture providers only; live mode is forbidden'}
if($AllowLiveServices -eq $UseFixtureProviders){throw 'Choose fixture mode or explicit AllowLiveServices; never default to live'}
$root=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$windowsHost=[Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT
$suffix=if($windowsHost){'.exe'}else{''}
$evidence=Join-Path $root ('dist/rc-services-'+[guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $evidence|Out-Null
Write-Output "Evidence: $evidence"
$java=Join-Path $env:JAVA_HOME ('bin/java'+$suffix)
$javac=Join-Path $env:JAVA_HOME ('bin/javac'+$suffix)
$psql=Join-Path $PostgresBin ('psql'+$suffix)
$pgctl=Join-Path $PostgresBin ('pg_ctl'+$suffix)
$dump=Join-Path $PostgresBin ('pg_dump'+$suffix)
$restore=Join-Path $PostgresBin ('pg_restore'+$suffix)
$data=Join-Path $evidence 'pgdata'
$passwordFile=Join-Path $evidence 'pg-password.tmp'
$children=[Collections.Generic.List[Diagnostics.Process]]::new()
$configTemplates=@{};$savedEnvironment=@{}
$names=@('PGHOST','PGPORT','PGUSER','PGPASSWORD','PGDATABASE','CHAT_LLM_KEY','CHAT_LLM_MODEL','CHAT_SMTP_PASSWORD','CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_TEST_INBOX')+@((Get-ChildItem -LiteralPath Env:|Where-Object Name -match '^(CHAT_|JDBC_|JAVA_TOOL_OPTIONS$|JDK_JAVA_OPTIONS$|_JAVA_OPTIONS$)').Name)
foreach($name in $names){$savedEnvironment[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
function Free-Port {
    $listener=[Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0);$listener.Start()
    try{return $listener.LocalEndpoint.Port}finally{$listener.Stop()}
}
function Write-Config([string]$Path,[Collections.IDictionary]$Values){
    $lines=@($Values.Keys|Sort-Object|ForEach-Object{$_+'='+[string]$Values[$_]})
    [IO.File]::WriteAllLines($Path,$lines,[Text.UTF8Encoding]::new($false))
}
function Run-Psql([string[]]$PgArguments){
    Invoke-CheckedPsql -Psql $psql -Arguments (@('-X','-w','-v','ON_ERROR_STOP=1')+$PgArguments) -FailureMessage 'Preflight psql failed; inspect evidence.'
}
function Start-Java([string[]]$JavaArguments,[string]$Directory,[string]$Log){
    $parameters=@{FilePath=$java;ArgumentList=$JavaArguments;WorkingDirectory=$Directory;PassThru=$true;RedirectStandardOutput=($Log+'.out');RedirectStandardError=($Log+'.err')}
    if($windowsHost){$parameters.WindowStyle='Hidden'}
    $privateEnv=@{}
    try {
        foreach($n in $names){$privateEnv[$n]=[Environment]::GetEnvironmentVariable($n,'Process');[Environment]::SetEnvironmentVariable($n,$null,'Process')}
        $process=Start-Process @parameters;$null=$process.Handle;$children.Add($process);return $process
    } finally {foreach($n in $privateEnv.Keys){[Environment]::SetEnvironmentVariable($n,$privateEnv[$n],'Process')}}
}
function Wait-Child([Diagnostics.Process]$Process,[int]$Seconds,[string]$Label){
    $timer=[Diagnostics.Stopwatch]::StartNew()
    while(-not $Process.HasExited -and $timer.Elapsed.TotalSeconds -lt $Seconds){Start-Sleep -Milliseconds 100}
    if(-not $Process.HasExited){$Process.Kill();throw "$Label timed out"}
    $Process.WaitForExit()
    if($Process.ExitCode -ne 0){throw "$Label failed with exit $($Process.ExitCode); inspect evidence."}
}
function Stop-Child([Diagnostics.Process]$Process){
    if($null -eq $Process){return}
    if(-not $Process.HasExited){$Process.Kill();$null=$Process.WaitForExit(5000)}
}
function Client-Check([string]$Role,[string]$Class,[string[]]$CheckArguments,[string]$Label){
    $directory=Join-Path $extracted $Role
    $classpath=(Join-Path $directory "Chat$Role.jar")+[IO.Path]::PathSeparator+(Join-Path $directory 'lib/*')+[IO.Path]::PathSeparator+$checks
    $argsList=@('-cp',('"'+$classpath+'"'),$Class)+$CheckArguments
    $process=Start-Java -JavaArguments $argsList -Directory $directory -Log (Join-Path $evidence $Label)
    Wait-Child -Process $process -Seconds 110 -Label $Label
    Get-Content -LiteralPath (Join-Path $evidence ($Label+'.out'))
}
function Fingerprint([string]$Database){
    $query=@'
SELECT concat_ws('|',
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY user_id)) FROM users t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY message_id)) FROM messages t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY conversation_id)) FROM conversations t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY user_id,message_id)) FROM message_hidden t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY group_id)) FROM chat_groups t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY group_id,user_id)) FROM group_members t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY conversation_id,user_id,from_message_id)) FROM group_history_intervals t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY device_id)) FROM key_devices t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY group_id,key_version)) FROM group_key_epochs t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY group_id,key_version,user_id)) FROM group_epoch_members t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY group_id,key_version,user_id,device_id)) FROM group_key_envelopes t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY event_id)) FROM app_open_events t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY report_id)) FROM spam_reports t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY conversation_id,user_id)) FROM conversation_participants t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY id)) FROM friendships t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY blocker_id,blocked_id)) FROM user_blocks t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY login_id)) FROM logins t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY user_id)) FROM password_reset_pending t),'empty'),
 COALESCE((SELECT md5(string_agg(to_jsonb(t)::text,',' ORDER BY version)) FROM v2_schema_migrations t),'empty'));
'@
    return [string](Run-Psql -PgArguments @('-d',$Database,'-At','-c',$query)|Select-Object -Last 1)
}
try {
    if((& $javac -version 2>&1|Out-String) -notmatch 'javac 21(?:\.|\s)'){throw 'JDK21 required'}
    if(-not $windowsHost){throw 'Windows JavaFX classifiers required for this RC UI acceptance'}
    if((& (Join-Path $PostgresBin ('postgres'+$suffix)) --version|Out-String) -notmatch 'PostgreSQL\) 16\.') {throw 'PostgreSQL16 required'}
    foreach($n in $names|Where-Object{$_ -notlike 'PG*'}){[Environment]::SetEnvironmentVariable($n,$null,'Process')}
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $extracted=Join-Path $evidence 'extracted'
    $zipPaths=@{User=(Resolve-Path -LiteralPath $UserZip).Path;Server=(Resolve-Path -LiteralPath $ServerZip).Path}
    $initialHashes=@{}
    foreach($role in 'User','Server'){
        $initialHashes[$role]=(Get-FileHash -LiteralPath $zipPaths[$role]).Hash
        $folder=Join-Path $extracted $role
        [IO.Compression.ZipFile]::ExtractToDirectory($zipPaths[$role],$folder)
        $configTemplates[$role]=[IO.File]::ReadAllText((Join-Path $folder 'config.properties'))
    }
    $checks=Join-Path $evidence 'checks';New-Item -ItemType Directory -Path $checks|Out-Null
    $userFolder=Join-Path $extracted 'User';$serverFolder=Join-Path $extracted 'Server'
    $cp=(Join-Path $userFolder 'ChatUser.jar')+';'+(Join-Path $userFolder 'lib/*')+';'+$checks
    & $javac --release 21 -encoding UTF-8 -cp $cp -d $checks (Join-Path $PSScriptRoot 'checks/ReleaseServicesUiCheck.java')
    if($LASTEXITCODE -ne 0){throw 'Services User-only compile failed'}
    $serverCp=(Join-Path $serverFolder 'ChatServer.jar')+';'+(Join-Path $serverFolder 'lib/*')
    & $javac --release 21 -encoding UTF-8 -cp $serverCp -d $checks (Join-Path $PSScriptRoot 'checks/ReleaseServicesServer.java')
    if($LASTEXITCODE -ne 0){throw 'Services Server-only compile failed'}
    $password=[guid]::NewGuid().ToString('N');[IO.File]::WriteAllText($passwordFile,$password,[Text.UTF8Encoding]::new($false))
    & (Join-Path $PostgresBin ('initdb'+$suffix)) -D $data -U preflight --pwfile=$passwordFile --auth=scram-sha-256 --encoding=UTF8 --locale=C --no-sync *> (Join-Path $evidence 'initdb.log')
    if($LASTEXITCODE -ne 0){throw 'Temporary initdb failed.'}
    $pgPort=Free-Port
    $startArgs=@('-D',('"'+$data+'"'),'-l',('"'+(Join-Path $evidence 'postgres.log')+'"'),'-o',('"-h 127.0.0.1 -p '+$pgPort+'"'),'-w','start')
    $startParameters=@{FilePath=$pgctl;ArgumentList=$startArgs;PassThru=$true;RedirectStandardOutput=(Join-Path $evidence 'pg-start.out');RedirectStandardError=(Join-Path $evidence 'pg-start.err')}
    if($windowsHost){$startParameters.WindowStyle='Hidden'}
    $pgStart=Start-Process @startParameters;$null=$pgStart.Handle;Wait-Child -Process $pgStart -Seconds 30 -Label 'PostgreSQL start'
    $env:PGHOST='127.0.0.1';$env:PGPORT=[string]$pgPort;$env:PGUSER='preflight';$env:PGPASSWORD=$password;$env:PGDATABASE='postgres'
    $database='rc_e2ee';Run-Psql -PgArguments @('-d','postgres','-c',('CREATE DATABASE '+$database))
    $env:PGDATABASE=$database
    & (Join-Path $PSScriptRoot 'v2-db.ps1') -Mode Fresh -Demo -Psql $psql *> (Join-Path $evidence 'schema.log')
    $port=Free-Port
    function Set-RuntimeConfig([string]$Database){
        foreach($role in 'Server','User'){
            $values=[ordered]@{'server.host'='localhost';'server.port'=[string]$port;'server.tls.enabled'='true';'client.tls.truststore.file'='certs/client-truststore.p12';'client.tls.truststore.password'='group14trust'}
            if($role -eq 'Server'){$values['server.tls.keystore.file']='certs/server-keystore.p12';$values['server.tls.keystore.password']='group14secret';$values['db.url']='jdbc:postgresql://127.0.0.1:'+$pgPort+'/'+$Database;$values['db.user']='preflight';$values['db.password']=$password}
            Write-Config -Path (Join-Path (Join-Path $extracted $role) 'config.properties') -Values $values
        }
    }
    $jarHashes=@{};foreach($role in 'Server','User'){$jarHashes[$role]=(Get-FileHash -LiteralPath (Join-Path (Join-Path $extracted $role) "Chat$role.jar")).Hash}
    Set-RuntimeConfig $database
    if($AllowLiveServices){. (Join-Path $root 'release/server-secret-store.ps1');$null=Import-ChatServerSecrets -Required}
    & (Join-Path $PSScriptRoot 'verify-rc-services.ps1') -Extracted $extracted -Checks $checks -Evidence (Join-Path $evidence 'services') -AllowLiveServices:$AllowLiveServices -UseFixtureProviders:$UseFixtureProviders -CheckStaleCallbacks:$CheckStaleCallbacks -CheckMailFailure:$CheckMailFailure
    $lines=@(('Runtime ref: '+$RuntimeRef),('Provider mode: '+$(if($UseFixtureProviders){'fixture'}else{'live'})),$(if($CheckStaleCallbacks){'PASS separate RC Server/User JVMs; seven fixture generations (one failure), five AI negative scenarios, one accepted fixture reset'}else{'PASS separate RC Server/User JVMs; bounded two generation requests and one accepted reset submission'}),'LIMIT private test assembler delegates RC ServerMain; production executable startup covered by full RC suite','LIMIT inbox receipt requires separate human confirmation')
    if($CheckMailFailure){$lines+='PASS one injected fixture mail failure: disabled pending/old credentials and session preserved; no real mail'}
    foreach($role in 'User','Server'){
        if((Get-FileHash -LiteralPath $zipPaths[$role]).Hash -ne $initialHashes[$role]){throw 'ZIP mutated'}
        if((Get-FileHash -LiteralPath (Join-Path (Join-Path $extracted $role) "Chat$role.jar")).Hash -ne $jarHashes[$role]){throw 'JAR mutated'}
        $lines+=('ZIP '+$role+' SHA256 '+$initialHashes[$role]);$lines+=('JAR '+$role+' SHA256 '+$jarHashes[$role])
    }
    $lines|Set-Content -LiteralPath (Join-Path $evidence 'result.txt') -Encoding utf8;$lines
} finally {
    foreach($child in $children){Stop-Child $child}
    if(Test-Path -LiteralPath (Join-Path $data 'postmaster.pid')){& $pgctl -D $data -m fast -w stop}
    foreach($role in $configTemplates.Keys){[IO.File]::WriteAllText((Join-Path (Join-Path $extracted $role) 'config.properties'),$configTemplates[$role],[Text.UTF8Encoding]::new($false))}
    if(Test-Path -LiteralPath $passwordFile){Remove-Item -LiteralPath $passwordFile}
    foreach($n in $savedEnvironment.Keys){[Environment]::SetEnvironmentVariable($n,$savedEnvironment[$n],'Process')}
}
