#requires -Version 5.1
$ErrorActionPreference='Stop'
$root='C:/Users/admin/.codex/worktrees/review-220-20261208/Group14-ChatSystem'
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
# Use synthetic junctions named exactly like allowed stores. A name-only allowlist
# must not follow them or mutate a target outside the package output.
foreach($name in 'client-truststore.p12','server-keystore.p12'){
    $case=Join-Path $work ('link-'+$name)
    $caseCerts=Join-Path $case 'certs'
    $caseLib=Join-Path $case 'lib'
    $outside=Join-Path $work ('outside-'+$name)
    New-Item -ItemType Directory -Force -Path $caseCerts,$caseLib,$outside | Out-Null
    $link=Join-Path $caseCerts $name
    New-Item -ItemType Junction -Path $link -Target $outside -ErrorAction Stop | Out-Null
    $markers=@((Join-Path $case 'ChatServer.jar'),(Join-Path $caseLib 'keep.txt'),(Join-Path $outside 'keep.txt'))
    $hashes=@{}
    foreach($marker in $markers){
        [IO.File]::WriteAllText($marker,'Synthetic link regression marker; no credentials.')
        $hashes[$marker]=(Get-FileHash -LiteralPath $marker -Algorithm SHA256).Hash
    }
    $rejected=$false
    try{& (Join-Path $root 'scripts/package-release.ps1') -OutDir $case -SkipBuild | Out-Null}
    catch{
        if($_.Exception.Message -notlike '*khong duoc chua link*'){throw}
        $rejected=$true
    }
    if(-not $rejected){throw 'Package accepted a link named as an allowed store.'}
    $checks++
    foreach($marker in $markers){
        if(-not(Test-Path -LiteralPath $marker) -or (Get-FileHash -LiteralPath $marker -Algorithm SHA256).Hash -ne $hashes[$marker]){
            throw 'Rejected link package changed an existing output or external target.'
        }
        $checks++
    }
    if(@(Get-ChildItem -LiteralPath $outside -Force).Count -ne 1){throw 'Package wrote through a linked store.'}
    $checks++
    foreach($role in 'User','Admin'){
        if(Test-Path -LiteralPath (Join-Path $case ('Chat'+$role+'.jar'))){throw 'Package wrote a JAR before rejecting a linked store.'}
        $checks++
    }
    if(-not((Get-Item -LiteralPath $link -Force).Attributes -band [IO.FileAttributes]::ReparsePoint)){
        throw 'Package removed/replaced the synthetic link.'
    }
    $checks++
}
Write-Output "PASS PackageInventoryCheck: $checks checks (unknown store and both allowed-name junctions rejected before writing; output and external markers preserved; synthetic fixtures)"
