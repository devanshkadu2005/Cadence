# Cadence - release setup and build
#
# Automates everything that CAN be automated on your machine:
#   1. finds keytool
#   2. creates your release keystore (once)
#   3. writes keystore.properties
#   4. prints the SHA-1 / SHA-256 you paste into Google Cloud
#   5. builds the release APK
#
# Run from the project root, in PowerShell:
#
#   powershell -ExecutionPolicy Bypass -File .\setup-release.ps1
#
# Safe to re-run. If the keystore already exists it is never overwritten -
# it just reprints the fingerprints and rebuilds.
#
# NOTE: this file is deliberately pure ASCII. Windows PowerShell 5.1 reads
# .ps1 files as Windows-1252 unless they have a UTF-8 BOM, so any smart
# quote or em dash becomes mojibake and breaks parsing.

$ErrorActionPreference = "Stop"

$ProjectRoot  = $PSScriptRoot
$KeystoreDir  = Join-Path $env:USERPROFILE "AndroidKeys"
$KeystorePath = Join-Path $KeystoreDir "cadence-release.jks"
$PropsPath    = Join-Path $ProjectRoot "keystore.properties"
$Alias        = "cadence"

function Write-Step($n, $text) { Write-Host "`n[$n] $text" -ForegroundColor Cyan }
function Write-Ok($text)       { Write-Host "    $text" -ForegroundColor Green }
function Write-Note($text)     { Write-Host "    $text" -ForegroundColor Yellow }

Write-Host "Cadence release setup" -ForegroundColor White

# ---------------------------------------------------------------------------
# 1. Locate keytool
# ---------------------------------------------------------------------------
Write-Step 1 "Locating keytool"

$KeytoolCandidates = @()
if ($env:JAVA_HOME) { $KeytoolCandidates += (Join-Path $env:JAVA_HOME "bin\keytool.exe") }
$KeytoolCandidates += @(
    "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe",
    "C:\Program Files\Android\Android Studio\jre\bin\keytool.exe",
    "$env:LOCALAPPDATA\Programs\Android Studio\jbr\bin\keytool.exe"
)

$Keytool = $KeytoolCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $Keytool) {
    $onPath = Get-Command keytool -ErrorAction SilentlyContinue
    if ($onPath) { $Keytool = $onPath.Source }
}
if (-not $Keytool) {
    Write-Host ""
    Write-Host "Could not find keytool." -ForegroundColor Red
    Write-Host "It ships with Android Studio. Set JAVA_HOME to Android Studio's" -ForegroundColor Red
    Write-Host "jbr folder and re-run, for example:" -ForegroundColor Red
    Write-Host '  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"' -ForegroundColor Red
    exit 1
}
Write-Ok "Found: $Keytool"

# ---------------------------------------------------------------------------
# 2. Create the keystore (only if missing)
# ---------------------------------------------------------------------------
Write-Step 2 "Release keystore"

