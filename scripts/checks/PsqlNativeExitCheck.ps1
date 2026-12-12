#requires -Version 5.1
$ErrorActionPreference='Stop'
if([Environment]::OSVersion.Platform -ne [PlatformID]::Win32NT){throw 'This regression checks Windows PowerShell native stderr semantics.'}
$root=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$work=Join-Path $root ('target/psql-native-[RC] '+[guid]::NewGuid().ToString('N'))
[IO.Directory]::CreateDirectory($work)|Out-Null
$checks=0
function Check([bool]$ok,[string]$why){if(-not $ok){throw $why};$script:checks++}
function Start-CheckedChild([string]$Engine,[string[]]$ChildArguments,[string]$Label,[string]$StubMode='OK'){
 $start=[Diagnostics.ProcessStartInfo]::new();$start.FileName=$Engine
 $start.Arguments=($ChildArguments|ForEach-Object{'"'+$_+'"'}) -join ' '
 $start.UseShellExecute=$false;$start.CreateNoWindow=$true;$start.WorkingDirectory=$work
 $start.RedirectStandardOutput=$true;$start.RedirectStandardError=$true
 foreach($key in @($start.EnvironmentVariables.Keys)){if($key -match '^(PG|CHAT_|JDBC_|JAVA_TOOL_OPTIONS$|JDK_JAVA_OPTIONS$|_JAVA_OPTIONS$)'){$start.EnvironmentVariables.Remove($key)}}
 $start.EnvironmentVariables['PGHOST']='127.0.0.1';$start.EnvironmentVariables['PGPORT']='1';$start.EnvironmentVariables['PGUSER']='stub';$start.EnvironmentVariables['PGDATABASE']='stub'
 $start.EnvironmentVariables['PSQL_NATIVE_STUB_MODE']=$StubMode
 $process=[Diagnostics.Process]::Start($start);$out=$process.StandardOutput.ReadToEndAsync();$err=$process.StandardError.ReadToEndAsync()
 if(-not $process.WaitForExit(30000)){$process.Kill();throw "Native regression child watchdog: $Label"};$process.WaitForExit()
 $result=@{Code=$process.ExitCode;Out=$out.GetAwaiter().GetResult();Err=$err.GetAwaiter().GetResult()};$process.Dispose()
 [IO.File]::WriteAllText((Join-Path $work ($Label+'.out')),$result.Out,[Text.UTF8Encoding]::new($false))
 [IO.File]::WriteAllText((Join-Path $work ($Label+'.err')),$result.Err,[Text.UTF8Encoding]::new($false))
 return $result
}
$compiler=Join-Path $work 'compile-stub.ps1';$stub=Join-Path $work 'psql [RC].exe'
$compileBody=@'
param([string]$Output)
$ErrorActionPreference='Stop'
$source = @"
using System;
public static class PsqlNativeStub {
 public static int Main(string[] args) {
  string mode=Environment.GetEnvironmentVariable("PSQL_NATIVE_STUB_MODE");
  int query=Array.IndexOf(args,"-c");
  if(query>=0) {
   if(mode=="QUERY_ERROR"){Console.Error.WriteLine("ERROR: controlled native query failure");return 17;}
   string sql=args[query+1];
   if(sql.Contains("server_version_num")) Console.WriteLine("16");
   else if(sql.Contains("count(*) FROM pg_class")) Console.WriteLine(mode=="NOT_EMPTY"?"1":"0");
   else if(sql.Contains("native scalar marker")){Console.Error.WriteLine("NOTICE: native scalar marker");Console.WriteLine("42");}
   else Console.WriteLine("0");
   return 0;
  }
  int file=Array.IndexOf(args,"-f");
  if(file<0 || !System.IO.File.Exists(args[file+1])){Console.Error.WriteLine("SQL file missing");return 24;}
  Console.WriteLine("SQL: "+System.IO.Path.GetFileName(args[file+1]));
  if(mode=="FILE_ERROR"){Console.Error.WriteLine("ERROR: controlled native file failure");return 23;}
  Console.Error.WriteLine("NOTICE: successful native fixture command");Console.WriteLine("STUB FILE OK");return 0;
 }
}
"@
$provider=New-Object Microsoft.CSharp.CSharpCodeProvider
$parameters=New-Object System.CodeDom.Compiler.CompilerParameters
$parameters.GenerateExecutable=$true
$parameters.OutputAssembly=$Output
try {
 $compiled=$provider.CompileAssemblyFromSource($parameters,$source)
 if($compiled.Errors.HasErrors){throw (($compiled.Errors|ForEach-Object{$_.ToString()}) -join [Environment]::NewLine)}
} finally { $provider.Dispose() }
'@
[IO.File]::WriteAllText($compiler,$compileBody,[Text.UTF8Encoding]::new($false))
$legacy=Join-Path $env:SystemRoot 'System32/WindowsPowerShell/v1.0/powershell.exe'
$compiled=Start-CheckedChild $legacy @('-NoProfile','-ExecutionPolicy','Bypass','-File',$compiler,'-Output',$stub) 'compile'
Check ($compiled.Code -eq 0 -and [IO.File]::Exists($stub)) 'Native stub compilation failed'
$probe=Join-Path $work 'probe.ps1'
$probeBody=@'
param([string]$Runner,[string]$Psql,[string]$Mode='Migrate',[switch]$Demo,[switch]$Scalar)
$ErrorActionPreference='Stop'
$ErrorView='NormalView'
if($Scalar){
 . $Runner -Mode Migrate -Psql $Psql
 $value=Invoke-PsqlScalar 'DO $body$ BEGIN RAISE NOTICE ''native scalar marker''; END $body$; SELECT 42;'
 if($value -ne '42'){throw 'NOTICE polluted scalar output'}
 if($ErrorActionPreference -ne 'Stop'){throw 'Native boundary leaked Continue preference'}
 Write-Output 'PASS native scalar marker=42; preference=Stop'
} else { & $Runner -Mode $Mode -Psql $Psql -Demo:$Demo }
if($ErrorActionPreference -ne 'Stop'){throw 'Runner leaked native error preference'}
'@
[IO.File]::WriteAllText($probe,$probeBody,[Text.UTF8Encoding]::new($false))
$runner=Join-Path $root 'scripts/v2-db.ps1'
$engines=@(@{Name='pwsh7';Path=(Get-Command pwsh -CommandType Application).Source},@{Name='windows51';Path=$legacy})
foreach($engine in $engines){
 $common=@('-NoProfile','-ExecutionPolicy','Bypass','-File',$probe,'-Runner',$runner,'-Psql',$stub)
 $fresh=Start-CheckedChild $engine.Path ($common+@('-Mode','Fresh','-Demo')) ($engine.Name+'-notice')
 Check ($fresh.Code -eq 0) 'Successful NOTICE stderr stopped migration runner'
 Check ($fresh.Out.Contains('PASS: Fresh V2 migration')) 'Successful migration did not finish'
 Check ($fresh.Err.Contains('NOTICE:')) 'Successful NOTICE diagnostics were suppressed'
 # Reproduce the layout exposed to students by package-code-bundle.ps1.
 $bundle=Join-Path $work $engine.Name
 $db=Join-Path $bundle 'script'
 [IO.Directory]::CreateDirectory($bundle)|Out-Null
 Copy-Item -LiteralPath (Join-Path $root 'script') -Destination $db -Recurse
 foreach($helper in 'v2-db.ps1','psql-native.ps1'){
  Copy-Item -LiteralPath (Join-Path $PSScriptRoot "../$helper") -Destination $db
 }
 $packed=@('-NoProfile','-ExecutionPolicy','Bypass','-File',(Join-Path $db 'v2-db.ps1'),'-Psql',$stub)
 $absent=Start-CheckedChild $engine.Path ($packed+@('-Mode','Fresh')) ($engine.Name+'-missing-schema')
 Check ($absent.Code -ne 0 -and $absent.Err.Contains('Missing V2 schema check')) 'Missing schema check accepted'
 Check (-not $absent.Out.Contains('SQL:')) 'SQL executed before schema check was found'
 $checksDir=[IO.Directory]::CreateDirectory((Join-Path $db 'checks')).FullName
 Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'v2-schema-check.sql') -Destination $checksDir
 $partial=Start-CheckedChild $engine.Path ($packed+@('-Mode','Migrate')) ($engine.Name+'-missing-ledger')
 Check ($partial.Code -ne 0 -and $partial.Err.Contains('Missing V2 schema check')) 'Missing ledger check accepted'
 Check (-not $partial.Out.Contains('SQL:')) 'Migration started before ledger check was found'
 Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'release-migration-check.sql') -Destination $checksDir
 foreach($scenario in 'Fresh','Demo','Migrate'){
  $options=@('-Mode',$scenario)
  if($scenario -eq 'Demo'){$options=@('-Mode','Fresh','-Demo')}
  $result=Start-CheckedChild $engine.Path ($packed+$options) ($engine.Name+'-bundle-'+$scenario)
  Check ($result.Code -eq 0 -and $result.Out.Contains('PASS:')) "Bundle $scenario failed"
  Check ($result.Out.Contains('SQL: release-migration-check.sql')) "Bundle $scenario skipped ledger check"
  Check ($result.Out.Contains('SQL: v2-schema-check.sql')) "Bundle $scenario skipped schema check"
 }
 $scalar=Start-CheckedChild $engine.Path ($common+@('-Scalar')) ($engine.Name+'-scalar')
 Check ($scalar.Code -eq 0) 'Scalar NOTICE probe failed'
 Check ($scalar.Out.Contains('marker=42; preference=Stop')) 'Scalar result/preference was not preserved'
 Check ($scalar.Err.Contains('native scalar marker')) 'Scalar NOTICE was suppressed'
 foreach($case in @(@{Mode='FILE_ERROR';Code=23;Name='file-error'},@{Mode='QUERY_ERROR';Code=17;Name='query-error'})){
  $failed=Start-CheckedChild $engine.Path $common ($engine.Name+'-'+$case.Name) $case.Mode
  Check ($failed.Code -ne 0) 'A genuine native failure was accepted'
  Check ($failed.Err.Contains('native exit '+$case.Code)) 'Native failure lost its exact exit status'
  Check (-not $failed.Out.Contains('PASS:')) 'Failed native command produced migration PASS'
 }
 $missing=Start-CheckedChild $engine.Path @('-NoProfile','-ExecutionPolicy','Bypass','-File',$probe,'-Runner',$runner,'-Psql',(Join-Path $work 'missing [RC].exe')) ($engine.Name+'-missing')
 Check ($missing.Code -ne 0) 'Missing executable was accepted'
 Check ($missing.Err.Contains('executable not found')) 'Missing executable did not fail before invocation'
 Check (-not $missing.Out.Contains('PASS:')) 'Missing executable produced PASS'
 $nonempty=Start-CheckedChild $engine.Path ($common+@('-Mode','Fresh')) ($engine.Name+'-nonempty') 'NOT_EMPTY'
 Check ($nonempty.Code -ne 0) 'Fresh accepted a populated schema'
 Check ($nonempty.Err.Contains('Fresh requires an empty')) 'Fresh refusal lost its original guard'
 Check (-not $nonempty.Out.Contains('STUB FILE OK')) 'Fresh wrote files after populated-schema refusal'
 Write-Output ('PASS '+$engine.Name+': native NOTICE/scalar/file-error/query-error/missing-executable/nonempty-schema')
}
Write-Output ("PASS PsqlNativeExitCheck: $checks checks; 22 child scenarios; two PowerShell engines; native process stub only")
Write-Output 'LIMIT: no PostgreSQL server or SQL schema is executed by this stub regression; real PG16 acceptance is separate'
Write-Output ('Evidence: '+$work)
