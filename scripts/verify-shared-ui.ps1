param([string]$JavaFxSdk)
$ErrorActionPreference='Stop'
$projectDir=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if(-not $JavaFxSdk){$JavaFxSdk=if($env:JAVAFX_HOME){$env:JAVAFX_HOME}else{Join-Path $projectDir 'lib/javafx-sdk-21.0.2'}}
& (Join-Path $PSScriptRoot 'javafx.ps1') -JavaFxSdk $JavaFxSdk -CompileOnly
$compiler=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin/javac.exe'}else{(Get-Command javac).Source}
$runtime=Join-Path (Split-Path $compiler) 'java.exe'
$output=Join-Path $projectDir 'bin/shared-check'
New-Item -ItemType Directory -Force $output | Out-Null
$checks=@('AnhPreviewCheck','ReviewRegressionCheck','SharedUiCheck','ComposerInputCheck','AdminStatsReviewCheck','ChatThemeCapture','AnhThemeCapture','SpamReasonCheck')
$sources=@($checks | ForEach-Object {Join-Path $PSScriptRoot "checks/$_.java"})
$modulePath=Join-Path $JavaFxSdk 'lib'
$classPath=(@($output,(Join-Path $projectDir 'bin'),(Join-Path $projectDir 'src/main/resources')) -join ';')
$checks+='ApplicationFlowCheck'
$checks+='AdminAccountReviewCheck'
$sources+=Join-Path $PSScriptRoot 'checks/AdminAccountReviewCheck.java'
$sources+=Join-Path $PSScriptRoot 'checks/ApplicationFlowCheck.java'
& $compiler --release 21 --module-path $modulePath --add-modules javafx.controls,javafx.fxml,javafx.swing -encoding UTF-8 -cp $classPath -d $output @sources
if($LASTEXITCODE -ne 0){throw 'Shared UI checks failed to compile'}
Push-Location $projectDir
try {
 foreach($check in $checks){
  $options=@('-Dprism.order=sw',"-Djava.library.path=$(Join-Path $JavaFxSdk 'bin')",'--module-path',$modulePath,'--add-modules','javafx.controls,javafx.fxml,javafx.swing','-cp',$classPath,$check)
  if($check -eq 'AnhThemeCapture'){$options+='docs/v1/screenshots/anh'}
  & $runtime @options
  if($LASTEXITCODE -ne 0){throw "$check failed"}
 }
}finally{Pop-Location}
