# Cadence - build, tag, push and publish a GitHub Release
#
#   powershell -ExecutionPolicy Bypass -File .\release.ps1
#
# One command for the whole update cycle:
#   bump version -> build -> install to your phone -> you confirm it works
#   -> commit -> tag -> push -> publish Release with the APK attached
#
# The APK uploaded is the exact file you just tested. That is the reason this
# runs locally rather than in GitHub Actions: CI would rebuild from source and
# publish a different binary than the one you verified, and it would need your
# signing keystore uploaded to GitHub Secrets.
#
# Pure ASCII - Windows PowerShell 5.1 reads .ps1 as Windows-1252 without a BOM.
# ErrorActionPreference is Continue because git writes normal output to stderr.

$ErrorActionPreference = "Continue"
$Root = $PSScriptRoot
$BuildFile = Join-Path $Root "app\build.gradle.kts"
$Apk = Join-Path $Root "app\build\outputs\apk\release\app-release.apk"

function Step($n, $t) { Write-Host "`n[$n] $t" -ForegroundColor Cyan }
function Ok($t)       { Write-Host "    $t" -ForegroundColor Green }
function Note($t)     { Write-Host "    $t" -ForegroundColor Yellow }
function Bad($t)      { Write-Host "    $t" -ForegroundColor Red }

Set-Location $Root
Write-Host "Cadence release" -ForegroundColor White

# ---------------------------------------------------------------------------
Step 1 "Reading current version"

$BuildText = Get-Content $BuildFile -Raw
if ($BuildText -notmatch 'versionCode\s*=\s*(\d+)') {
    Bad "Could not find versionCode in app/build.gradle.kts"
    exit 1
}
$CurrentCode = [int]$Matches[1]

if ($BuildText -notmatch 'versionName\s*=\s*"([^"]+)"') {
    Bad "Could not find versionName in app/build.gradle.kts"
    exit 1
}
$CurrentName = $Matches[1]

Ok "Current: $CurrentName (build $CurrentCode)"

$NewCode = $CurrentCode + 1
$NewName = Read-Host "    New version name [$CurrentName -> press Enter to keep]"
if ([string]::IsNullOrWhiteSpace($NewName)) { $NewName = $CurrentName }

# versionCode must always increase or Android refuses to install the update
# over an existing install.
$BuildText = $BuildText -replace 'versionCode\s*=\s*\d+', "versionCode = $NewCode"
$BuildText = $BuildText -replace 'versionName\s*=\s*"[^"]+"', "versionName = `"$NewName`""
Set-Content -Path $BuildFile -Value $BuildText -Encoding UTF8 -NoNewline

Ok "Bumped to: $NewName (build $NewCode)"

$Tag = "v$NewName"
if ($NewName -eq $CurrentName) {
    $Tag = "v$NewName-build$NewCode"
    Note "Version name unchanged, tagging as $Tag"
}

# ---------------------------------------------------------------------------
Step 2 "Building release APK"

if (Test-Path $Apk) { Remove-Item $Apk -Force }

& .\gradlew.bat assembleRelease
if ($LASTEXITCODE -ne 0) {
    Bad "Build failed. Version numbers were already bumped - revert if needed."
    exit 1
}
if (-not (Test-Path $Apk)) {
    Bad "Build succeeded but no APK at $Apk"
    exit 1
}

$SizeMb = [math]::Round((Get-Item $Apk).Length / 1MB, 1)
Ok "Built. $SizeMb MB"

# ---------------------------------------------------------------------------
Step 3 "Install and test on your device"

$DoInstall = Read-Host "    Install to connected device now? [Y/n]"
if ($DoInstall -ne "n") {
    & .\gradlew.bat installRelease
    if ($LASTEXITCODE -ne 0) {
        Note "Install failed - no device connected? You can install the APK by hand."
    } else {
        Ok "Installed."
    }
}

Write-Host ""
Note "Test it properly before publishing. At minimum:"
Note "  - app opens, welcome/consent screen behaves"
Note "  - log a meal, a workout, an expense"
Note "  - Drive backup AND restore (R8 breaks serialization silently)"
Write-Host ""

$Confirm = Read-Host "    Publish this build? Type 'yes' to continue"
if ($Confirm -ne "yes") {
    Note "Stopped. Nothing pushed."
    Note "Version numbers in build.gradle.kts are already bumped."
    exit 0
}

# ---------------------------------------------------------------------------
Step 4 "Committing and tagging"

git add -A | Out-Null
git diff --cached --quiet
if ($LASTEXITCODE -ne 0) {
    git commit -q -m "Release $NewName (build $NewCode)"
    Ok "Committed."
} else {
    Ok "Nothing to commit."
}

git rev-parse $Tag 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) {
    Bad "Tag $Tag already exists."
    Note "Delete it first:  git tag -d $Tag ; git push origin :refs/tags/$Tag"
    exit 1
}

git tag -a $Tag -m "Cadence $NewName"
Ok "Tagged $Tag"

# ---------------------------------------------------------------------------
Step 5 "Pushing"

git push origin main
if ($LASTEXITCODE -ne 0) { Bad "Push failed."; exit 1 }

git push origin $Tag
if ($LASTEXITCODE -ne 0) { Bad "Tag push failed."; exit 1 }

Ok "Pushed."

# ---------------------------------------------------------------------------
Step 6 "Publishing the Release"

$Gh = Get-Command gh -ErrorAction SilentlyContinue

if (-not $Gh) {
    Write-Host ""
    Note "GitHub CLI not installed - finish the release by hand:"
    Note "  1. github.com/devanshkadu2005/Cadence/releases/new"
    Note "  2. Choose existing tag: $Tag"
    Note "  3. Title: Cadence $NewName"
    Note "  4. Attach: $Apk"
    Note "  5. Publish"
    Write-Host ""
    Note "To automate this next time:  winget install GitHub.cli"
    Note "then:  gh auth login"
    explorer.exe "/select,$Apk"
    exit 0
}

# Auth check. gh writes status to stderr, hence the redirect.
gh auth status 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Note "Not signed in to GitHub CLI. Run:  gh auth login"
    exit 1
}

$Notes = @"
Cadence $NewName

Install: download the APK below and open it on your phone.
Android will warn about installing outside the Play Store - that is normal
for any sideloaded app. Tap Settings, allow this source, then Install.

Requires Android 8.0 or newer.

Existing users: this installs over your current version and keeps all data.
"@

gh release create $Tag $Apk `
    --title "Cadence $NewName" `
    --notes $Notes

if ($LASTEXITCODE -ne 0) {
    Bad "Release creation failed."
    Note "The tag is pushed, so you can finish at:"
    Note "  github.com/devanshkadu2005/Cadence/releases/new"
    exit 1
}

Write-Host ""
Write-Host "Published." -ForegroundColor Green
Write-Host "  https://github.com/devanshkadu2005/Cadence/releases/latest" -ForegroundColor White
Write-Host ""
Write-Host "The README download badge now points at this build." -ForegroundColor White
