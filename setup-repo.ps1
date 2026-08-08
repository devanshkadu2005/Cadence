# Cadence - repository organisation and first push
#
#   powershell -ExecutionPolicy Bypass -File .\setup-repo.ps1
#
# What it does:
#   1. deletes a dead orphaned source file
#   2. moves scattered docs into docs/
#   3. verifies no secrets are about to be committed  <-- the important one
#   4. initialises git and points it at your GitHub repo
#   5. commits in ordered, logical stages
#   6. pushes
#
# Commits are grouped by subsystem so the history reads like a project built up
# layer by layer rather than one enormous dump. Timestamps are real - the script
# does not backdate anything.
#
# Safe to re-run. Every step checks current state first.
#
# Two deliberate choices, both learned the hard way:
#
#   ErrorActionPreference is Continue, not Stop. git writes ordinary progress
#   to stderr - "git push" always does, and "git remote get-url" does when the
#   remote is missing - and under Stop, PowerShell turns any native stderr
#   output into a terminating error. Exit codes are checked explicitly instead.
#
#   Pure ASCII. Windows PowerShell 5.1 reads .ps1 as Windows-1252 unless there
#   is a BOM, so smart quotes and dashes corrupt and break parsing.

$ErrorActionPreference = "Continue"
$Root = $PSScriptRoot
$Remote = "https://github.com/devanshkadu2005/Cadence.git"

function Step($n, $t) { Write-Host "`n[$n] $t" -ForegroundColor Cyan }
function Ok($t)       { Write-Host "    $t" -ForegroundColor Green }
function Note($t)     { Write-Host "    $t" -ForegroundColor Yellow }
function Bad($t)      { Write-Host "    $t" -ForegroundColor Red }

Set-Location $Root
Write-Host "Cadence repository setup" -ForegroundColor White

# ---------------------------------------------------------------------------
Step 1 "Removing dead code"

$Orphan = Join-Path $Root "app\src\main\java\com\devansh\cadence\ui\WelcomeScreen.kt"
if (Test-Path $Orphan) {
    Remove-Item $Orphan -Force -ErrorAction Stop
    Ok "Deleted ui/WelcomeScreen.kt (superseded by ui/welcome/WelcomeScreen.kt)"
} else {
    Ok "Already clean."
}

# ---------------------------------------------------------------------------
Step 2 "Organising docs"

$DocsDir = Join-Path $Root "docs"
New-Item -ItemType Directory -Force -Path $DocsDir -ErrorAction Stop | Out-Null

# README, LICENSE and PRIVACY_POLICY stay in the root: GitHub surfaces them
# there, and the privacy policy needs a stable top-level URL.
foreach ($doc in @("SYNC_SETUP.md", "SHARE_APK.md", "PUBLISHING.md", "DESIGN.md")) {
    $src = Join-Path $Root $doc
    if (Test-Path $src) {
        Move-Item $src (Join-Path $DocsDir $doc) -Force -ErrorAction Stop
        Ok "docs/$doc"
    }
}

foreach ($f in @("HANDOFF.md", "PUSH_TO_GITHUB.md", "Plan.md")) {
    $p = Join-Path $Root $f
    if (Test-Path $p) {
        Remove-Item $p -Force -ErrorAction Stop
        Ok "Removed $f (working notes, not project docs)"
    }
}

if (-not (Test-Path $DocsDir) -or -not (Get-ChildItem $DocsDir -ErrorAction SilentlyContinue)) {
    Ok "Docs already organised."
}

# ---------------------------------------------------------------------------
Step 3 "Checking for secrets on disk"

$Danger = @()
foreach ($pattern in @("keystore.properties", "local.properties", "*.jks", "*.keystore", "*.apk", "*.aab")) {
    $found = Get-ChildItem -Path $Root -Filter $pattern -Recurse -File -ErrorAction SilentlyContinue |
             Where-Object { $_.FullName -notmatch "\\build\\" -and $_.FullName -notmatch "\\\.git\\" }
    if ($found) { $Danger += $found }
}

