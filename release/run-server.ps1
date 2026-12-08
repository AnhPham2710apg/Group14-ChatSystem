#requires -Version 5.1
[CmdletBinding()]
param([Parameter(ValueFromRemainingArguments=$true)][string[]]$ServerArguments)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'server-secret-store.ps1')
$names=@('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_SMTP_PASSWORD','CHAT_TEST_INBOX','CHAT_LLM_KEY','CHAT_LLM_MODEL','CHAT_LLM_ENDPOINT')
$previous=@{};foreach($name in $names){$previous[$name]=[Environment]::GetEnvironmentVariable($name,'Process')}
Push-Location $PSScriptRoot
try{
    $null=Import-ChatServerSecrets
    # Production factory validates the fixed Google HTTPS route, even if an operator supplies an override.
    $java=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin/java.exe'}else{'java'}
    & $java -jar (Join-Path $PSScriptRoot 'ChatServer.jar') @ServerArguments
    $result=$LASTEXITCODE
}finally{
    foreach($name in $previous.Keys){[Environment]::SetEnvironmentVariable($name,$previous[$name],'Process')}
    Pop-Location
}
exit $result
