from pathlib import Path
import os,re,json,subprocess,hashlib,zipfile,io
root=Path.cwd();e=root/'docs/ai-evidence/member1_24127014/full-rc-2026-12-09'
secrets=[os.environ[n] for n in ['CHAT_LLM_KEY','CHAT_SMTP_PASSWORD']]
assert all(secrets),'Configured secrets required; values are never printed'
variants=[s.encode(enc) for s in secrets for enc in ['utf-8','utf-16-le','utf-16-be']]
patterns=[rb'AIza[0-9A-Za-z_-]{35}(?![0-9A-Za-z_-])',rb'gh[pousr]_[A-Za-z0-9]{30,}',rb'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----\s+[A-Za-z0-9+/=\r\n]{64,}-----END']
findings=[];counts={'git_blobs':0,'files':0,'archives':0,'archive_members':0,'bytes':0}
def inspect(raw,name):
 counts['bytes']+=len(raw)
 if any(v in raw for v in variants):findings.append({'path':name,'kind':'configured secret; value suppressed'})
 if any(re.search(p,raw) for p in patterns):findings.append({'path':name,'kind':'secret-shaped content; value suppressed'})
def run(args,**kw):return subprocess.check_output(args,**kw)
objects=run(['git','rev-list','--objects','--all','--reflog'],text=True).splitlines();oids=[x.split(' ',1)[0] for x in objects]
cat=subprocess.run(['git','cat-file','--batch-check=%(objectname) %(objecttype)'],input='\n'.join(oids)+'\n',text=True,capture_output=True,check=True).stdout.splitlines()
blobs=[x.split()[0] for x in cat if x.endswith(' blob')]
proc=subprocess.Popen(['git','cat-file','--batch'],stdin=subprocess.PIPE,stdout=subprocess.PIPE)
for oid in blobs:
 proc.stdin.write((oid+'\n').encode());proc.stdin.flush();head=proc.stdout.readline().split();n=int(head[2]);raw=proc.stdout.read(n);assert len(raw)==n;assert proc.stdout.read(1)==b'\n';inspect(raw,'git:'+oid);counts['git_blobs']+=1
proc.stdin.close();assert proc.wait()==0
names={root/os.fsdecode(n) for n in run(['git','ls-files','-z']).split(b'\0') if n}
names.update(p for p in e.iterdir() if p.is_file())
names.update(p for p in (root/'docs/v2').glob('*.md'))
names.update(root/Path(x) for x in run(['git','ls-files','--others','--exclude-standard'],text=True).splitlines() if x.startswith(('scripts/','docs/','.github/')))
for p in sorted(names):
 if p.is_file():inspect(p.read_bytes(),str(p.relative_to(root)));counts['files']+=1
seen=set()
def archive(raw,name):
 digest=hashlib.sha256(raw).hexdigest()
 if digest in seen:return
 seen.add(digest);counts['archives']+=1;inspect(raw,name)
 with zipfile.ZipFile(io.BytesIO(raw)) as z:
  for member in z.infolist():
   if member.is_dir():continue
   data=z.read(member);counts['archive_members']+=1;inspect(data,name+'!'+member.filename)
   if member.filename.lower().endswith(('.jar','.zip')):archive(data,name+'!'+member.filename)
archives=list((root/'target/release').rglob('*.jar'))
for folder in ['preflight-4e4b6fc2dbc846daa2a1ea9eb84eeda7','preflight-5eb94b261c59460399a072dd81f0bb15']:archives.extend((root/'dist'/folder).glob('*.zip'))
for p in archives:archive(p.read_bytes(),str(p.relative_to(root)))
report={'scope':'all local Git refs/reflogs blobs, tracked files/current docs+new evidence, selected real release JARs and both role ZIP sets recursively; excludes fixture stores and DB dumps','counts':counts,'matches':findings,'skipped':0,'limits':['Raw UTF8/UTF16 and explicit patterns only; no exhaustive encoding claim.','Does not certify every file on the machine or cloud settings.','New recovery image inspected visually; not OCR of all historical images.']}
inbox=os.environ.get('CHAT_TEST_INBOX','')
if inbox:
 for p in e.iterdir():
  if p.is_file() and any(inbox.encode(enc) in p.read_bytes() for enc in ['utf-8','utf-16-le','utf-16-be']):findings.append({'path':str(p.relative_to(root)),'kind':'configured inbox in new evidence; value suppressed'})
report['matches']=findings
(e/'secret-scan.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(json.dumps({'counts':counts,'matches':len(findings),'skipped':0}))
assert not findings,'Secret scan finding; do not export evidence'