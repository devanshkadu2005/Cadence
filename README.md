# Cadence

An Android app for tracking meals, supplements, gym sessions and spending —
built for daily personal use, with no server and no account required.

---

## What it does

**Home** — a dashboard you arrange yourself. Calorie ring, macro bars, today's
workout, muscle map, weekly activity, supplements, spending, streak and quick
actions. Reorder them, hide the ones you don't want.

**Meals** — build meals from your own foods with per-unit nutrition. Macros
recalculate live as you adjust quantities. Tick off daily supplements.

**Gym** — pick a split, log sets with reps and weight. Sessions stay as drafts
until you explicitly save, so an accidental start can be discarded. Untick a set
to correct it, add extra sets freely.

**Budget** — log expenses, see today's and this month's totals, swipe to delete.

**History** — every day expanded: what you ate, what you took, what you trained
with a shaded body map, and what you spent.

Nothing is hardcoded. Foods, meals, supplements, splits and exercises are all
editable from Settings.

## Privacy

Cadence has no backend. Everything lives in a local database on your device.

If you sign in with Google, backups go to the `appDataFolder` of **your own**
Google Drive — a private per-app folder that doesn't appear among your normal
Drive files and that only Cadence can read. The developer never receives or can
access your data.

No analytics. No ads. No tracking. Signing in is entirely optional; the app is
fully functional offline.

See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Install

No APK has been published yet, so build it from source (below). To install a
built APK:

Android will warn about installing outside the Play Store — expected for any
sideloaded app:

1. Tap the downloaded APK
2. When Android says installing from this source isn't allowed, tap
   **Settings** and enable it for your browser or Files app
3. Go back and tap **Install**
4. If Play Protect shows "unsafe app blocked", tap **More details →
   Install anyway**

Requires Android 8.0 (API 26) or newer.

## Built with

| | |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Database | Room + Kotlin Flow |
| Architecture | MVVM, no DI framework |
| Background work | WorkManager (nightly backup) |
| Sync | Google Drive `appdata` via Credential Manager + OkHttp |
| Blur | [Haze](https://github.com/chrisbanes/haze) |
| Images | Coil |

## Building

```bash
git clone https://github.com/devanshkadu2005/Cadence.git
cd Cadence
./gradlew assembleDebug
```

Needs the Android SDK and Java 17 to 21. The Java bundled with recent Android
Studio is too new for this Gradle version, so point `JAVA_HOME` at 17 or 21.

Open in Android Studio and hit Run, or `./gradlew installDebug` with a device
connected.

The app works without signing in. The Google client ID in the code is mine, and
Google only accepts it from builds signed with my key. To use sync in your own
build, set up your own: [docs/SYNC_SETUP.md](docs/SYNC_SETUP.md).

For release builds and sharing, see [docs/SHARE_APK.md](docs/SHARE_APK.md).

## Releasing an update

```powershell
powershell -ExecutionPolicy Bypass -File .\release.ps1
```

Bumps the version, builds, installs to your phone, waits for you to confirm it
works, then commits, tags, pushes and publishes a GitHub Release with the APK
attached.

The published APK is the exact binary you tested. That is deliberate: building
in CI would publish a different build than the one verified, and would require
the signing keystore to be uploaded to GitHub Secrets.

## Project layout

```
app/src/main/java/com/devansh/cadence/
├── data/         Room entities, DAOs, repository, session, sync snapshots
├── domain/       Muscle groups, macro maths, seed presets, legal text
├── sync/         Google auth, Drive sync, nightly backup worker
├── ui/
│   ├── theme/    Per-section colour schemes, type, motion, glass
│   ├── components/  Muscle map, set row, swipe-to-delete
│   ├── home/     Customisable dashboard
│   ├── meals/    ├── gym/    ├── budget/    ├── history/
│   ├── settings/ Profile and the food/meal/supplement/split editors
│   └── welcome/  First-launch consent gate
└── util/
```

## Docs

- [SYNC_SETUP.md](docs/SYNC_SETUP.md) — enabling Google Drive sync
- [SHARE_APK.md](docs/SHARE_APK.md) — building and sharing a release APK
- [PUBLISHING.md](docs/PUBLISHING.md) — developer verification and Play Store
- [DESIGN.md](docs/DESIGN.md) — colour system, dashboard spec, motion

## Licence

[MIT](LICENSE). The bundled Manrope and Quicksand fonts are under the SIL Open
Font Licence.
