#requires -Version 5.1
$ErrorActionPreference='Stop'
$root=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$work=Join-Path $root ('target/package-inventory-'+[guid]::NewGuid().ToString('N'))
$certs=Join-Path $work 'certs'
$lib=Join-Path $work 'lib'
New-Item -ItemType Directory -Force -Path $certs,$lib | Out-Null
$files=@(
    (Join-Path $certs 'extra-marker.p12'),
    (Join-Path $work 'ChatServer.jar'),
    (Join-Path $lib 'keep.txt')
)
foreach($file in $files){[IO.File]::WriteAllText($file,'Synthetic package regression marker; no credentials.')}
$before=@{};foreach($file in $files){$before[$file]=(Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash}
$rejected=$false
try{& (Join-Path $root 'scripts/package-release.ps1') -OutDir $work -SkipBuild | Out-Null}
catch{
    if($_.Exception.Message -notlike '*ngoai allowlist*'){throw}
    $rejected=$true
}
if(-not $rejected){throw 'Package accepted an unexpected certificate in reused output.'}
$checks=1
foreach($file in $files){
    if(-not (Test-Path -LiteralPath $file) -or (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $before[$file]){
        throw 'Rejected package changed an existing output file.'
    }
    $checks++
}
foreach($role in 'User','Admin'){
    if(Test-Path -LiteralPath (Join-Path $work ('Chat'+$role+'.jar'))){throw 'Package wrote a JAR before rejecting unexpected certificates.'}
    $checks++
}
Write-Output "PASS PackageInventoryCheck: $checks checks (unknown store rejected before writing, existing cert/JAR/lib preserved; synthetic fixtures)"
