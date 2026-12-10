#requires -Version 5.1
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$PostgresBin,
    [string]$MavenCommand='mvn',
    [switch]$SkipBuild,
    [switch]$SkipUi
)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'psql-native.ps1')
$root=(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$windowsHost=[Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT
$suffix=if($windowsHost){'.exe'}else{''}
$comparison=if($windowsHost){[StringComparison]::OrdinalIgnoreCase}else{[StringComparison]::Ordinal}
$evidence=Join-Path $root ('dist/preflight-'+[guid]::NewGuid().ToString('N'))
$distPrefix=[IO.Path]::GetFullPath((Join-Path $root 'dist')).TrimEnd([IO.Path]::DirectorySeparatorChar)+[IO.Path]::DirectorySeparatorChar
if(-not [IO.Path]::GetFullPath($evidence).StartsWith($distPrefix,$comparison)){throw 'Evidence path escaped dist.'}
New-Item -ItemType Directory -Path $evidence | Out-Null
$java=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME ('bin/java'+$suffix)}else{(Get-Command java -ErrorAction Stop).Source}
$jdkBin=Split-Path $java
$javac=Join-Path $jdkBin ('javac'+$suffix)
$jdeps=Join-Path $jdkBin ('jdeps'+$suffix)
$psql=Join-Path $PostgresBin ('psql'+$suffix)
$pgctl=Join-Path $PostgresBin ('pg_ctl'+$suffix)
$dump=Join-Path $PostgresBin ('pg_dump'+$suffix)
$restore=Join-Path $PostgresBin ('pg_restore'+$suffix)
$data=Join-Path $evidence 'pgdata'
$passwordFile=Join-Path $evidence 'pg-password.tmp'
$serverProcess=$null
$children=[Collections.Generic.List[Diagnostics.Process]]::new()
$configTemplates=@{}
$savedEnvironment=@{}
$names=@('PGHOST','PGPORT','PGUSER','PGPASSWORD','PGDATABASE','CHAT_SMTP_HOST','CHAT_SMTP_USER','CHAT_SMTP_PASSWORD','CHAT_LLM_KEY','CHAT_LLM_MODEL','CHAT_LLM_ENDPOINT')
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
    $process=Start-Process @parameters;$null=$process.Handle;$children.Add($process);return $process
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
    if((& $javac -version 2>&1|Out-String) -notmatch 'javac 21(?:\.|\s)'){throw 'JDK21 required.'}
    if((& (Join-Path $PostgresBin ('postgres'+$suffix)) --version|Out-String) -notmatch 'PostgreSQL\) 16\.') {throw 'PostgreSQL16 required.'}
    foreach($name in $names|Where-Object{$_ -like 'CHAT_*'}){[Environment]::SetEnvironmentVariable($name,$null,'Process')}
    $raw=Join-Path $evidence 'staging'
    & (Join-Path $PSScriptRoot 'package-release.ps1') -OutDir $raw -MavenCommand $MavenCommand -SkipBuild:$SkipBuild *> (Join-Path $evidence 'package-build.log')
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $extracted=Join-Path $evidence 'extracted'
    $archives=@()
    foreach($role in 'Server','User','Admin'){
        $folder=Join-Path $evidence ('roles/'+$role);New-Item -ItemType Directory -Path $folder -Force|Out-Null
        Copy-Item -LiteralPath (Join-Path $raw "Chat$role.jar") -Destination $folder
        Copy-Item -LiteralPath (Join-Path $raw 'lib') -Destination $folder -Recurse
        New-Item -ItemType Directory -Path (Join-Path $folder 'certs')|Out-Null
        $configuration=[ordered]@{'server.host'='localhost';'server.port'='8814';'server.tls.enabled'='true';'client.tls.truststore.file'='certs/client-truststore.p12';'client.tls.truststore.password'='group14trust'}
        Copy-Item -LiteralPath (Join-Path $raw 'certs/client-truststore.p12') -Destination (Join-Path $folder 'certs')
        if($role -eq 'Server'){
            $configuration['server.tls.keystore.file']='certs/server-keystore.p12';$configuration['server.tls.keystore.password']='group14secret'
            $configuration['db.url']='jdbc:postgresql://localhost:5432/chat_system_group14';$configuration['db.user']='postgres';$configuration['db.password']='CHANGE_ME'
            Copy-Item -LiteralPath (Join-Path $raw 'certs/server-keystore.p12') -Destination (Join-Path $folder 'certs')
        }
        Write-Config -Path (Join-Path $folder 'config.properties') -Values $configuration
        Copy-Item -LiteralPath (Join-Path $raw ('run-'+$role.ToLower()+'.bat')) -Destination $folder
        if($role -eq 'Server'){foreach($helper in 'run-server.ps1','server-secret-store.ps1'){Copy-Item -LiteralPath (Join-Path $raw $helper) -Destination $folder}}
        [IO.File]::WriteAllText((Join-Path $folder 'PREFLIGHT.txt'),'Preflight only. Regular chat and E2EE API/client crypto are integrated. Full E2EE UserApp multi-process, live services on final RC and independent review remain pending.')
        foreach($helper in 'run-server.ps1','server-secret-store.ps1'){
            if((Test-Path -LiteralPath (Join-Path $folder $helper)) -ne ($role -eq 'Server')){throw 'Server secret helper role boundary failed'}
        }
        $jarPath=Join-Path $folder "Chat$role.jar"
        $zip=[IO.Compression.ZipFile]::OpenRead($jarPath)
        try{
            $entries=@($zip.Entries|ForEach-Object FullName)
            if(@($entries|Where-Object{$_ -match '\.p12$|(^|/)config.properties$'}).Count){throw "$role JAR embeds config/certificates"}
            if($role -ne 'Server' -and @($entries|Where-Object{$_ -like 'com/group14/server/*'}).Count){throw 'Client JAR contains server application'}
            if($role -eq 'Server' -and @($entries|Where-Object{$_ -match '^com/group14/(user|admin|preview|common/ui)/'}).Count){throw 'Server JAR contains presentation classes'}
        }finally{$zip.Dispose()}
        if($role -ne 'Server'){
            if(Test-Path -LiteralPath (Join-Path $folder 'certs/server-keystore.p12')){throw 'Client package contains server key'}
            if((Get-Content -LiteralPath (Join-Path $folder 'config.properties')) -match '^(db\.|mail\.|llm\.|server\.tls\.keystore\.)'){throw 'Client config contains server-only settings'}
        }
        $missing=& $jdeps --multi-release 21 --missing-deps --class-path (Join-Path $folder 'lib/*') $jarPath 2>&1
        $missing|Out-File -LiteralPath (Join-Path $evidence ('jdeps-'+$role+'.log')) -Encoding utf8
        if($LASTEXITCODE -ne 0 -or ($missing|Out-String).Trim()){throw "$role JAR has unresolved dependencies"}
        $archive=Join-Path $evidence ('Group14-'+$role+'-preflight.zip')
        [IO.Compression.ZipFile]::CreateFromDirectory($folder,$archive)
        $destination=Join-Path $extracted $role;[IO.Compression.ZipFile]::ExtractToDirectory($archive,$destination)
        $configTemplates[$role]=[IO.File]::ReadAllText((Join-Path $destination 'config.properties'))
        $archives+=Get-FileHash -LiteralPath $archive -Algorithm SHA256
    }
    $archives|ForEach-Object{ $_.Hash+'  '+[IO.Path]::GetFileName($_.Path)}|Set-Content -LiteralPath (Join-Path $evidence 'SHA256SUMS.txt')
    Write-Output 'PASS package boundaries, jdeps, role-only ZIP extraction and hashes'
    $checks=Join-Path $evidence 'checks';New-Item -ItemType Directory -Path $checks|Out-Null
    $clientClasspath=(Join-Path $extracted 'User/ChatUser.jar')+[IO.Path]::PathSeparator+(Join-Path $extracted 'User/lib/*')
    & $javac --release 21 -encoding UTF-8 -cp $clientClasspath -d $checks (Join-Path $PSScriptRoot 'checks/ReleaseApiCheck.java') (Join-Path $PSScriptRoot 'checks/ReleaseUiCheck.java') (Join-Path $PSScriptRoot 'checks/ReleaseDirectCheck.java') (Join-Path $PSScriptRoot 'checks/ReleaseM2Check.java') (Join-Path $PSScriptRoot 'checks/ReleaseGroupCheck.java') (Join-Path $PSScriptRoot 'checks/ReleaseE2eeCheck.java') (Join-Path $PSScriptRoot 'checks/ReleasePairUiCheck.java')
    if($LASTEXITCODE -ne 0){throw 'Packaged-client-only check compilation failed.'}
    $password=[guid]::NewGuid().ToString('N');[IO.File]::WriteAllText($passwordFile,$password,[Text.UTF8Encoding]::new($false))
    & (Join-Path $PostgresBin ('initdb'+$suffix)) -D $data -U preflight --pwfile=$passwordFile --auth=scram-sha-256 --encoding=UTF8 --locale=C --no-sync *> (Join-Path $evidence 'initdb.log')
    if($LASTEXITCODE -ne 0){throw 'Temporary initdb failed.'}
    $pgPort=Free-Port
    $startArgs=@('-D',('"'+$data+'"'),'-l',('"'+(Join-Path $evidence 'postgres.log')+'"'),'-o',('"-h 127.0.0.1 -p '+$pgPort+'"'),'-w','start')
    $startParameters=@{FilePath=$pgctl;ArgumentList=$startArgs;PassThru=$true;RedirectStandardOutput=(Join-Path $evidence 'pg-start.out');RedirectStandardError=(Join-Path $evidence 'pg-start.err')}
    if($windowsHost){$startParameters.WindowStyle='Hidden'}
    $pgStart=Start-Process @startParameters;$null=$pgStart.Handle;Wait-Child -Process $pgStart -Seconds 30 -Label 'PostgreSQL start'
    $env:PGHOST='127.0.0.1';$env:PGPORT=[string]$pgPort;$env:PGUSER='preflight';$env:PGPASSWORD=$password;$env:PGDATABASE='postgres'
    $prefix='pf_'+[guid]::NewGuid().ToString('N').Substring(0,10)
    & (Join-Path $PSScriptRoot 'verify-v2-release-db.ps1') -DatabasePrefix $prefix -EvidenceDir (Join-Path $evidence 'database') -Psql $psql -PgDump $dump -PgRestore $restore *> (Join-Path $evidence 'database-r03.log')
    foreach($database in @("${prefix}_fresh","${prefix}_empty","${prefix}_upgrade")){
        Run-Psql -PgArguments @('-d',$database,'-f',(Join-Path $PSScriptRoot 'checks/release-migration-check.sql'))
        Run-Psql -PgArguments @('-d',$database,'-f',(Join-Path $PSScriptRoot 'checks/group-history-interval-check.sql'))
    }
    Write-Output 'PASS R03 fresh/demo/upgrade/V1-backup-restore/rollback/rerun with migrations001-007'
    $serverFolder=Join-Path $extracted 'Server';$database=$prefix+'_fresh';$port=Free-Port
    function Set-RuntimeConfig([int]$Port,[string]$Database){
        foreach($role in 'Server','User','Admin'){
            $values=[ordered]@{'server.host'='localhost';'server.port'=[string]$Port;'server.tls.enabled'='true';'client.tls.truststore.file'='certs/client-truststore.p12';'client.tls.truststore.password'='group14trust'}
            if($role -eq 'Server'){$values['server.tls.keystore.file']='certs/server-keystore.p12';$values['server.tls.keystore.password']='group14secret';$values['db.url']='jdbc:postgresql://127.0.0.1:'+$pgPort+'/'+$Database;$values['db.user']='preflight';$values['db.password']=$password}
            Write-Config -Path (Join-Path (Join-Path $extracted $role) 'config.properties') -Values $values
        }
    }
    $jarHashes=@{};foreach($role in 'Server','User','Admin'){$jarHashes[$role]=(Get-FileHash -LiteralPath (Join-Path (Join-Path $extracted $role) "Chat$role.jar")).Hash}
    Set-RuntimeConfig -Port $port -Database $database
    $serverProcess=Start-Java -JavaArguments @('-jar',('"'+(Join-Path $serverFolder 'ChatServer.jar')+'"')) -Directory $serverFolder -Log (Join-Path $evidence 'server-main')
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('ping') -Label 'api-startup'
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('full') -Label 'api-full'
    $sync=Join-Path $evidence 'direct-sync';New-Item -ItemType Directory -Path $sync|Out-Null
    $userFolder=Join-Path $extracted 'User'
    $directClasspath=(Join-Path $userFolder 'ChatUser.jar')+[IO.Path]::PathSeparator+(Join-Path $userFolder 'lib/*')+[IO.Path]::PathSeparator+$checks
    $peer=Start-Java -JavaArguments @('-cp',('"'+$directClasspath+'"'),'ReleaseDirectCheck','peer',('"'+$sync+'"')) -Directory $userFolder -Log (Join-Path $evidence 'direct-peer')
    Client-Check -Role User -Class ReleaseDirectCheck -CheckArguments @('sender',('"'+$sync+'"')) -Label 'direct-sender'
    Wait-Child -Process $peer -Seconds 45 -Label 'direct-peer';Get-Content -LiteralPath (Join-Path $evidence 'direct-peer.out')
    if(-not $SkipUi){
        if(-not $windowsHost){throw 'Use SkipUi for a non-Windows classifier preflight.'}
        $pairSync=Join-Path $evidence 'pair-ui-sync';New-Item -ItemType Directory -Path $pairSync|Out-Null
        $uiPeer=Start-Java -JavaArguments @('-cp',('"'+$directClasspath+'"'),'ReleasePairUiCheck','peer',('"'+$pairSync+'"')) -Directory $userFolder -Log (Join-Path $evidence 'pair-ui-peer')
        Client-Check -Role User -Class ReleasePairUiCheck -CheckArguments @('sender',('"'+$pairSync+'"')) -Label 'pair-ui-sender'
        Wait-Child -Process $uiPeer -Seconds 45 -Label 'pair-ui-peer';Get-Content -LiteralPath (Join-Path $evidence 'pair-ui-peer.out')
    }
    # Independent fixtures share one loopback IP. Reset the Server's in-memory authentication budget between groups.
    Stop-Child $serverProcess
    $serverProcess=Start-Java -JavaArguments @('-jar',('"'+(Join-Path $serverFolder 'ChatServer.jar')+'"')) -Directory $serverFolder -Log (Join-Path $evidence 'server-role-smoke')
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('ping') -Label 'api-role-smoke-startup'
    Client-Check -Role User -Class ReleaseM2Check -CheckArguments @('full') -Label 'm2-full'
    Client-Check -Role User -Class ReleaseGroupCheck -CheckArguments @('full') -Label 'group-full'
    Client-Check -Role User -Class ReleaseE2eeCheck -CheckArguments @('full') -Label 'e2ee-full'
    if(-not $SkipUi){
        if(-not $windowsHost){throw 'Use SkipUi for a non-Windows classifier preflight.'}
        foreach($role in 'User','Admin'){
            $directory=Join-Path $extracted $role
            $entry=Start-Java -JavaArguments @('-jar',('"'+(Join-Path $directory "Chat$role.jar")+'"')) -Directory $directory -Log (Join-Path $evidence ('entry-'+$role))
            $watch=[Diagnostics.Stopwatch]::StartNew();while($watch.Elapsed.TotalSeconds -lt 5 -and -not $entry.HasExited){Start-Sleep -Milliseconds 100}
            if($entry.HasExited){throw "$role executable JAR exited during startup"};Stop-Child $entry
            Client-Check -Role $role -Class ReleaseUiCheck -CheckArguments @($role,('"'+(Join-Path $evidence ($role+'.png'))+'"')) -Label ('ui-'+$role)
        }
    }
    Stop-Child $serverProcess
    $backup=Join-Path $evidence 'v2-runtime.dump'
    $before=Fingerprint $database
    & $dump -w -Fc -f $backup $database
    if($LASTEXITCODE -ne 0){throw 'V2 backup failed'}
    $restored=$prefix+'_v2restore';Run-Psql -PgArguments @('-d','postgres','-c',('CREATE DATABASE '+$restored))
    & $restore -w --exit-on-error --single-transaction -d $restored $backup
    if($LASTEXITCODE -ne 0){throw 'V2 restore failed'}
    if((Fingerprint $restored) -ne $before){throw 'V2 restore changed data/auth-version/reset/ledger fingerprint'}
    $env:PGDATABASE=$restored;& (Join-Path $PSScriptRoot 'v2-db.ps1') -Mode Migrate -Psql $psql *> (Join-Path $evidence 'restored-rerun.log')
    if((Fingerprint $restored) -ne $before){throw 'Migration rerun changed restored data'}
    $newPort=Free-Port;Set-RuntimeConfig -Port $newPort -Database $restored
    $serverProcess=Start-Java -JavaArguments @('-jar',('"'+(Join-Path $serverFolder 'ChatServer.jar')+'"')) -Directory $serverFolder -Log (Join-Path $evidence 'server-restored')
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('ping') -Label 'api-new-port'
    Client-Check -Role User -Class ReleaseApiCheck -CheckArguments @('restored') -Label 'api-restored'
    Client-Check -Role User -Class ReleaseM2Check -CheckArguments @('restored') -Label 'm2-restored'
    Client-Check -Role User -Class ReleaseGroupCheck -CheckArguments @('restored') -Label 'group-restored'
    Client-Check -Role User -Class ReleaseE2eeCheck -CheckArguments @('restored') -Label 'e2ee-restored'
    foreach($role in 'Server','User','Admin'){if((Get-FileHash -LiteralPath (Join-Path (Join-Path $extracted $role) "Chat$role.jar")).Hash -ne $jarHashes[$role]){throw 'Configuration test rebuilt or changed a JAR'}}
    Write-Output 'PASS V2 backup/restore/fingerprint/rerun and external DB/port change without JAR rebuild'
    Write-Output "PASS release preflight; evidence $evidence"
} finally {
    foreach($child in $children){Stop-Child $child}
    if(Test-Path -LiteralPath (Join-Path $data 'postmaster.pid')){& $pgctl -D $data -m fast -w stop;if($LASTEXITCODE -ne 0){Write-Warning "Inspect preflight PostgreSQL: $data"}}
    foreach($role in $configTemplates.Keys){[IO.File]::WriteAllText((Join-Path (Join-Path $extracted $role) 'config.properties'),$configTemplates[$role],[Text.UTF8Encoding]::new($false))}
    if(Test-Path -LiteralPath $passwordFile){Remove-Item -LiteralPath $passwordFile}
    foreach($name in $savedEnvironment.Keys){[Environment]::SetEnvironmentVariable($name,$savedEnvironment[$name],'Process')}
}
