#requires -Version 5.1
<# Interactive local setup. Never pass credentials as command-line arguments. #>
[CmdletBinding()]
param([switch]$MigrateUserSettings)
$ErrorActionPreference = 'Stop'

. (Join-Path $PSScriptRoot '../release/server-secret-store.ps1')
$settings=@{}
function Save-Setting([string]$Name,[string]$Value){
    if([string]::IsNullOrWhiteSpace($Value)){throw "$Name cannot be empty."}
    $settings[$Name]=$Value
}
if($MigrateUserSettings){
    foreach($name in @('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_TEST_INBOX','CHAT_SMTP_PASSWORD','CHAT_LLM_KEY','CHAT_LLM_MODEL')){
        $settings[$name]=[Environment]::GetEnvironmentVariable($name,'User')
    }
    $null=Save-ChatServerSecrets -Settings $settings
    $settings.Clear()
    Write-Host 'Copied legacy settings to the Windows-protected Server store. Legacy settings remain until live verification succeeds.'
    exit 0
}
function Read-Secret([string]$Prompt) {
    $secure = Read-Host $Prompt -AsSecureString
    try { return [Net.NetworkCredential]::new('', $secure).Password }
    finally { $secure.Dispose() }
}

Write-Host 'Windows-protected Server store setup; secret values are encrypted for this Windows account.'
Write-Host 'For Gmail use an App Password, not your normal Google password.'
$sender = (Read-Host 'SMTP sender email').Trim()
if ($sender -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$') { throw 'Enter a valid sender email.' }
$smtpPassword = Read-Secret 'Gmail App Password (hidden input)'
Save-Setting 'CHAT_SMTP_HOST' 'smtp.gmail.com'
Save-Setting 'CHAT_SMTP_PORT' '587'
Save-Setting 'CHAT_SMTP_USER' $sender
Save-Setting 'CHAT_SMTP_PASSWORD' ($smtpPassword -replace '\s', '')
$smtpPassword = $null
$inbox = (Read-Host 'Test inbox to receive reset emails (Enter = sender email)').Trim()
if (-not $inbox) { $inbox = $sender }
if ($inbox -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$') { throw 'Enter a valid test inbox.' }
Save-Setting 'CHAT_TEST_INBOX' $inbox

$key = Read-Secret 'Gemini API key (hidden input)'
Save-Setting 'CHAT_LLM_KEY' $key
Write-Host 'Looking up models available to this API key; no generation request is made.'
try {
    $uri = 'https://generativelanguage.googleapis.com/v1beta/models?pageSize=100'
    $models = @()
    do {
        $page = Invoke-RestMethod -Uri $uri -Headers @{ 'x-goog-api-key' = $key } -TimeoutSec 20 -MaximumRedirection 0
        $models += @($page.models | Where-Object { $_.supportedGenerationMethods -contains 'generateContent' })
        $uri = if ($page.nextPageToken) {
            'https://generativelanguage.googleapis.com/v1beta/models?pageSize=100&pageToken=' + [Uri]::EscapeDataString($page.nextPageToken)
        } else { $null }
    } while ($uri)
    $models | ForEach-Object { Write-Host ($_.name -replace '^models/', '') }
} catch {
    Write-Host 'Could not list models. Check the API key/project access and choose an available text model in Google AI Studio.'
} finally { $key = $null }
$model = (Read-Host 'Exact text model ID to use (without models/)').Trim() -replace '^models/', ''
if ($model -notmatch '^[A-Za-z0-9._-]{1,100}$') { throw 'Invalid model ID.' }
Save-Setting 'CHAT_LLM_MODEL' $model
$null=Save-ChatServerSecrets -Settings $settings
$settings.Clear()
Write-Host 'Saved protected Server configuration. SMTP delivery and Gemini generation still require live acceptance checks.'
Write-Host 'Restart the Server using release/run-server.bat. User and Admin launchers do not load this store.'
