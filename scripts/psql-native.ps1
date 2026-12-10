#requires -Version 5.1
# Shared psql boundary: retain stderr diagnostics and decide success from native exit status.
function Invoke-CheckedPsql {
    param(
        [Parameter(Mandatory=$true)][string]$Psql,
        [Parameter(Mandatory=$true)][string[]]$Arguments,
        [string]$FailureMessage='PostgreSQL command failed.'
    )
    if (Test-Path -LiteralPath $Psql -PathType Leaf) {
        $executable = (Resolve-Path -LiteralPath $Psql).ProviderPath
    } else {
        # Do not let wildcard command discovery pick a different file for a missing literal path.
        if ($Psql.IndexOfAny([char[]]'\/[]*?') -ge 0) { throw "PostgreSQL executable not found: $Psql" }
        $executable = (Get-Command -Name $Psql -CommandType Application -ErrorAction Stop).Source
    }
    $previousPreference = $ErrorActionPreference
    try {
        # Windows PowerShell5.1 turns even successful NOTICE stderr into NativeCommandError.
        # Continue only around the native invocation. Stderr stays separate from scalar output.
        $ErrorActionPreference = 'Continue'
        $nativeOutput = & $executable @Arguments
        $nativeExit = $LASTEXITCODE
    } finally { $ErrorActionPreference = $previousPreference }
    if ($nativeExit -ne 0) {
        $nativeOutput | Write-Output
        throw "$FailureMessage (native exit $nativeExit)"
    }
    $nativeOutput | Write-Output
}