if (Test-Path $KeystorePath) {
    Write-Ok "Already exists at $KeystorePath - leaving it alone."
    $Secure = Read-Host "    Enter its password" -AsSecureString
    $PlainPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secure))
} else {
    Write-Note "This key IS your app's identity. If you lose it you can never"
    Write-Note "update Cadence again - users would have to uninstall and reinstall."
    Write-Note "It will be created at:"
    Write-Note "  $KeystorePath"
    Write-Note "Back that file up somewhere safe, outside the project folder."
    Write-Host ""

    $p1 = Read-Host "    Choose a keystore password (min 6 chars)" -AsSecureString
    $p2 = Read-Host "    Confirm password" -AsSecureString
    $PlainPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($p1))
    $Confirm = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($p2))

    if ($PlainPassword -ne $Confirm) {
        Write-Host ""
        Write-Host "Passwords do not match." -ForegroundColor Red
        exit 1
    }
    if ($PlainPassword.Length -lt 6) {
        Write-Host ""
        Write-Host "Password too short." -ForegroundColor Red
        exit 1
    }

    New-Item -ItemType Directory -Force -Path $KeystoreDir | Out-Null

    & $Keytool -genkeypair -v `
        -keystore $KeystorePath `
        -alias $Alias `
        -keyalg RSA -keysize 2048 -validity 10000 `
        -storepass $PlainPassword -keypass $PlainPassword `
        -dname "CN=Devansh Kadu, OU=Personal, O=Cadence, C=IN"

    if ($LASTEXITCODE -ne 0) {
        Write-Host ""
        Write-Host "keytool failed." -ForegroundColor Red
        exit 1
    }
    Write-Ok "Created."
}

# ---------------------------------------------------------------------------
# 3. keystore.properties
# ---------------------------------------------------------------------------
Write-Step 3 "Writing keystore.properties"

$StoreFileForGradle = $KeystorePath -replace '\\', '/'
$PropsContent = @"
storeFile=$StoreFileForGradle
storePassword=$PlainPassword
keyAlias=$Alias
keyPassword=$PlainPassword
"@
Set-Content -Path $PropsPath -Value $PropsContent -Encoding UTF8

Write-Ok "Written. It is gitignored - never commit this file."

# ---------------------------------------------------------------------------
# 4. Fingerprints
# ---------------------------------------------------------------------------
Write-Step 4 "Certificate fingerprints"

$FingerprintOutput = & $Keytool -list -v -keystore $KeystorePath -alias $Alias -storepass $PlainPassword
if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Write-Host "Could not read the keystore. Wrong password?" -ForegroundColor Red
    exit 1
}

$Sha1Line   = $FingerprintOutput | Select-String "SHA1:"   | Select-Object -First 1
$Sha256Line = $FingerprintOutput | Select-String "SHA256:" | Select-Object -First 1
$Sha1   = $Sha1Line.ToString().Split(":", 2)[1].Trim()
$Sha256 = $Sha256Line.ToString().Split(":", 2)[1].Trim()

Write-Host ""
Write-Host "    SHA-1   $Sha1" -ForegroundColor White
Write-Host "    SHA-256 $Sha256" -ForegroundColor White

try {
    Set-Clipboard -Value $Sha1
    Write-Host ""
    Write-Ok "SHA-1 copied to clipboard."
} catch {
    Write-Host ""
    Write-Note "Could not copy to clipboard - copy the SHA-1 above by hand."
}

Write-Host ""
Write-Note "MANUAL STEP. Google Sign-In fails in release builds without this:"
Write-Note "  1. Open https://console.cloud.google.com/auth/clients"
Write-Note "  2. Create client, type Android"
Write-Note "  3. Package name: com.devansh.cadence"
Write-Note "  4. SHA-1: paste from clipboard"
Write-Host ""
Read-Host "    Press Enter once done, or now to build anyway" | Out-Null

# ---------------------------------------------------------------------------
# 5. Build
# ---------------------------------------------------------------------------
Write-Step 5 "Building release APK. This takes a few minutes."

$BuildFailed = $false
Push-Location $ProjectRoot
try {
    & .\gradlew.bat assembleRelease
    if ($LASTEXITCODE -ne 0) { $BuildFailed = $true }
} finally {
    Pop-Location
}

if ($BuildFailed) {
    Write-Host ""
    Write-Host "Build failed. Scroll up for the error." -ForegroundColor Red
    exit 1
}

$Apk = Join-Path $ProjectRoot "app\build\outputs\apk\release\app-release.apk"
if (Test-Path $Apk) {
    $SizeMb = [math]::Round((Get-Item $Apk).Length / 1MB, 1)
    Write-Host ""
    Write-Host "Done." -ForegroundColor Green
    Write-Host "  APK:  $Apk" -ForegroundColor White
    Write-Host "  Size: $SizeMb MB" -ForegroundColor White
    Write-Host ""
    Write-Host "Before sharing, install on your own phone and verify that Drive" -ForegroundColor Yellow
    Write-Host "backup AND restore both work. R8 runs in release builds and can" -ForegroundColor Yellow
    Write-Host "break serialization in ways the debug build never shows." -ForegroundColor Yellow
    Write-Host ""
    Write-Host "  .\gradlew.bat installRelease" -ForegroundColor White

    explorer.exe "/select,$Apk"
} else {
    Write-Host ""
    Write-Host "Build reported success but no APK was found." -ForegroundColor Red
    exit 1
}
