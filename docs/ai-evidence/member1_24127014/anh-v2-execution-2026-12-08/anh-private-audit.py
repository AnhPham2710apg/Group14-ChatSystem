import os, re, json, subprocess, hashlib, io, zipfile
from pathlib import Path

ROOT=Path.cwd()
secret_names=['CHAT_LLM_KEY','CHAT_SMTP_PASSWORD']
secrets={n:os.environ[n] for n in secret_names if os.environ.get(n)}
assert len(secrets)==2, 'Configured secrets must be present; values are never output.'
variants={n:[v.encode('utf-8'),v.encode('utf-16-le'),v.encode('utf-16-be')] for n,v in secrets.items()}
google=re.compile(rb'AIza[0-9A-Za-z_-]{35}(?![0-9A-Za-z_-])')
findings=[];candidates=[];counts={};skipped=[]
def clean(s):
 for value in secrets.values():s=s.replace(value,'<REDACTED>')
 return google.sub(b'<REDACTED>',s.encode('utf-8')).decode('utf-8')
def inspect(raw,source):
 for name,needles in variants.items():
  if any(x in raw for x in needles):findings.append({'source':clean(source),'configured_secret':name})
 if google.search(raw):candidates.append({'source':clean(source),'kind':'Google-key-shaped candidate; value suppressed'})
def command(args,**kwargs):return subprocess.run(args,capture_output=True,check=True,**kwargs).stdout

# All refs plus retained reflogs; never print blob contents or matched values.
objects=command(['git','-c','core.quotepath=false','rev-list','--objects','--all','--reflog'],text=True,encoding='utf-8').splitlines()
paths={}
for row in objects:
 bits=row.split(' ',1);paths[bits[0]]=bits[1] if len(bits)>1 else '(unnamed Git object)'
catalog=subprocess.run(['git','cat-file','--batch-check=%(objectname) %(objecttype) %(objectsize)'],input='\n'.join(paths)+'\n',capture_output=True,text=True,encoding='utf-8',check=True).stdout.splitlines()
blobs=[r.split() for r in catalog if len(r.split())==3 and r.split()[1]=='blob']
proc=subprocess.Popen(['git','cat-file','--batch'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.PIPE)
gitbytes=0
for oid,kind,size in blobs:
 proc.stdin.write((oid+'\n').encode());proc.stdin.flush()
 header=proc.stdout.readline().decode().split();length=int(header[2]);raw=proc.stdout.read(length);assert len(raw)==length;assert proc.stdout.read(1)==b'\n'
 gitbytes+=length;inspect(raw,'git:'+oid+':'+paths[oid])
proc.stdin.close();assert proc.wait()==0
counts['git_blobs']=len(blobs);counts['git_bytes']=gitbytes
print('Scanned local Git refs/reflogs:',len(blobs),'blobs',flush=True)

text_extensions={'.log','.out','.err','.json','.txt','.properties','.ps1','.bat','.java','.xml','.yml','.yaml','.env','.md','.csv'}
files=[];archives=[]
for base in ['target','dist','release']:
 for directory,dirs,names in os.walk(ROOT/base):
  dirs[:]=[d for d in dirs if d not in {'pgdata','data','.git'}]
  for name in names:
   p=Path(directory)/name
   if p.suffix.lower() in text_extensions or name.startswith('hs_err'):files.append(p)
   if p.suffix.lower() in {'.jar','.zip'} and any(w in name.lower() for w in ['chat','group14','user','server','admin']):archives.append(p)
for rawpath in command(['git','ls-files','-z']).split(b'\0'):
 if rawpath:
  p=ROOT/os.fsdecode(rawpath)
  if p.is_file() and p.suffix.lower() in text_extensions:files.append(p)
seen=set();filecount=0
for p in files:
 key=str(p)
 if key in seen:continue
 seen.add(key)
 if p.stat().st_size>32*1024*1024:skipped.append(clean('oversized file:'+str(p.relative_to(ROOT))));continue
 inspect(p.read_bytes(),'file:'+str(p.relative_to(ROOT)));filecount+=1
counts['working_files']=filecount

archive_hashes=set();membercount=0;raw_fixture_payloads=[]
def archive(raw,label,depth=0):
 global membercount
 digest=hashlib.sha256(raw).digest()
 if digest in archive_hashes:return
 archive_hashes.add(digest)
 inspect(raw,label+' (raw archive)')
 if not zipfile.is_zipfile(io.BytesIO(raw)):
  # PackageInventoryCheck deliberately uses a text sentinel with a .jar suffix; inspect its bytes.
  # A malformed real release archive still fails, rather than silently skipping its members.
  if label.replace('\\','/').startswith('archive:target/package-inventory-') and raw==b'Synthetic package regression marker; no credentials.':
   raw_fixture_payloads.append(label);return
  raise zipfile.BadZipFile('Unexpected invalid archive: '+label)
 with zipfile.ZipFile(io.BytesIO(raw)) as z:
  for info in z.infolist():
   if info.is_dir():continue
   if info.file_size>32*1024*1024:
    skipped.append(clean(label+'!'+info.filename+' (oversized entry)'));continue
   data=z.read(info);membercount+=1;entry=label+'!'+info.filename
   inspect(data,entry)
   if info.filename.lower().endswith(('.jar','.zip')):
    if depth<2:archive(data,entry,depth+1)
    else:skipped.append(clean(entry+' (depth limit)'))
for p in archives:archive(p.read_bytes(),'archive:'+str(p.relative_to(ROOT)))
counts['archive_paths']=len(archives);counts['unique_archives_including_nested']=len(archive_hashes);counts['archive_members']=membercount

# Scan only for configured secret values in shell history; do not disclose commands.
history=Path(os.environ.get('APPDATA',''))/'Microsoft/Windows/PowerShell/PSReadLine/ConsoleHost_history.txt'
counts['shell_histories']=int(history.is_file())
if history.is_file():inspect(history.read_bytes(),'local PowerShell command history (contents suppressed)')

report={'scope':'current local refs/reflogs, tracked text/config, selected working logs/config and role archives, available PowerShell history; no remote API calls using secrets',
        'head':command(['git','rev-parse','HEAD'],text=True).strip(),'non_zip_fixture_payloads_scanned_raw':raw_fixture_payloads,'counts':counts,'configured_secret_matches':findings,'key_pattern_candidates':candidates,'skipped':skipped,
        'limits':['Does not inspect deleted/unreachable remote GitHub objects, cloud key restrictions/quotas, every other worktree or all files on the computer.','Exact configured secrets scanned as UTF-8/UTF-16 plus Google key-shaped pattern; no exhaustive encoding/obfuscation claim.','The two configured secrets were migrated to the DPAPI CurrentUser Server store and removed from persistent User environment after verification. Existing processes may retain inherited copies; same-account programs can decrypt this store.']}
Path('target/secret-audit-results.json').write_bytes((json.dumps(report,ensure_ascii=False,indent=2)+'\n').encode('utf-8'))
print(json.dumps({'counts':counts,'configured_secret_matches':findings,'key_pattern_candidates':candidates,'skipped_count':len(skipped)},ensure_ascii=False))

assert not findings and not candidates and not skipped, "Secret audit has findings or incomplete scope; inspect sanitized JSON."
