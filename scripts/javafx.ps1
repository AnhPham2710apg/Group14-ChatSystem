param(
    [ValidateSet('User', 'Admin', 'AnhPreview')][string]$App = 'User',
    [string]$JavaFxSdk,
    [switch]$CompileOnly
)
$ErrorActionPreference = 'Stop'
$projectDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if (-not $JavaFxSdk) {
    $JavaFxSdk = if ($env:JAVAFX_HOME) { $env:JAVAFX_HOME } else { Join-Path $projectDir 'lib/javafx-sdk-21.0.2' }
}
$moduleDir = Join-Path $JavaFxSdk 'lib'
$nativeDir = Join-Path $JavaFxSdk 'bin'
foreach ($requiredFile in 'javafx.base.jar','javafx.graphics.jar','javafx.controls.jar','javafx.fxml.jar','javafx.properties') {
    if (-not (Test-Path -LiteralPath (Join-Path $moduleDir $requiredFile))) { throw "Incomplete JavaFX SDK: $moduleDir/$requiredFile" }
}
if (-not ((Get-Content -LiteralPath (Join-Path $moduleDir 'javafx.properties')) -contains 'javafx.version=21.0.2')) {
    throw 'Use JavaFX SDK 21.0.2 to match pom.xml and dev.'
}
if (-not $CompileOnly -and -not (Test-Path -LiteralPath (Join-Path $nativeDir 'glass.dll'))) {
    throw 'JavaFX Windows native DLLs are missing. Use a complete Windows x64 SDK via -JavaFxSdk or JAVAFX_HOME, or use Maven.'
}
$javacExe = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac.exe' } else { (Get-Command javac -ErrorAction Stop).Source }
$javaExe = Join-Path (Split-Path $javacExe) 'java.exe'
$compilerVersion = (& $javacExe -version 2>&1 | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or $compilerVersion -notmatch '^javac 21(?:\.|$)') { throw "JDK 21 required; found: $compilerVersion" }
$outputDir = Join-Path $projectDir 'bin'
New-Item -ItemType Directory -Force -Path $outputDir | Out-Null
$sourceFiles = @(Get-ChildItem -Recurse -LiteralPath (Join-Path $projectDir 'src/main/java') -Filter '*.java' | ForEach-Object FullName)
$localJars = @(Get-ChildItem -LiteralPath (Join-Path $projectDir 'lib') -Filter '*.jar' | ForEach-Object FullName)
$dependencyDir = Join-Path $projectDir 'target/dependency'
if (-not (Test-Path (Join-Path $dependencyDir 'jakarta.mail-2.0.1.jar'))) {
    throw 'Resolve runtime dependencies first: mvn dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency'
}
$localJars += @(Get-ChildItem -LiteralPath $dependencyDir -Filter '*.jar' | ForEach-Object FullName)
$classPath = (@($outputDir, (Join-Path $projectDir 'src/main/resources')) + $localJars) -join ';'
# Maven resolves additional dependencies; SDK mode uses the local lib jars.
& $javacExe --release 21 --module-path $moduleDir --add-modules javafx.controls,javafx.fxml -encoding UTF-8 -cp $classPath -d $outputDir @sourceFiles
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
Write-Host "Compiled $($sourceFiles.Count) Java files with JDK 21 / JavaFX 21.0.2."
if (-not $CompileOnly) {
    $mainClass = switch ($App) {
        'User' { 'com.group14.user.UserLauncher' }
        'Admin' { 'com.group14.admin.AdminLauncher' }
        'AnhPreview' { 'com.group14.preview.anh.AnhPreviewLauncher' }
    }
    Push-Location $projectDir
    try {
        & $javaExe "-Djava.library.path=$nativeDir" --module-path $moduleDir --add-modules javafx.controls,javafx.fxml -cp $classPath $mainClass
        if ($LASTEXITCODE -ne 0) { throw "$App exited with an error." }
    } finally { Pop-Location }
}