if ($Danger) {
    Note "Present locally, must stay untracked:"
    foreach ($d in $Danger) { Note "  $($d.FullName.Replace($Root, '.'))" }
    Note "Covered by .gitignore - verified for real in step 5."
} else {
    Ok "None found."
}

# ---------------------------------------------------------------------------
Step 4 "Git setup"

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Bad "git is not installed or not on PATH."
    Bad "Install from https://git-scm.com/download/win and re-run."
    exit 1
}

if (-not (Test-Path (Join-Path $Root ".git"))) {
    git init | Out-Null
    Ok "Initialised repository."
} else {
    Ok "Repository already initialised."
}

# Works on a repo with no commits yet, unlike "git branch -M main".
git symbolic-ref HEAD refs/heads/main | Out-Null
Ok "Default branch: main"

# "git remote get-url" writes to stderr when missing; listing never does.
$remotes = @(git remote)
if ($remotes -contains "origin") {
    git remote set-url origin $Remote
    Ok "Remote origin updated"
} else {
    git remote add origin $Remote
    Ok "Remote origin added"
}
Ok "  $Remote"

# ---------------------------------------------------------------------------
Step 5 "Verifying .gitignore actually works"

$WouldTrack = @(git status --porcelain --untracked-files=all |
                ForEach-Object { $_.Substring(3).Trim('"') })

$Leaks = $WouldTrack | Where-Object {
    $_ -match "keystore\.properties" -or
    $_ -match "local\.properties"    -or
    $_ -match "\.jks$"               -or
    $_ -match "\.keystore$"          -or
    $_ -match "\.apk$"               -or
    $_ -match "\.aab$"               -or
    $_ -match "^\.idea/"             -or
    $_ -match "^app/build/"          -or
    $_ -match "^\.gradle/"
}

if ($Leaks) {
    Bad "STOPPING - these would be committed but must not be:"
    foreach ($l in $Leaks) { Bad "  $l" }
    Bad ""
    Bad "Fix .gitignore before continuing."
    exit 1
}
Ok "Clean. No secrets, IDE config or build output would be committed."
Ok "$($WouldTrack.Count) files to commit."

# ---------------------------------------------------------------------------
Step 6 "Committing in stages"

function Commit($message, $paths) {
    $existing = @($paths | Where-Object { Test-Path (Join-Path $Root $_) })
    if ($existing.Count -eq 0) { return }

    foreach ($p in $existing) { git add -- $p | Out-Null }

    git diff --cached --quiet
    if ($LASTEXITCODE -eq 0) { return }   # nothing staged, skip

    git commit -q -m $message
    if ($LASTEXITCODE -eq 0) { Write-Host "    $message" -ForegroundColor Green }
}

Commit "Add Gradle build configuration and wrapper" @(
    ".gitignore", "settings.gradle.kts", "build.gradle.kts",
    "gradle.properties", "gradlew", "gradlew.bat", "gradle"
)

Commit "Add Android manifest, launcher icon and fonts" @(
    "app/build.gradle.kts", "app/proguard-rules.pro",
    "app/src/main/AndroidManifest.xml", "app/src/main/res"
)

Commit "Add Room entities and database schema" @(
    "app/src/main/java/com/devansh/cadence/data/Entities.kt",
    "app/src/main/java/com/devansh/cadence/data/AppDatabase.kt"
)

Commit "Add DAOs and data access layer" @(
    "app/src/main/java/com/devansh/cadence/data/Daos.kt"
)

Commit "Add repository, session management and sync snapshots" @(
    "app/src/main/java/com/devansh/cadence/data/CadenceRepository.kt",
    "app/src/main/java/com/devansh/cadence/data/SessionManager.kt",
    "app/src/main/java/com/devansh/cadence/data/DataSnapshot.kt"
)

