#requires -Version 5.1
$ErrorActionPreference='Stop'
$root=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$work=Join-Path $root ('target/literal-rc-'+[guid]::NewGuid().ToString('N'))
$actual=Join-Path $work 'ZIP [RC]'
$decoy=Join-Path $work 'ZIP R'
$extracted=Join-Path $work 'unpacked [RC]'
$decoyExtracted=Join-Path $work 'unpacked R'
foreach($dir in @($actual,$decoy,$extracted,$decoyExtracted)){[IO.Directory]::CreateDirectory($dir)|Out-Null}
$checks=0;$executed=0;$mutants=0
function Check([bool]$ok,[string]$why){if(-not $ok){throw $why};$script:checks++}
function Sha256([string]$file){$stream=[IO.File]::OpenRead($file);$sha=[Security.Cryptography.SHA256]::Create();try{return [BitConverter]::ToString($sha.ComputeHash($stream)).Replace('-','')}finally{$sha.Dispose();$stream.Dispose()}}
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zipPaths=@{}
foreach($role in @('User','Server','Admin')){
 $source=Join-Path $work ('source-'+$role);[IO.Directory]::CreateDirectory($source)|Out-Null
 [IO.File]::WriteAllText((Join-Path $source 'marker.txt'),'Actual ZIP '+$role)
 $zipPaths[$role]=Join-Path $actual ($role+' [RC].zip')
 [IO.Compression.ZipFile]::CreateFromDirectory($source,$zipPaths[$role])
 [IO.File]::WriteAllText((Join-Path $decoy ($role+' R.zip')),'Wrong wildcard-selected ZIP '+$role)
 foreach($dir in @($extracted,$decoyExtracted)){[IO.Directory]::CreateDirectory((Join-Path $dir $role))|Out-Null}
 [IO.File]::WriteAllText((Join-Path (Join-Path $extracted $role) "Chat$role.jar"),'Actual extracted JAR '+$role)
 [IO.File]::WriteAllText((Join-Path (Join-Path $decoyExtracted $role) "Chat$role.jar"),'Wrong wildcard-selected JAR '+$role)
 $unzip=Join-Path $work ('zip-read-'+$role);[IO.Compression.ZipFile]::ExtractToDirectory($zipPaths[$role],$unzip)
 Check ([IO.File]::ReadAllText((Join-Path $unzip 'marker.txt')) -eq ('Actual ZIP '+$role)) 'Fixture ZIP with brackets did not extract literally'
}
$UserZip=$zipPaths.User;$ServerZip=$zipPaths.Server;$AdminZip=$zipPaths.Admin;$archive=$UserZip
$scripts=@('verify-full-rc.ps1','verify-rc-admin-spam.ps1','verify-rc-services-standalone.ps1','verify-e2ee-userapp-rc.ps1','verify-rc-services.ps1','verify-release-preflight.ps1')
foreach($scriptName in $scripts){
 $tokens=$null;$errors=$null
 $ast=[Management.Automation.Language.Parser]::ParseFile((Join-Path $root "scripts/$scriptName"),[ref]$tokens,[ref]$errors)
 Check ($errors.Count -eq 0) "Runner parse failed: $scriptName"
 $commands=$ast.FindAll({param($node) $node -is [Management.Automation.Language.CommandAst]},$true)
 foreach($command in $commands){
  $name=$command.GetCommandName()
  if($name -notin @('Resolve-Path','Get-FileHash','Get-Content','Test-Path','Get-ChildItem','Set-Content')){continue}
  $elements=@($command.CommandElements)
  $literal=@($elements|Where-Object{$_ -is [Management.Automation.Language.CommandParameterAst] -and $_.ParameterName -eq 'LiteralPath'})
  Check ($literal.Count -eq 1) "Runner uses wildcard path binding: $scriptName / $name"
  if($name -notin @('Resolve-Path','Get-FileHash')){continue}
  $expression=$elements[[Array]::IndexOf($elements,$literal[0])+1].Extent.Text
  # PSScriptRoot is file-bound; its LiteralPath policy is checked above, not re-evaluated in an anonymous snippet.
  if($expression.Contains('$PSScriptRoot')){continue}
  # Execute the actual command AST text, rather than a duplicate implementation of the fix.
  foreach($role in @('User','Server','Admin')){
   $target=& ([scriptblock]::Create($expression))
   $result=@(& ([scriptblock]::Create($command.Extent.Text)))
   Check ($result.Count -eq 1) "Runner command selected multiple/no files: $scriptName"
   if($name -eq 'Resolve-Path'){
    Check ($result[0].ProviderPath -eq [IO.Path]::GetFullPath($target)) "Runner resolved a wildcard decoy: $scriptName"
   }else{
    Check ($result[0].Hash -eq (Sha256 $target)) "Runner hashed a wildcard decoy: $scriptName"
   }
   $executed++
   # With brackets, the old positional binding must fail or choose the deliberately wrong file.
   if($target.Contains('[')){
    $old=$command.Extent.Text.Replace('-LiteralPath ','')
    $wrong=@(& { $ErrorActionPreference='SilentlyContinue'; & ([scriptblock]::Create($old)) } 2>$null)
    $different=$wrong.Count -ne 1
    if(-not $different){$different=if($name -eq 'Resolve-Path'){$wrong[0].ProviderPath -ne [IO.Path]::GetFullPath($target)}else{$wrong[0].Hash -ne (Sha256 $target)}}
    Check $different "Regression does not distinguish the old wildcard binding: $scriptName"
    $mutants++
   }
  }
 }
}
Check ($mutants -gt 0) 'No old-binding negative control executed'
Write-Output ("PASS LiteralRcPathsCheck: $checks checks; actual runner commands=$executed; old wildcard controls=$mutants; runners=6; PowerShell="+$PSVersionTable.PSVersion.ToString())
Write-Output 'SCOPE: synthetic valid ZIPs plus decoy ZIP/JAR paths; real full RC is a separate acceptance run; no services called'
