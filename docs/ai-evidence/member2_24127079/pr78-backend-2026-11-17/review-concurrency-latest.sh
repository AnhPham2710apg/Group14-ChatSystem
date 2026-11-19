#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
NAME=chatserver-pr78-dff35db-pg16
psql() { docker exec "$NAME" psql -X -q -U postgres -v ON_ERROR_STOP=1 "$@"; }
# Concurrency: bản bash của scripts/checks/v1-schema-concurrency.ps1 (cùng 3 tình huống, cùng điều kiện PASS).
q() { psql -At -c "$1"; }
T=$(mktemp -d)
bg() { docker exec "$NAME" psql -X -q -U postgres -v ON_ERROR_STOP=1 -c "$2" >"$T/$1.out" 2>"$T/$1.err" & eval "P_$1=$!"; }
hold() { for _ in $(seq 200); do [ "$(q "select count(*) from pg_stat_activity where application_name='$1' and wait_event='PgSleep'")" = 1 ] && return; sleep 0.1; done; echo "FAIL timeout $1"; }
race() { # name1 sql1 name2 sql2 expected_error final_sql label
  bg "$1" "SET application_name='$1';BEGIN;$2;SELECT pg_sleep(3);COMMIT;"; hold "$1"
  bg "$3" "BEGIN;$4;COMMIT;"
  eval "wait \$P_$1"; e1=$?; eval "wait \$P_$3"; e2=$?
  if [ $e1 = 0 ] && [ $e2 != 0 ] && grep -q "$5" "$T/$3.err" && [ "$(q "$6")" = 1 ]; then echo "PASS concurrency: $7"
  else echo "FAIL concurrency: $7 (exit $e1/$e2: $(head -c 200 "$T/$3.err"))"; fi
}
IFS=, read -r g a m k <<<"$(q "SELECT g.group_id||','||a.user_id||','||m.user_id||','||k.user_id FROM chat_groups g,users a,users m,users k WHERE g.group_name='Java demo' AND a.username='anh.demo' AND m.username='minh.demo' AND k.username='khoa.demo'")"
race own1 "SELECT resolve_group_owner($g,$a,$m,FALSE)" own2 "SELECT resolve_group_owner($g,$a,$k,FALSE)" \
  'Departing account is not the current owner' "SELECT count(*) FROM group_members WHERE group_id=$g AND role='OWNER' AND user_id=$m" \
  'competing OWNER transfers serialize; stale transfer rejected'
IFS=, read -r lo hi <<<"$(q "SELECT a.user_id||','||b.user_id FROM users a,users b WHERE a.username='dung.demo' AND b.username='other.demo'")"
D="INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',LEAST($lo,$hi),GREATEST($lo,$hi))"
race dir1 "$D" dir2 "$D" 'duplicate key value violates unique constraint' \
  "SELECT count(*) FROM conversations WHERE user_low_id=LEAST($lo,$hi) AND user_high_id=GREATEST($lo,$hi)" 'duplicate DIRECT creation commits once'
cg=$(q "WITH g AS (INSERT INTO chat_groups(group_name) VALUES('Concurrent closure') RETURNING group_id), gm AS (INSERT INTO group_members(group_id,user_id,role) SELECT group_id,$a,'OWNER' FROM g RETURNING group_id) SELECT group_id FROM gm")
race cls1 "SELECT resolve_group_owner($cg,$a)" join2 "INSERT INTO group_members(group_id,user_id,role) VALUES($cg,$k,'MEMBER')" \
  'Closed group membership is immutable' "SELECT (count(*)=0)::int FROM group_members WHERE group_id=$cg" \
  'group closure rejects a waiting membership insertion'
echo "Race output directory: $T"