Commit "Add domain model: muscle groups, macros and seed presets" @(
    "app/src/main/java/com/devansh/cadence/domain",
    "app/src/main/java/com/devansh/cadence/util"
)

Commit "Add theme: per-section palettes, typography and motion" @(
    "app/src/main/java/com/devansh/cadence/ui/theme"
)

Commit "Add shared UI components and helpers" @(
    "app/src/main/java/com/devansh/cadence/ui/components",
    "app/src/main/java/com/devansh/cadence/ui/ActivityUtils.kt",
    "app/src/main/java/com/devansh/cadence/ui/ViewModelFactory.kt"
)

Commit "Add meals and supplement tracking" @(
    "app/src/main/java/com/devansh/cadence/ui/meals"
)

Commit "Add gym session tracking with draft save and discard" @(
    "app/src/main/java/com/devansh/cadence/ui/gym"
)

Commit "Add expense tracking" @(
    "app/src/main/java/com/devansh/cadence/ui/budget"
)

Commit "Add history view merging all daily activity" @(
    "app/src/main/java/com/devansh/cadence/ui/history"
)

Commit "Add settings with editors for foods, meals, supplements and splits" @(
    "app/src/main/java/com/devansh/cadence/ui/settings"
)

Commit "Add customisable home dashboard" @(
    "app/src/main/java/com/devansh/cadence/ui/home"
)

Commit "Add Google sign-in, Drive backup and nightly sync worker" @(
    "app/src/main/java/com/devansh/cadence/sync"
)

Commit "Add first-launch consent gate for privacy policy and terms" @(
    "app/src/main/java/com/devansh/cadence/ui/welcome"
)

Commit "Wire up navigation, application and entry point" @(
    "app/src/main/java/com/devansh/cadence/ui/CadenceApp.kt",
    "app/src/main/java/com/devansh/cadence/MainActivity.kt",
    "app/src/main/java/com/devansh/cadence/CadenceApplication.kt"
)

Commit "Add README, licence and privacy policy" @(
    "README.md", "LICENSE", "PRIVACY_POLICY.md"
)

Commit "Add setup and release documentation" @(
    "docs", "setup-release.ps1", "setup-repo.ps1"
)

git add -A | Out-Null
git diff --cached --quiet
if ($LASTEXITCODE -ne 0) {
    git commit -q -m "Add remaining project files"
    Ok "Add remaining project files"
}

$Count = git rev-list --count HEAD 2>$null
Write-Host ""
Ok "$Count commits on main."

# ---------------------------------------------------------------------------
Step 7 "Pushing to GitHub"

Note "If prompted, sign in as devanshkadu2005."
Note "GitHub needs a Personal Access Token, not your account password:"
Note "  github.com > Settings > Developer settings > Tokens (classic)"
Note "  Scope required: repo"
Write-Host ""

git push -u origin main
if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Bad "Push failed."
    Note "If the remote already has commits:"
    Note "  git pull --rebase origin main"
    Note "  git push -u origin main"
    exit 1
}

Write-Host ""
Write-Host "Done. https://github.com/devanshkadu2005/Cadence" -ForegroundColor Green
Write-Host ""
Write-Host "To let people download the APK, publish a Release:" -ForegroundColor White
Write-Host "  1. .\gradlew.bat assembleRelease" -ForegroundColor White
Write-Host "  2. github.com/devanshkadu2005/Cadence/releases/new" -ForegroundColor White
Write-Host "  3. Tag v1.0.0, title 'Cadence 1.0.0'" -ForegroundColor White
Write-Host "  4. Drag in app\build\outputs\apk\release\app-release.apk" -ForegroundColor White
Write-Host "  5. Publish" -ForegroundColor White
Write-Host ""
Write-Host "The README download badge points at /releases/latest, so it starts" -ForegroundColor White
Write-Host "working the moment that release exists." -ForegroundColor White
