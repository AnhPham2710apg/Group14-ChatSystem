[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$Extracted,[Parameter(Mandatory=$true)][string]$Checks,[Parameter(Mandatory=$true)][string]$Evidence,[switch]$AllowLiveServices,[switch]$UseFixtureProviders,[switch]$CheckStaleCallbacks,[switch]$CheckMailFailure)
$ErrorActionPreference='Stop'
if($CheckStaleCallbacks -and (-not $UseFixtureProviders -or $AllowLiveServices)){throw 'Stale callback checks require fixture providers only; live mode is forbidden'}
if($CheckMailFailure -and (-not $UseFixtureProviders -or $AllowLiveServices)){throw 'Mail failure checks require fixture providers only; live mode is forbidden'}
if($AllowLiveServices -eq $UseFixtureProviders){throw 'Choose exactly one of UseFixtureProviders or explicitly authorized AllowLiveServices'}
if($AllowLiveServices){foreach($name in 'CHAT_LLM_KEY','CHAT_SMTP_PASSWORD','CHAT_TEST_INBOX'){if([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name,'Process'))){throw 'Import Server secrets in the test process before the explicitly authorized live run'}}}
$mode=if($CheckStaleCallbacks -and $CheckMailFailure){'fixture-stale-mail-failure'}elseif($CheckMailFailure){'fixture-mail-failure'}elseif($CheckStaleCallbacks){'fixture-stale'}elseif($UseFixtureProviders){'fixture'}else{'live'}
$java=Join-Path $env:JAVA_HOME 'bin/java.exe';$serverFolder=Join-Path $Extracted 'Server';$userFolder=Join-Path $Extracted 'User'
New-Item -ItemType Directory -Path $Evidence -Force|Out-Null
if(-not ('RcPrivateServiceBridge' -as [type])){Add-Type -Path (Join-Path $PSScriptRoot 'checks/PrivateServiceBridge.cs')}
$cpServer=(Join-Path $serverFolder 'ChatServer.jar')+';'+(Join-Path $serverFolder 'lib/*')+';'+$Checks
$cpUser=(Join-Path $userFolder 'ChatUser.jar')+';'+(Join-Path $userFolder 'lib/*')+';'+$Checks
$userConfig=Join-Path $userFolder 'config.properties';$template=[IO.File]::ReadAllText($userConfig)
$server=$null;$user=$null
try {
    $server=[RcPrivateServiceBridge]::Start($java,('-cp "'+$cpServer+'" ReleaseServicesServer '+$mode),$serverFolder,$true)
    $portLine=$server.StandardOutput.ReadLineAsync()
    if(-not $portLine.Wait(30000)){throw 'Server bridge startup watchdog'}
    $port=0;if(-not [int]::TryParse($portLine.Result,[ref]$port) -or $port -lt 1 -or $port -gt 65535){throw 'Server bridge did not supply a valid public port'}
    [IO.File]::WriteAllText($userConfig,([regex]::Replace($template,'(?m)^server\.port=.*$',('server.port='+$port))),[Text.UTF8Encoding]::new($false))
    $user=[RcPrivateServiceBridge]::Start($java,('-cp "'+$cpUser+'" ReleaseServicesUiCheck '+$mode+' "'+$Evidence+'"'),$userFolder,$false)
    [RcPrivateServiceBridge]::Finish($server,$user,$Evidence)
    Write-Output ('Service processes: Server='+$server.Id+'; User='+$user.Id)
    Get-Content -LiteralPath (Join-Path $Evidence 'services-user.out')
    Write-Output ('PASS services RC: mode='+$mode+'; Server/User role JARs in separate JVMs; private IPC never logged; inbox receipt remains separate')
} finally {
    if($null -ne $user -and -not $user.HasExited){$user.Kill();$user.WaitForExit()}
    if($null -ne $server -and -not $server.HasExited){$server.Kill();$server.WaitForExit()}
    [IO.File]::WriteAllText($userConfig,$template,[Text.UTF8Encoding]::new($false))
}
