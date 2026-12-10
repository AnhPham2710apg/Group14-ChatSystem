from pathlib import Path
import subprocess
root=Path.cwd()
assert subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()=='65825edff58b33fcfd4c90c8e491ac7b73681254'
cases=root/'target/creator-left-review';cases.mkdir(parents=True,exist_ok=True)
(cases/'GroupSendUiCheck.java').write_bytes((Path(__file__).parent/'GroupSendUiCheck.review.java').read_bytes())
runner=(root/'scripts/verify-jdbc.ps1').read_text(encoding='utf-8')
a="if($Check -eq 'GroupSend'){$uiRuns+=@('DirectChatUi','GroupSendUi','M2Ui','M2WorkspaceUi','DirectFailureUi')}"
assert a in runner
runner=runner.replace(a,"if($Check -eq 'GroupSend'){$uiRuns=@('GroupSendUi')}")
a="foreach($name in ($compileChecks|Select-Object -Unique)){$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}"
assert a in runner
runner=runner.replace(a,"foreach($name in ($compileChecks|Select-Object -Unique)){if($name -eq 'GroupSendUi'){$sources+=Join-Path $projectDir 'target/creator-left-review/GroupSendUiCheck.java'}else{$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}}")
runner=runner.replace('$PSScriptRoot',"'"+(root/'scripts').as_posix().replace("'","''")+"'")
(cases/'verify-creator-left.ps1').write_text(runner,encoding='utf-8-sig')
