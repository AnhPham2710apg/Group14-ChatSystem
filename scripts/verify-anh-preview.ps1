param([string]$JavaFxSdk)
$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if (-not $JavaFxSdk) { $JavaFxSdk = if ($env:JAVAFX_HOME) { $env:JAVAFX_HOME } else { Join-Path $projectDir 'lib/javafx-sdk-21.0.2' } }
& (Join-Path $PSScriptRoot 'javafx.ps1') -JavaFxSdk $JavaFxSdk -CompileOnly
$javacExe = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac.exe' } else { (Get-Command javac).Source }
$javaExe = Join-Path (Split-Path $javacExe) 'java.exe'
$outputDir = Join-Path $projectDir 'bin/anh-check'
New-Item -ItemType Directory -Force $outputDir | Out-Null
$modules = Join-Path $JavaFxSdk 'lib'
$nativeDir = Join-Path $JavaFxSdk 'bin'
$classPath = @($outputDir, (Join-Path $projectDir 'bin'), (Join-Path $projectDir 'src/main/resources')) -join ';'
& $javacExe --release 21 --module-path $modules --add-modules javafx.controls,javafx.fxml -encoding UTF-8 -cp $classPath -d $outputDir (Join-Path $PSScriptRoot 'checks/AnhPreviewCheck.java')
if ($LASTEXITCODE -ne 0) { throw 'Preview check compilation failed.' }
& $javaExe '-Dprism.order=sw' "-Djava.library.path=$nativeDir" --module-path $modules --add-modules javafx.controls,javafx.fxml -cp $classPath AnhPreviewCheck
if ($LASTEXITCODE -ne 0) { throw 'Preview runtime checks failed.' }
