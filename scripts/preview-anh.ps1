param([string]$JavaFxSdk, [switch]$CompileOnly)
$ErrorActionPreference = 'Stop'
$previewOptions = @{ App = 'AnhPreview'; CompileOnly = $CompileOnly }
if ($JavaFxSdk) { $previewOptions.JavaFxSdk = $JavaFxSdk }
& (Join-Path $PSScriptRoot 'javafx.ps1') @previewOptions
