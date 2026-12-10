from pathlib import Path
root=Path.cwd();cases=root/'target/review-cases';cases.mkdir(exist_ok=True)
source=(root/'scripts/checks/E2eeDeviceCheck.java').read_text(encoding='utf-8')
old='            check(await(c.mine(groupId)).isEmpty(), "rejoin does not restore envelopes from before departure");'
new='''            var returnedAfterRejoin=await(c.mine(groupId));
            System.out.println("REVIEW rejoin: same active device; previously authorized epoch="+next.keyVersion()+"; returned="+returnedAfterRejoin.stream().map(e->e.keyVersion()).toList());
            check(returnedAfterRejoin.stream().anyMatch(e->e.keyVersion()==next.keyVersion()), "REVIEW POLICY: rejoin retains the key envelope for epochs previously authorized, while absence epochs remain hidden");'''
assert old in source
(cases/'E2eeDeviceCheck.java').write_text(source.replace(old,new),encoding='utf-8')
runner=(root/'scripts/verify-jdbc.ps1').read_text(encoding='utf-8')
old="foreach($name in ($compileChecks|Select-Object -Unique)){$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}"
new="foreach($name in ($compileChecks|Select-Object -Unique)){if($name -eq 'E2eeDevice'){$sources+=Join-Path $projectDir 'target/review-cases/E2eeDeviceCheck.java'}else{$sources+=Join-Path $PSScriptRoot ('checks/'+$name+'Check.java')}}"
assert old in runner
runner=runner.replace(old,new).replace('$PSScriptRoot',"'"+(root/'scripts').as_posix()+"'")
(root/'target/review-rejoin.ps1').write_text(runner,encoding='utf-8-sig')
