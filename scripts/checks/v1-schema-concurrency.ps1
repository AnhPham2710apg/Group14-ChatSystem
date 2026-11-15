param([string]$PostgresBin,[int]$Port,[string]$Work)
$ErrorActionPreference='Stop'
$psql=Join-Path $PostgresBin 'psql.exe'
$connection=@('-X','-h','127.0.0.1','-p',"$Port",'-U','v1_check','-d','postgres','-v','ON_ERROR_STOP=1')
function Query([string]$sql) {
 $value=& $psql @connection -At -c $sql
 if($LASTEXITCODE -ne 0){throw 'Concurrency control query failed'}
 return ($value | Out-String).Trim()
}
function Start-Sql([string]$name,[string]$sql) {
 $path=Join-Path $Work "$name.sql"
 [IO.File]::WriteAllText($path,$sql,[Text.UTF8Encoding]::new($false))
 $arguments=@('-X','-h','127.0.0.1','-p',"$Port",'-U','v1_check','-d','postgres','-v','ON_ERROR_STOP=1','-f',('"'+$path+'"'))
 $process=Start-Process -FilePath $psql -ArgumentList $arguments -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $Work "$name.out") -RedirectStandardError (Join-Path $Work "$name.err")
 $null=$process.Handle # Retain the native process handle before a fast client exits.
 return $process
}
function Wait-Holding([string]$application) {
 $limit=[DateTime]::UtcNow.AddSeconds(20)
 while([DateTime]::UtcNow -lt $limit){
  if((Query "SELECT count(*) FROM pg_stat_activity WHERE application_name='$application' AND wait_event='PgSleep'") -eq '1'){return}
  Start-Sleep -Milliseconds 100
 }
 throw "Timed out waiting for $application to hold its transaction"
}
function Finish($process) {
 if(-not $process.WaitForExit(20000)){$process.Kill();throw 'Temporary concurrency client timed out'}
 return $process.ExitCode
}
# Two real connections contest the same old OWNER. One handoff succeeds; stale second fails.
$ids=Query "SELECT g.group_id||','||a.user_id||','||m.user_id||','||k.user_id FROM chat_groups g,users a,users m,users k WHERE g.group_name='Java demo' AND a.username='anh.demo' AND m.username='minh.demo' AND k.username='khoa.demo'"
$g,$a,$m,$k=$ids.Split(',')
$one=Start-Sql 'owner-one' "SET application_name='v1_owner_one';BEGIN;SELECT resolve_group_owner($g,$a,$m,FALSE);SELECT pg_sleep(3);COMMIT;"
Wait-Holding 'v1_owner_one'
$two=Start-Sql 'owner-two' "BEGIN;SELECT resolve_group_owner($g,$a,$k,FALSE);COMMIT;"
$first=Finish $one;$second=Finish $two
if($first -ne 0 -or $second -eq 0){throw "Owner race unexpected exits $first/$second"}
if((Get-Content (Join-Path $Work 'owner-two.err') -Raw) -notmatch 'Departing account is not the current owner'){throw 'Owner race failed for an unrelated reason'}
if((Query "SELECT count(*) FROM group_members WHERE group_id=$g AND role='OWNER' AND user_id=$m") -ne '1'){throw 'Owner race final identity incorrect'}
Write-Output 'PASS concurrency: competing OWNER transfers serialize; stale transfer rejected'
# Two connections create the same DIRECT pair. UNIQUE lets only one commit.
$pair=Query "SELECT a.user_id||','||b.user_id FROM users a,users b WHERE a.username='dung.demo' AND b.username='other.demo'"
$lo,$hi=$pair.Split(',')
$one=Start-Sql 'direct-one' "SET application_name='v1_direct_one';BEGIN;INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',LEAST($lo,$hi),GREATEST($lo,$hi));SELECT pg_sleep(3);COMMIT;"
Wait-Holding 'v1_direct_one'
$two=Start-Sql 'direct-two' "BEGIN;INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',LEAST($lo,$hi),GREATEST($lo,$hi));COMMIT;"
$first=Finish $one;$second=Finish $two
if($first -ne 0 -or $second -eq 0){throw "DIRECT race unexpected exits $first/$second"}
if((Get-Content (Join-Path $Work 'direct-two.err') -Raw) -notmatch 'duplicate key value violates unique constraint'){throw 'DIRECT race failed for an unrelated reason'}
if((Query "SELECT count(*) FROM conversations WHERE user_low_id=LEAST($lo,$hi) AND user_high_id=GREATEST($lo,$hi)") -ne '1'){throw 'DIRECT race duplicated pair'}
Write-Output 'PASS concurrency: duplicate DIRECT creation commits once'

# Closing and joining the same group must serialize under the group row lock.
$closedGroup=Query "WITH g AS (INSERT INTO chat_groups(group_name) VALUES('Concurrent closure') RETURNING group_id), gm AS (INSERT INTO group_members(group_id,user_id,role) SELECT group_id,$a,'OWNER' FROM g RETURNING group_id) SELECT group_id FROM gm"
$one=Start-Sql 'close-one' "SET application_name='v1_close_one';BEGIN;SELECT resolve_group_owner($closedGroup,$a);SELECT pg_sleep(3);COMMIT;"
Wait-Holding 'v1_close_one'
$two=Start-Sql 'join-two' "BEGIN;INSERT INTO group_members(group_id,user_id,role) VALUES($closedGroup,$k,'MEMBER');COMMIT;"
$first=Finish $one;$second=Finish $two
if($first -ne 0 -or $second -eq 0){throw "Close/join race unexpected exits $first/$second"}
if((Get-Content (Join-Path $Work 'join-two.err') -Raw) -notmatch 'Closed group membership is immutable'){throw 'Join failed for unrelated reason'}
if((Query "SELECT count(*) FROM group_members WHERE group_id=$closedGroup") -ne '0'){throw 'Concurrent join entered closed group'}
Write-Output 'PASS concurrency: group closure rejects a waiting membership insertion'
