#requires -Version 5.1
[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$PostgresBin,
      [Parameter(Mandatory=$true)][string]$UserZip,
      [Parameter(Mandatory=$true)][string]$ServerZip,
      [string]$RuntimeRef='ebe5e0004a8174402b0949826f819cca664409b6')
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'psql-native.ps1')
$root=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$windowsHost=[Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT
$suffix=if($windowsHost){'.exe'}else{''}
$evidence=Join-Path $root ('dist/e2ee-userapp-rc-'+[guid]::NewGuid().ToString('N'))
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
$names=@('PGHOST','PGPORT','PGUSER','PGPASSWORD','PGDATABASE')+@((Get-ChildItem -LiteralPath Env:|Where-Object Name -match '^(CHAT_|JDBC_|JAVA_TOOL_OPTIONS$|JDK_JAVA_OPTIONS$|_JAVA_OPTIONS$)').Name)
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
    & $javac --release 21 -encoding UTF-8 -cp $cp -d $checks (Join-Path $PSScriptRoot 'checks/ReleaseApiCheck.java') (Join-Path $PSScriptRoot 'checks/ReleaseE2eePairUiCheck.java')
    if($LASTEXITCODE -ne 0){throw 'Packaged-only compilation failed'}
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
    & (Join-Path $PSScriptRoot 'v2-db.ps1') -Mode Fresh -Psql $psql *> (Join-Path $evidence 'schema.log')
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
    $serverProcess=Start-Java -JavaArguments @('-jar',('"'+(Join-Path $serverFolder 'ChatServer.jar')+'"')) -Directory $serverFolder -Log (Join-Path $evidence 'server-main')
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('ping') -Label 'startup'
    $sync=Join-Path $evidence 'sync';New-Item -ItemType Directory -Path $sync|Out-Null
    Client-Check -Role User -Class ReleaseE2eePairUiCheck -CheckArguments @('setup',('"'+$sync+'"')) -Label 'setup'
    function Start-Actor([string]$Mode,[string]$Store){
        return Start-Java -JavaArguments @(('-Dgroup14.device.home="'+(Join-Path $sync $Store)+'"'),'-cp',('"'+$cp+'"'),'ReleaseE2eePairUiCheck',$Mode,('"'+$sync+'"')) -Directory $userFolder -Log (Join-Path $evidence $Mode)
    }
    $owner=Start-Actor 'owner' 'store-owner'
    foreach($phase in 'member1','member2','member3'){
        $peer=Start-Actor $phase 'store-member';Wait-Child $peer 230 $phase
        Get-Content -LiteralPath (Join-Path $evidence ($phase+'.out'))
    }
    Wait-Child $owner 30 'owner';Get-Content -LiteralPath (Join-Path $evidence 'owner.out')
    Stop-Child $serverProcess
    $backup=Join-Path $evidence 'fixture.dump';$before=Fingerprint $database
    & $dump -w -Fc -f $backup $database
    if($LASTEXITCODE -ne 0){throw 'Backup failed'}
    $restored='rc_e2ee_restored';Run-Psql -PgArguments @('-d','postgres','-c',('CREATE DATABASE '+$restored))
    & $restore -w --exit-on-error --single-transaction -d $restored $backup
    if($LASTEXITCODE -ne 0){throw 'Restore failed'}
    if((Fingerprint $restored) -ne $before){throw 'Restore changed database fingerprint'}
    $env:PGDATABASE=$restored
    & (Join-Path $PSScriptRoot 'v2-db.ps1') -Mode Migrate -Psql $psql *> (Join-Path $evidence 'restore-migrate.log')
    if((Fingerprint $restored) -ne $before){throw 'Migration rerun changed restored data'}
    # Device stores are scoped to host:port, so retain the logical endpoint.
    Set-RuntimeConfig $restored
    $serverProcess=Start-Java -JavaArguments @('-jar',('"'+(Join-Path $serverFolder 'ChatServer.jar')+'"')) -Directory $serverFolder -Log (Join-Path $evidence 'server-restored')
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('ping') -Label 'restored-startup'
    $peer=Start-Actor 'restored' 'store-member';Wait-Child $peer 230 'restored';Get-Content -LiteralPath (Join-Path $evidence 'restored.out')
    $lines=@(('Runtime ref: '+$RuntimeRef),'PASS separate UserApp JVMs from identical extracted ZIP; no app source classpath','PASS authorized history; absence gap denied; creator-left; local store reopen; DB backup/restore/rerun','Restore retains original host:port; endpoint migration not claimed')
    foreach($role in 'User','Server'){
        if((Get-FileHash -LiteralPath $zipPaths[$role]).Hash -ne $initialHashes[$role]){throw 'ZIP mutated'}
        if((Get-FileHash -LiteralPath (Join-Path (Join-Path $extracted $role) "Chat$role.jar")).Hash -ne $jarHashes[$role]){throw 'JAR mutated'}
        $lines+=('ZIP '+$role+' SHA256 '+$initialHashes[$role]);$lines+=('JAR '+$role+' SHA256 '+$jarHashes[$role])
    }
    foreach($f in Get-ChildItem -LiteralPath $sync -Filter '*.pid'){$lines+=($f.Name+' '+(Get-Content -LiteralPath $f.FullName))}
    $lines|Set-Content -LiteralPath (Join-Path $evidence 'result.txt') -Encoding utf8
    $lines;Write-Output "PASS E2EE multi-JVM acceptance: $evidence"
} finally {
    foreach($child in $children){Stop-Child $child}
    if(Test-Path -LiteralPath (Join-Path $data 'postmaster.pid')){& $pgctl -D $data -m fast -w stop}
    foreach($role in $configTemplates.Keys){[IO.File]::WriteAllText((Join-Path (Join-Path $extracted $role) 'config.properties'),$configTemplates[$role],[Text.UTF8Encoding]::new($false))}
    if(Test-Path -LiteralPath $passwordFile){Remove-Item -LiteralPath $passwordFile}
    foreach($n in $savedEnvironment.Keys){[Environment]::SetEnvironmentVariable($n,$savedEnvironment[$n],'Process')}
}