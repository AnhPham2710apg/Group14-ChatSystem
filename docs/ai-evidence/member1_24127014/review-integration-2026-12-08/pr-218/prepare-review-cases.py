from pathlib import Path
root=Path.cwd();cases=root/'target/review-cases';cases.mkdir(exist_ok=True)
source=(root/'scripts/checks/E2eeSendCheck.java').read_text(encoding='utf-8')
old='        await(aKeys.setEncryption(groupId, false));'
new=old+'''
        try {
            var retriedAfterModeChange=await(ca.sendEncrypted(conversation, nonce, frame, version, aDevice));
            check(retriedAfterModeChange.id()==sent.id(), "REVIEW: retry after mode change returns the already committed encrypted message");
        } catch(Exception failure) {
            throw new AssertionError("REVIEW RETRY: encrypted message already committed, actor remains a member, but retry after encryption was disabled failed",failure);
        }
'''
assert source.count(old)==1
(cases/'E2eeSendCheck.java').write_text(source.replace(old,new),encoding='utf-8')
runner=(root/'scripts/verify-jdbc.ps1').read_text(encoding='utf-8')
old="foreach($name in ($compileChecks|Select-Object -Unique)){$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}"
new="foreach($name in ($compileChecks|Select-Object -Unique)){if($name -eq 'E2eeSend'){$sources+=Join-Path $projectDir 'target/review-cases/E2eeSendCheck.java'}else{$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}}"
assert old in runner
runner=runner.replace(old,new).replace('$PSScriptRoot',"'"+(root/'scripts').as_posix()+"'")
(root/'target/review-mode-retry.ps1').write_text(runner,encoding='utf-8-sig')
