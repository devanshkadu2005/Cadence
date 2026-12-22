# Cadence

An Android app for tracking meals, supplements, gym sessions and spending in one place.

https://github.com/user-attachments/assets/df77b819-e7df-46f3-a8cd-cc2df32600d9

![Cadence screens: home, meals, gym, muscle map and spending](docs/screens.jpg)

The video and screenshots use made-up data.

## What it does

- Log meals with calories and macros, and tick off daily supplements.
- Log gym sets and see which muscles you trained; log expenses and see daily and monthly totals.
- Works offline with no account; signing in with Google adds backup to your own Drive.

## How it works

```mermaid
flowchart LR
    UI[Compose screens] --> VM[ViewModels]
    VM --> Repo[CadenceRepository]
    Repo <--> DB[(Room database)]
    Worker[Nightly WorkManager job] --> Sync[DriveSyncManager]
    VM -->|Back up / Restore| Sync
    Sync <--> Repo
    Sync <-->|one JSON file| Drive[(Your Google Drive<br/>hidden app folder)]
```

1. You log something on a screen, and its ViewModel passes it to `CadenceRepository`.
2. The repository saves it in the Room database, tagged with the current owner: signed out, or your Google account.
3. Screens watch the database through Kotlin Flow, so totals, rings and the muscle map update by themselves.
4. **Back up**, or a nightly job, turns your data into one JSON file and uploads it to a hidden app folder in your Drive. The dashboard arrangement is not included.
5. **Restore** downloads that file and replaces the phone's data in one transaction, so a failed restore changes nothing.

## Tech stack

| Tool | Why |
|---|---|
| Kotlin, Jetpack Compose, Material 3 | Screens redraw from state, so there is no manual view updating |
| Room | Checks SQL at build time and returns Flows the screens can watch |
| MVVM, no DI framework | One repository and a few ViewModels are easy to wire by hand |
| WorkManager | Runs the nightly backup when the app is closed and the phone is online |
| Credential Manager, Drive `appdata` scope | No server to run; the app can only see its own files in your Drive |
| OkHttp | Backup needs a few REST calls, without the heavier Google API client |
| kotlinx.serialization | Turns the data into the backup JSON file |
| Haze | Background blur; pinned to 1.2.2 because later versions force a newer Compose |
| Coil | Loads the profile photo |

## Run it locally

You need the Android SDK and Java 17 to 21. The Java bundled with recent Android Studio is too new for this Gradle version. In PowerShell:

```powershell
git clone https://github.com/devanshkadu2005/Cadence.git
cd Cadence
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"   # change to your JDK folder
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

The APK is written to `app\build\outputs\apk\debug\`. To put it on a phone with USB debugging on, run `.\gradlew.bat installDebug`. It needs Android 8.0 or newer.

The Google client ID in the code is mine, and Google only accepts it from builds signed with my key. To use sync in your own build, follow [docs/SYNC_SETUP.md](docs/SYNC_SETUP.md). For a release APK, see [docs/SHARE_APK.md](docs/SHARE_APK.md). What the app stores is described in [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## My role

This is a solo project. I designed and built the app.

## Credits

Blur by [Haze](https://github.com/chrisbanes/haze). Fonts: Manrope and Quicksand (SIL Open Font Licence). Code under the [MIT licence](LICENSE).
