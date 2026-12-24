<#
.SYNOPSIS
    Builds the Windows installer of Themis: dist\Themis-<version>.exe

.DESCRIPTION
    1. Finds the JDK (jpackage) and WiX Toolset 3 (candle.exe, light.exe).
    2. Runs the tests and builds the jar with the Maven wrapper.
    3. Collects the app jar and its libraries in target\libs.
    4. Runs jpackage, which adds a Java runtime, so users do not need Java.

.PARAMETER Type
    exe        the installer (default, needs WiX)
    app-image  the program folder dist\Themis without an installer (does not need WiX)

.PARAMETER WixPath
    Folder with candle.exe. If it is not given, the script looks at the WIX_HOME variable
    and then at ..\tools\wix314 next to the project folder.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File scripts\build-installer.ps1 -WixPath C:\tools\wix314
#>
param(
    [ValidateSet('exe', 'app-image')]
    [string]$Type = 'exe',
    [string]$WixPath
)

$ErrorActionPreference = 'Stop'

$AppName = 'Themis'
$MainClass = 'kg.ecla.themis.Launcher'
# Never change this value. Windows uses it to see that a new version replaces the old one.
$UpgradeUuid = '3cfb2805-20c3-4d61-99ad-fa0e79fbb3c9'

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$Libs = Join-Path $ProjectRoot 'target\libs'
$Dist = Join-Path $ProjectRoot 'dist'

function Stop-Build([string]$Message) {
    Write-Host "BUILD STOPPED: $Message" -ForegroundColor Red
    exit 1
}

function Write-Step([string]$Message) {
    Write-Host ''
    Write-Host "== $Message" -ForegroundColor Cyan
}

# External programs do not throw errors in PowerShell, so every exit code is checked here.
function Invoke-Program([string]$Name, [string]$Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) {
        Stop-Build "$Name failed with exit code $LASTEXITCODE. The reason is in the output above."
    }
}

function Find-Jpackage {
    if ($env:JAVA_HOME) {
        $fromJavaHome = Join-Path $env:JAVA_HOME 'bin\jpackage.exe'
        if (Test-Path -LiteralPath $fromJavaHome) {
            return $fromJavaHome
        }
    }
    $fromPath = Get-Command 'jpackage.exe' -ErrorAction SilentlyContinue
    if ($fromPath) {
        return $fromPath.Source
    }
    Stop-Build 'jpackage.exe was not found. Install JDK 25 and set JAVA_HOME to its folder.'
}

function Find-Wix([string]$Requested) {
    if ($Requested) {
        $folder = $Requested
        $source = 'the -WixPath parameter'
    } elseif ($env:WIX_HOME) {
        $folder = $env:WIX_HOME
        $source = 'the WIX_HOME variable'
    } else {
        $folder = Join-Path $ProjectRoot '..\tools\wix314'
        $source = 'the default place, because -WixPath and WIX_HOME are not set'
    }
    # An installed WiX keeps its programs in "bin", the zip archive keeps them in the root.
    foreach ($candidate in $folder, (Join-Path $folder 'bin')) {
        if (Test-Path -LiteralPath (Join-Path $candidate 'candle.exe')) {
            return (Resolve-Path -LiteralPath $candidate).Path
        }
    }
    Stop-Build ("candle.exe was not found in '$folder' ($source). " +
        'Download WiX Toolset 3.14, unpack it and pass its folder: -WixPath C:\path\to\wix314')
}

# --- Checks first, so a missing tool stops the build at once and not after the tests ---

$Jpackage = Find-Jpackage
$Wix = $null
if ($Type -eq 'exe') {
    $Wix = Find-Wix $WixPath
}
[xml]$Pom = Get-Content -LiteralPath (Join-Path $ProjectRoot 'pom.xml') -Raw -Encoding UTF8
$Version = $Pom.project.version
$JarName = "$($Pom.project.artifactId)-$Version.jar"

$OldPath = $env:PATH
Push-Location -LiteralPath $ProjectRoot
try {
    Write-Step 'Tests and jar (Maven)'
    Invoke-Program 'Maven' '.\mvnw.cmd' @('--batch-mode', '--no-transfer-progress',
        'clean', 'package', 'dependency:copy-dependencies')
    Copy-Item -LiteralPath "target\$JarName" -Destination $Libs

    if ($Type -eq 'exe') {
        $Result = Join-Path $Dist "$AppName-$Version.exe"
    } else {
        $Result = Join-Path $Dist $AppName
    }
    # jpackage does not overwrite an app image, and an old installer must not look like a new one.
    if (Test-Path -LiteralPath $Result) {
        Remove-Item -LiteralPath $Result -Recurse -Force
    }

    $Options = @(
        '--type', $Type,
        '--name', $AppName,
        '--app-version', $Version,
        '--vendor', 'Themis project',
        '--input', $Libs,
        '--main-jar', $JarName,
        '--main-class', $MainClass,
        '--icon', 'src\main\resources\app.ico',
        '--java-options', '--enable-native-access=ALL-UNNAMED',
        # The Java runtime inside the app: all standard modules and three extra ones. jdk.localedata makes
        # the calendar follow the language of Windows, the same as when the app runs from Maven.
        '--add-modules', 'java.se,jdk.jfr,jdk.unsupported,jdk.localedata',
        '--dest', $Dist
    )
    if ($Type -eq 'exe') {
        $env:PATH = "$Wix;$env:PATH" # only for this process, restored below
        $Options += @(
            '--win-per-user-install', # no administrator rights needed, see README.md
            '--win-shortcut',
            '--win-menu',
            '--win-menu-group', $AppName, # without it the folder in the Start menu is called "Unknown"
            '--win-dir-chooser',
            '--win-upgrade-uuid', $UpgradeUuid
        )
    }

    Write-Step "$AppName $Version, $Type (jpackage)"
    Invoke-Program 'jpackage' $Jpackage $Options
    if (-not (Test-Path -LiteralPath $Result)) {
        Stop-Build "jpackage finished, but $Result does not exist."
    }
} finally {
    $env:PATH = $OldPath
    Pop-Location
}

Write-Step 'Done'
$Bytes = (Get-ChildItem -LiteralPath $Result -Recurse -File | Measure-Object -Property Length -Sum).Sum
Write-Host ('{0} ({1:N0} MB)' -f $Result, ($Bytes / 1MB))
