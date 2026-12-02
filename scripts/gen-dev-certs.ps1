# Tao lai chung chi TLS tu ky cho moi truong dev/demo.
# certs/server-keystore.p12: khoa rieng cua server, chi dat o may chay server.
# certs/client-truststore.p12: chi chua chung chi cong khai, phat cho client.
param(
    [string]$OutDir = (Join-Path $PSScriptRoot '..\certs'),
    [string]$KeystorePassword = 'group14secret',
    [string]$TruststorePassword = 'group14trust',
    [string]$San = 'dns:localhost,ip:127.0.0.1'
)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$keystore = Join-Path $OutDir 'server-keystore.p12'
$truststore = Join-Path $OutDir 'client-truststore.p12'
$cer = Join-Path $OutDir 'server.cer'
Remove-Item -Force -ErrorAction SilentlyContinue $keystore, $truststore, $cer

keytool -genkeypair -alias chatserver -keyalg RSA -keysize 2048 -validity 825 `
    -dname 'CN=localhost, OU=FIT, O=HCMUS, L=HCMC, ST=HCMC, C=VN' -ext "SAN=$San" `
    -storetype PKCS12 -keystore $keystore -storepass $KeystorePassword
if ($LASTEXITCODE) { exit $LASTEXITCODE }
keytool -exportcert -alias chatserver -keystore $keystore -storepass $KeystorePassword -file $cer
if ($LASTEXITCODE) { exit $LASTEXITCODE }
keytool -importcert -noprompt -alias chatserver -file $cer `
    -storetype PKCS12 -keystore $truststore -storepass $TruststorePassword
if ($LASTEXITCODE) { exit $LASTEXITCODE }
Remove-Item -Force $cer
Write-Host "Da tao $keystore va $truststore (SAN=$San)"
