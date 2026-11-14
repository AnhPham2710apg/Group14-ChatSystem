#requires -Version 5.1
[CmdletBinding()]
param(
    [string]$OutDir = 'dist',
    [string]$ZipName = 'Group14-V1.zip',
    [string]$Report,
    [string]$GitImages = 'docs/v1/git-commits',
    [switch]$DryRun,
    [switch]$Force
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path $PSScriptRoot -Parent
$stage = $null
Push-Location $repoRoot
try {
    if ([IO.Path]::GetFileName($ZipName) -ne $ZipName -or $ZipName -notmatch '\.zip$') {
        throw 'ZipName must be a file name ending in .zip.'
    }
    $tracked = @()
    # Include build/run instructions and referenced screenshots/evidence so the
    # extracted submission can be built and its README links remain meaningful.
    foreach ($folder in @('src', 'script', 'scripts', 'docs', 'lib')) {
        if (-not (Test-Path -LiteralPath $folder -PathType Container)) {
            throw "Missing required directory: $folder"
        }
        $files = @(& git -c core.quotepath=false ls-files -- $folder)
        if ($LASTEXITCODE -ne 0) { throw "git ls-files failed for $folder." }
        $files = @($files | Where-Object {
            $_ -notmatch '(^|/)(bin|target|\.idea|\.vscode)(/|$)' -and
            $_ -notmatch '\.(iml|ipr|iws)$'
        })
        if ($files.Count -eq 0) { throw "No tracked files in $folder." }
        foreach ($file in $files) {
            if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing tracked file: $file" }
        }
        $tracked += $files
    }
    foreach ($file in @('pom.xml', 'CONTRIBUTING.md', 'config.properties', 'docker-compose.yml')) {
        $versioned = @(& git ls-files -- $file)
        if ($LASTEXITCODE -ne 0) { throw "git ls-files failed for $file." }
        if ($file -eq 'pom.xml' -and $versioned.Count -eq 0) { throw 'Missing tracked pom.xml.' }
        if ($versioned.Count -gt 0) {
            if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing tracked file: $file" }
            $tracked += $file
        }
    }
    if (-not (Test-Path -LiteralPath 'README.md' -PathType Leaf)) { throw 'Missing required README.md.' }

    $imageFiles = @()
    $imageRoot = $null
    if (Test-Path -LiteralPath $GitImages -PathType Container) {
        $imageRoot = (Resolve-Path -LiteralPath $GitImages).Path.TrimEnd('\', '/')
        $imageFiles = @(Get-ChildItem -LiteralPath $imageRoot -Recurse -File | Where-Object {
            $_.Extension -match '^\.(png|jpe?g|gif|bmp|webp)$'
        })
    }
    # Commit evidence has one canonical location in the ZIP: git/.
    # Remove the selected image files from tracked payload, including a custom
    # GitImages directory inside docs; keep its README/instructions.
    $evidencePaths = New-Object 'System.Collections.Generic.HashSet[string]' ([StringComparer]::OrdinalIgnoreCase)
    foreach ($image in $imageFiles) { [void]$evidencePaths.Add($image.FullName) }
    $tracked = @($tracked | Where-Object { -not $evidencePaths.Contains([IO.Path]::GetFullPath($_)) })
    $imageProblems = @()
    if ($imageFiles.Count -eq 0) { $imageProblems += "No Git commit images in: $GitImages" }
    foreach ($member in @('anh', 'minh', 'khoa')) {
        $memberRoot = Join-Path $GitImages $member
        if (-not (Test-Path -LiteralPath $memberRoot -PathType Container)) {
            $imageProblems += "Missing Git image member directory: $member"
        } elseif (@($imageFiles | Where-Object { $_.FullName.StartsWith((Join-Path $imageRoot $member) + '\', [StringComparison]::OrdinalIgnoreCase) }).Count -eq 0) {
            $imageProblems += "No Git commit images for member: $member"
        }
    }
    if ($imageProblems.Count -gt 0) {
        if ($DryRun) { $imageProblems | ForEach-Object { Write-Warning $_ } }
        else { throw ($imageProblems -join [Environment]::NewLine) }
    }

    $reportPath = $null
    if ([string]::IsNullOrWhiteSpace($Report)) {
        if ($DryRun) { Write-Warning 'Missing report: supply -Report with a .pdf or .docx file.' }
        else { throw 'Missing report: supply -Report with a .pdf or .docx file.' }
    } else {
        if (-not (Test-Path -LiteralPath $Report -PathType Leaf)) { throw "Report not found: $Report" }
        $reportPath = (Resolve-Path -LiteralPath $Report).Path
        if ([IO.Path]::GetExtension($reportPath) -notmatch '^\.(pdf|docx)$') { throw 'Report must be .pdf or .docx.' }
    }

    $outPath = [IO.Path]::GetFullPath((Join-Path $OutDir $ZipName))
    if ((Test-Path -LiteralPath $outPath) -and -not $Force) { throw "ZIP already exists: $outPath. Use -Force to replace it." }
    Write-Output 'Package files:'
    $tracked | ForEach-Object { Write-Output $_ }
    Write-Output 'README.md'
    foreach ($file in $imageFiles) { Write-Output ('git/' + $file.FullName.Substring($imageRoot.Length + 1).Replace('\', '/')) }
    if ($reportPath) { Write-Output ([IO.Path]::GetFileName($reportPath)) }
    if ($DryRun) { Write-Output 'Dry run complete; no ZIP created.'; exit 0 }

    $stage = Join-Path ([IO.Path]::GetTempPath()) ('group14-v1-' + [Guid]::NewGuid().ToString('N'))
    $payload = Join-Path $stage 'payload'
    New-Item -ItemType Directory -Path $payload -Force | Out-Null
    foreach ($file in $tracked) {
        $destination = Join-Path $payload $file
        New-Item -ItemType Directory -Path (Split-Path $destination -Parent) -Force | Out-Null
        Copy-Item -LiteralPath $file -Destination $destination
    }
    Copy-Item -LiteralPath 'README.md' -Destination $payload
    Copy-Item -LiteralPath $reportPath -Destination $payload
    foreach ($file in $imageFiles) {
        $destination = Join-Path (Join-Path $payload 'git') $file.FullName.Substring($imageRoot.Length + 1)
        New-Item -ItemType Directory -Path (Split-Path $destination -Parent) -Force | Out-Null
        Copy-Item -LiteralPath $file.FullName -Destination $destination
    }
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $temporaryZip = Join-Path $stage 'package.zip'
    # CreateFromDirectory on Windows PowerShell 5.1 writes '\' in entry names;
    # the ZIP spec requires '/', so add each file with a normalized name.
    $writer = [IO.Compression.ZipFile]::Open($temporaryZip, 'Create')
    try {
        Get-ChildItem -LiteralPath $payload -Recurse -File | ForEach-Object {
            $entryName = $_.FullName.Substring($payload.Length + 1).Replace('\', '/')
            [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($writer, $_.FullName, $entryName)
        }
    } finally { $writer.Dispose() }
    $archive = [IO.Compression.ZipFile]::OpenRead($temporaryZip)
    try {
        if (@($archive.Entries | Where-Object { $_.FullName.Contains('\') }).Count -gt 0) { throw 'ZIP entry names must use /.' }
        Write-Output 'ZIP root entries:'
        $archive.Entries | ForEach-Object { ($_.FullName -split '[/\\]')[0] } | Sort-Object -Unique | Write-Output
    } finally { $archive.Dispose() }
    New-Item -ItemType Directory -Path (Split-Path $outPath -Parent) -Force | Out-Null
    Move-Item -LiteralPath $temporaryZip -Destination $outPath -Force:$Force
    Write-Output "Created ZIP: $outPath"
} catch {
    Write-Error $_ -ErrorAction Continue
    exit 1
} finally {
    if ($stage -and (Test-Path -LiteralPath $stage)) {
        # Only remove the unique staging directory created by this invocation.
        $resolvedStage = (Resolve-Path -LiteralPath $stage).Path
        if ((Split-Path $resolvedStage -Parent) -ne ([IO.Path]::GetTempPath().TrimEnd('\'))) { throw 'Unsafe staging cleanup path.' }
        Remove-Item -LiteralPath $resolvedStage -Recurse -Force
    }
    Pop-Location
}
