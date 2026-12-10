#requires -Version 5.1
$ErrorActionPreference='Stop'
$root=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
. (Join-Path $root 'release/server-secret-store.ps1')
$work=Join-Path $root ('target/secret-check-'+[guid]::NewGuid().ToString('N'))
$store=Join-Path $work 'ServerSecrets/server-secrets.json'
$checks=0
function Assert([bool]$Ok,[string]$Why){if(-not $Ok){throw $Why};$script:checks++}
$settings=@{CHAT_SMTP_HOST='smtp.example.test';CHAT_SMTP_PORT='587';CHAT_SMTP_USER='fixture@example.test';CHAT_TEST_INBOX='fixture@example.test';CHAT_LLM_MODEL='fixture-model';CHAT_SMTP_PASSWORD=('fixture-password-'+[guid]::NewGuid());CHAT_LLM_KEY=('fixture-key-'+[guid]::NewGuid())}
$previous=@{};foreach($name in @($settings.Keys)+@('CHAT_SERVER_SECRET_STORE')){$previous[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
try{
    $null=Save-ChatServerSecrets -Settings $settings -Path $store
    $raw=[IO.File]::ReadAllText($store)
    foreach($name in 'CHAT_SMTP_PASSWORD','CHAT_LLM_KEY'){Assert (-not $raw.Contains($settings[$name])) 'Store must not contain plaintext secret'}
    foreach($path in @($store,(Split-Path $store -Parent))){
        $acl=Get-Acl -LiteralPath $path
        Assert $acl.AreAccessRulesProtected 'Store ACL must not inherit broad access'
        $allowed=@([Security.Principal.WindowsIdentity]::GetCurrent().User.Value,'S-1-5-18')
        foreach($rule in $acl.Access){Assert ($rule.IdentityReference.Translate([Security.Principal.SecurityIdentifier]).Value -in $allowed) 'Only current user and SYSTEM have store access'}
    }
    $null=Import-ChatServerSecrets -Path $store -Required
    foreach($name in $settings.Keys){Assert ([Environment]::GetEnvironmentVariable($name,'Process') -eq $settings[$name]) 'DPAPI roundtrip must preserve configured value'}
    $null=Save-ChatServerSecrets -Settings $settings -Path $store
    Assert (Test-Path -LiteralPath (Join-Path (Split-Path $store) 'server-secrets.previous.json')) 'Atomic replacement retains encrypted previous copy'
    $record=$raw|ConvertFrom-Json;$record.protected.CHAT_LLM_KEY='not-a-DPAPI-value'
    [IO.File]::WriteAllText($store,($record|ConvertTo-Json -Depth 4))
    $env:CHAT_SMTP_HOST='sentinel-before-corrupt-import';$failed=$false
    try{$null=Import-ChatServerSecrets -Path $store -Required}catch{$failed=$true}
    Assert $failed 'Corrupt secret must fail closed'
    Assert ($env:CHAT_SMTP_HOST -eq 'sentinel-before-corrupt-import') 'Failed import must not partially mutate environment'
    $failed=$false;try{$null=Get-ChatSecretStorePath (Join-Path $work 'wrong.json')}catch{$failed=$true};Assert $failed 'Reject ambiguous store location'
    $metadata=$raw|ConvertFrom-Json;$metadata.settings.CHAT_SMTP_PORT='invalid'
    [IO.File]::WriteAllText($store,($metadata|ConvertTo-Json -Depth 4))
    $failed=$false;try{$null=Import-ChatServerSecrets -Path $store -Required}catch{$failed=$true};Assert $failed 'Invalid metadata must fail before environment mutation'
    $junctionParent=Join-Path $work 'junction';New-Item -ItemType Directory -Path $junctionParent|Out-Null
    $junction=Join-Path $junctionParent 'ServerSecrets'
    New-Item -ItemType Junction -Path $junction -Target (Split-Path $store -Parent)|Out-Null
    $failed=$false;try{$null=Get-ChatSecretStorePath (Join-Path $junction 'server-secrets.json')}catch{$failed=$true};Assert $failed 'Store must reject a real Windows junction'
    $null=Save-ChatServerSecrets -Settings $settings -Path $store
    $javaHome=if($env:JAVA_HOME){$env:JAVA_HOME}else{'C:/Program Files/Microsoft/jdk-21.0.12.101-hotspot'}
    $source=@'
public class EnvCanary {
 public static void main(String[] args) {
  boolean server=args.length>0 && args[0].equals("server");
  for(String name:new String[]{"CHAT_LLM_KEY","CHAT_SMTP_PASSWORD"}) {
   String value=System.getenv(name);
   if(server ? value==null || !value.startsWith("fixture-") : value!=null) throw new AssertionError("Secret process boundary failed");
  }
  if(!server && System.getenv("CHAT_SERVER_SECRET_STORE")!=null)throw new AssertionError("Client inherited store path");
  System.out.println("PASS actual role launcher process boundary");
 }
}
'@
    [IO.File]::WriteAllText((Join-Path $work 'EnvCanary.java'),$source)
    & (Join-Path $javaHome 'bin/javac.exe') --release 21 -d $work (Join-Path $work 'EnvCanary.java')
    if($LASTEXITCODE -ne 0){throw 'Canary compile failed'}
    foreach($role in 'User','Admin','Server'){
        $folder=Join-Path $work $role;New-Item -ItemType Directory -Path $folder|Out-Null
        & (Join-Path $javaHome 'bin/jar.exe') --create --file (Join-Path $folder ('Chat'+$role+'.jar')) --main-class EnvCanary -C $work EnvCanary.class
        if($LASTEXITCODE -ne 0){throw 'Canary jar failed'}
        Copy-Item -LiteralPath (Join-Path $root ('release/run-'+$role.ToLower()+'.bat')) -Destination $folder
        if($role -eq 'Server'){foreach($helper in 'run-server.ps1','server-secret-store.ps1'){Copy-Item -LiteralPath (Join-Path $root ('release/'+$helper)) -Destination $folder}}
        $env:CHAT_LLM_KEY=$settings.CHAT_LLM_KEY;$env:CHAT_SMTP_PASSWORD=$settings.CHAT_SMTP_PASSWORD;$env:CHAT_SERVER_SECRET_STORE=$store
        $bat=Join-Path $folder ('run-'+$role.ToLower()+'.bat')
        if($role -eq 'Server'){& $bat server}else{& $bat}
        Assert ($LASTEXITCODE -eq 0) ('Actual '+$role+' launcher succeeds')
        Assert ($env:CHAT_LLM_KEY -eq $settings.CHAT_LLM_KEY) 'Launcher leaves parent environment intact'
    }
    Write-Output "PASS ServerSecretCheck: $checks checks (DPAPI, ACL, corruption, atomic replacement, real launcher child JVMs)"
}finally{foreach($name in $previous.Keys){[Environment]::SetEnvironmentVariable($name,$previous[$name],'Process')};$settings.Clear()}
