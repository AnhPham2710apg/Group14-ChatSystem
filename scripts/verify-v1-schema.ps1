param([Parameter(Mandatory=$true)][string]$PostgresBin)
$ErrorActionPreference='Stop'
$projectDir=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$version=(& (Join-Path $PostgresBin 'postgres.exe') --version | Out-String).Trim()
if($version -notmatch 'PostgreSQL\) 16\.') { throw "PostgreSQL SERVER 16 required; found $version" }
$work=Join-Path ([IO.Path]::GetFullPath((Join-Path $projectDir '../temp'))) ('v1-db-check-'+[guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory $work | Out-Null
$data=Join-Path $work 'data'
$passwordFile=Join-Path $work 'password.tmp'
[IO.File]::WriteAllText($passwordFile,[guid]::NewGuid().ToString('N'),[Text.UTF8Encoding]::new($false))
$previousPassword=$env:PGPASSWORD
$env:PGPASSWORD=[IO.File]::ReadAllText($passwordFile)
$listener=[Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0)
$listener.Start();$port=$listener.LocalEndpoint.Port;$listener.Stop()
$started=$false
try {
 & (Join-Path $PostgresBin 'initdb.exe') -D $data -U v1_check --pwfile=$passwordFile --auth=scram-sha-256 --encoding=UTF8 --locale=C --no-sync -c max_connections=20 -c shared_buffers=400kB
 if($LASTEXITCODE -ne 0){throw 'initdb failed'}
 & (Join-Path $PostgresBin 'pg_ctl.exe') -D $data -l (Join-Path $work 'server.log') -o "-h 127.0.0.1 -p $port" -w start
 if($LASTEXITCODE -ne 0){throw 'temporary server failed to start'}
 $started=$true
 $psql=Join-Path $PostgresBin 'psql.exe'
 $connection=@('-X','-h','127.0.0.1','-p',"$port",'-U','v1_check','-d','postgres','-v','ON_ERROR_STOP=1')
 & $psql @connection -c 'SHOW server_version;'
 foreach($file in @('script/01_create_database_postgres.sql','script/02_dummy_data_postgres.sql','scripts/checks/v1-schema-check.sql')) {
  & $psql @connection -f (Join-Path $projectDir $file)
  if($LASTEXITCODE -ne 0){throw "Schema check failed: $file"}
 }
 & (Join-Path $PSScriptRoot 'checks/v1-schema-concurrency.ps1') -PostgresBin $PostgresBin -Port $port -Work $work
 Write-Output "PASS PostgreSQL 16 fresh-cluster verification; evidence $work"
} finally {
 if($started){
  & (Join-Path $PostgresBin 'pg_ctl.exe') -D $data -m fast -w stop
  if($LASTEXITCODE -ne 0){Write-Warning "Temporary server requires inspection: $data"}
 }
 $env:PGPASSWORD=$previousPassword
 Remove-Item -LiteralPath $passwordFile -ErrorAction SilentlyContinue
}
