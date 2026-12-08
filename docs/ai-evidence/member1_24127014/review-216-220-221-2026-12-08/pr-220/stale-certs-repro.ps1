# Run on exact head 94653f2 after Maven release package. Synthetic marker only.
$case = Join-Path (Get-Location) 'target/review-stale-certs'
New-Item -ItemType Directory -Force (Join-Path $case 'certs') | Out-Null
Set-Content -LiteralPath (Join-Path $case 'certs/private-local-store.p12') -Value 'SYNTHETIC REVIEW MARKER - NO CREDENTIAL'
& ./scripts/package-release.ps1 -OutDir $case -SkipBuild
Get-ChildItem (Join-Path $case 'certs') | Select-Object Name
# Actual: success, client-truststore.p12 + server-keystore.p12 + private-local-store.p12 retained.
