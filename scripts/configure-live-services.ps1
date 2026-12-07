#requires -Version 5.1
<# Interactive local setup. Never pass credentials as command-line arguments. #>
[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'

function Save-Setting([string]$Name, [string]$Value) {
    if ([string]::IsNullOrWhiteSpace($Value)) { throw "$Name cannot be empty." }
    [Environment]::SetEnvironmentVariable($Name, $Value, 'User')
    [Environment]::SetEnvironmentVariable($Name, $Value, 'Process')
}
function Read-Secret([string]$Prompt) {
    $secure = Read-Host $Prompt -AsSecureString
    try { return [Net.NetworkCredential]::new('', $secure).Password }
    finally { $secure.Dispose() }
}

Write-Host 'Local Windows user environment setup; credentials are not written to the repository.'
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
        $page = Invoke-RestMethod -Uri $uri -Headers @{ 'x-goog-api-key' = $key } -TimeoutSec 20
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
Write-Host 'Saved local configuration. SMTP delivery and Gemini generation still require live acceptance checks.'
Write-Host 'Existing server processes must be restarted with the updated environment.'
