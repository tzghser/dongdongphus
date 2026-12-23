param([switch]$CheckOnly)

$ErrorActionPreference = 'Continue'
Set-Location -LiteralPath $PSScriptRoot
$candidates = @()
if ($env:JAVA_HOME) {
    $candidates += Join-Path $env:JAVA_HOME 'bin\java.exe'
}
$javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
if ($javaCommand) { $candidates += $javaCommand.Source }

# Known installation on the development computer (OpenJDK 21).
$candidates += 'E:\ideaUltimate\IntelliJ IDEA 2025.1.3\jbr\bin\java.exe'
$installRoots = @(
    (Join-Path $env:ProgramFiles 'Java'),
    (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
    (Join-Path $env:ProgramFiles 'Microsoft'),
    (Join-Path $env:USERPROFILE '.jdks')
)
foreach ($installRoot in $installRoots) {
    if (Test-Path -LiteralPath $installRoot -PathType Container) {
        foreach ($directory in (Get-ChildItem -LiteralPath $installRoot -Directory -ErrorAction SilentlyContinue)) {
            $candidates += Join-Path $directory.FullName 'bin\java.exe'
        }
    }
}

$selected = $null
foreach ($candidate in ($candidates | Select-Object -Unique)) {
    if (!(Test-Path -LiteralPath $candidate -PathType Leaf)) { continue }
    $probe = New-Object System.Diagnostics.Process
    $probe.StartInfo.FileName = $candidate
    $probe.StartInfo.Arguments = '-version'
    $probe.StartInfo.UseShellExecute = $false
    $probe.StartInfo.CreateNoWindow = $true
    $probe.StartInfo.RedirectStandardOutput = $true
    $probe.StartInfo.RedirectStandardError = $true
    try {
        if (!$probe.Start()) { continue }
        if (!$probe.WaitForExit(5000)) { $probe.Kill(); continue }
        $versionText = $probe.StandardError.ReadToEnd() + $probe.StandardOutput.ReadToEnd()
        $usable = $probe.ExitCode -eq 0 -and $versionText -match 'version\s+"21(?:\.|"|-)'
    } catch {
        $usable = $false
    } finally {
        $probe.Dispose()
    }
    if ($usable) {
        $selected = $candidate
        break
    }
}

if (!$selected) {
    Write-Host 'Java 21 was not found. This JAR cannot run on Java 17.' -ForegroundColor Red
    Write-Host 'Install OpenJDK 21, then set JAVA_HOME to its installation directory.'
    Write-Host 'Example: set JAVA_HOME=C:\Program Files\Java\jdk-21'
    exit 1
}
Write-Host "Using Java 21: $selected"
if ($CheckOnly) { exit 0 }
if (!(Test-Path -LiteralPath (Join-Path $PSScriptRoot 'server.jar') -PathType Leaf)) {
    Write-Host 'server.jar was not found next to this launcher.' -ForegroundColor Red
    exit 1
}
& $selected -jar (Join-Path $PSScriptRoot 'server.jar')
exit $LASTEXITCODE
