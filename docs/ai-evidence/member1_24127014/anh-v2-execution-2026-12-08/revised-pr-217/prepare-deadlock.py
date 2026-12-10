from pathlib import Path
import subprocess
root=Path.cwd()
assert subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()=='a7c4220cf93972a91a2ec0e383dd02b8e5db4c60'
cases=root/'target/deadlock-review';cases.mkdir(exist_ok=True,parents=True)
(cases/'E2eeDeviceCheck.java').write_bytes((Path(__file__).parent/'E2eeDeviceCheck.review.java').read_bytes())
runner=(root/'scripts/verify-jdbc.ps1').read_text(encoding='utf-8')
a="foreach($name in ($compileChecks|Select-Object -Unique)){$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}"
b="foreach($name in ($compileChecks|Select-Object -Unique)){if($name -eq 'E2eeDevice'){$sources+=Join-Path $projectDir 'target/deadlock-review/E2eeDeviceCheck.java'}else{$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}}"
assert a in runner
runner=runner.replace(a,b).replace('$PSScriptRoot',"'"+(root/'scripts').as_posix().replace("'","''")+"'")
(cases/'verify-deadlock.ps1').write_text(runner,encoding='utf-8-sig')
