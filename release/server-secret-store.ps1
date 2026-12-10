#requires -Version 5.1
# Resolve the built-in module for this PowerShell runtime, even when launched by cmd from pwsh.
Import-Module (Join-Path $PSHOME 'Modules/Microsoft.PowerShell.Security/Microsoft.PowerShell.Security.psd1') -ErrorAction Stop
# Windows DPAPI CurrentUser store. Only the Server launcher imports plaintext into its child process.
function Get-ChatSecretStorePath {
    param([string]$Path)
    if([Environment]::OSVersion.Platform -ne [PlatformID]::Win32NT){throw 'This secret store requires Windows DPAPI. Use process-scoped secrets on other platforms.'}
    if(-not $Path){$Path=$env:CHAT_SERVER_SECRET_STORE}
    if(-not $Path){$Path=Join-Path $env:LOCALAPPDATA 'Group14Chat/ServerSecrets/server-secrets.json'}
    $full=[IO.Path]::GetFullPath($Path);$directory=[IO.Path]::GetDirectoryName($full)
    if([IO.Path]::GetFileName($full) -ne 'server-secrets.json' -or [IO.Path]::GetFileName($directory) -ne 'ServerSecrets'){
        throw 'Use server-secrets.json inside a dedicated ServerSecrets directory.'
    }
    $check=$directory
    while($check){
        if(Test-Path -LiteralPath $check){if((Get-Item -LiteralPath $check -Force).Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'Secret store must not traverse reparse points.'}}
        $check=[IO.Path]::GetDirectoryName($check)
    }
    if((Test-Path -LiteralPath $full) -and ((Get-Item -LiteralPath $full -Force).Attributes -band [IO.FileAttributes]::ReparsePoint)){throw 'Secret store must not be a reparse point.'}
    return $full
}
function Set-ChatStoreAcl {
    param([string]$Path,[switch]$Directory)
    $sid=[Security.Principal.WindowsIdentity]::GetCurrent().User
    $system=[Security.Principal.SecurityIdentifier]::new('S-1-5-18')
    # Change the DACL only; Set-Acl can request SACL privileges on some Windows hosts.
    $rights=if($Directory){'(OI)(CI)F'}else{'F'}
    & icacls.exe $Path /inheritance:r /grant:r (('*'+$sid.Value)+':'+$rights) ('*S-1-5-18:'+ $rights) /q | Out-Null
    if($LASTEXITCODE -ne 0){throw 'Cannot restrict the Server store ACL.'}
    $allowed=@($sid.Value,$system.Value)
    foreach($rule in (Get-Acl -LiteralPath $Path).Access){
        $other=$rule.IdentityReference.Translate([Security.Principal.SecurityIdentifier]).Value
        if($other -notin $allowed){
            & icacls.exe $Path /remove ('*'+$other) /q | Out-Null
            if($LASTEXITCODE -ne 0){throw 'Cannot remove broad Server store access.'}
        }
    }
}
function Save-ChatServerSecrets {
    param([Parameter(Mandatory=$true)][hashtable]$Settings,[string]$Path)
    $full=Get-ChatSecretStorePath $Path;$directory=[IO.Path]::GetDirectoryName($full)
    $public=@('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_TEST_INBOX','CHAT_LLM_MODEL')
    $private=@('CHAT_SMTP_PASSWORD','CHAT_LLM_KEY')
    foreach($name in $public+$private){if([string]::IsNullOrWhiteSpace([string]$Settings[$name])){throw "Missing setting: $name"}}
    if($Settings['CHAT_LLM_MODEL'] -notmatch '^[A-Za-z0-9._-]{1,100}$'){throw 'Invalid model ID.'}
    $port=0;if(-not [int]::TryParse([string]$Settings['CHAT_SMTP_PORT'],[ref]$port) -or $port -lt 1 -or $port -gt 65535){throw 'Invalid SMTP port.'}
    $record=@{version=1;settings=@{};protected=@{}}
    foreach($name in $public){$record.settings[$name]=[string]$Settings[$name]}
    foreach($name in $private){
        $secure=ConvertTo-SecureString ([string]$Settings[$name]) -AsPlainText -Force
        try{$record.protected[$name]=ConvertFrom-SecureString $secure}finally{$secure.Dispose()}
    }
    New-Item -ItemType Directory -Path $directory -Force | Out-Null
    Set-ChatStoreAcl -Path $directory -Directory
    $temporary=Join-Path $directory ('store-'+[guid]::NewGuid().ToString('N')+'.tmp')
    if(-not [IO.Path]::GetFullPath($temporary).StartsWith($directory+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'Secret temporary file escaped its directory.'}
    try{
        [IO.File]::WriteAllText($temporary,($record|ConvertTo-Json -Depth 4),[Text.UTF8Encoding]::new($false))
        Set-ChatStoreAcl -Path $temporary
        if(Test-Path -LiteralPath $full){[IO.File]::Replace($temporary,$full,(Join-Path $directory 'server-secrets.previous.json'))}
        else{[IO.File]::Move($temporary,$full)}
        Set-ChatStoreAcl -Path $full
    }finally{if(Test-Path -LiteralPath $temporary){Remove-Item -LiteralPath $temporary -Force}}
    return $full
}
function Import-ChatServerSecrets {
    param([string]$Path,[switch]$Required)
    $full=Get-ChatSecretStorePath $Path
    if(-not (Test-Path -LiteralPath $full)){if($Required){throw 'Configure the local Server secret store first.'};return $false}
    $values=@{}
    try{
        $record=[IO.File]::ReadAllText($full)|ConvertFrom-Json
        if($record.version -ne 1){throw 'Unsupported store version.'}
        foreach($name in @('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_TEST_INBOX','CHAT_LLM_MODEL')){
            $value=[string]$record.settings.$name;if([string]::IsNullOrWhiteSpace($value)){throw 'Invalid metadata.'};$values[$name]=$value
        }
        $port=0
        if($values['CHAT_LLM_MODEL'] -notmatch '^[A-Za-z0-9._-]{1,100}$' -or -not [int]::TryParse($values['CHAT_SMTP_PORT'],[ref]$port) -or $port -lt 1 -or $port -gt 65535){throw 'Invalid metadata.'}
        foreach($name in @('CHAT_SMTP_PASSWORD','CHAT_LLM_KEY')){
            $secure=ConvertTo-SecureString ([string]$record.protected.$name)
            try{$value=[Net.NetworkCredential]::new('',$secure).Password;if([string]::IsNullOrWhiteSpace($value)){throw 'Empty secret.'};$values[$name]=$value}
            finally{$secure.Dispose()}
        }
    }catch{throw 'Cannot read/decrypt the Server store for this Windows account. Reconfigure it locally.'}
    # No environment is changed until every field has been decrypted and validated.
    foreach($name in $values.Keys){[Environment]::SetEnvironmentVariable($name,$values[$name],'Process')}
    $values.Clear();$value=$null
    return $true
}
