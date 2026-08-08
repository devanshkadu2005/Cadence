# Publishing Cadence

How to verify the app and get it onto Google Play. Written for a solo developer
publishing a personal app.

## Read this first — pick your route

"Public", "safe", "verified" and "shareable APK" are four different things, and
the cheapest route depends on which you actually want.

| | Free limited distribution | Play Console |
|---|---|---|
| Cost | Free | $25 one-off |
| Government ID | Not required | Required |
| Reach | Up to 20 devices | Unlimited |
| Closed test | None | 12 testers × 14 days (personal accounts) |
| Distribution | Sideloaded APK | Play Store listing |
| Review | None | Yes, days to weeks |

**For an app you and some friends use, take the free route.** It exists
specifically for hobbyists and students, needs only an email address, and gets
you a *verified* developer identity without paying or handing over ID.

### Why verification now matters even for sideloading

Google is rolling out **Android developer verification**: on certified Android
devices, apps must come from a registered developer — including sideloaded ones.

Timeline as it stands:

- **April 2026** — "Android Developer Verifier" appears in system settings
- **August 2026** — free limited-distribution accounts and the new advanced
  sideloading flow launch globally
- **30 September 2026** — enforcement begins in **Brazil, Indonesia, Singapore
  and Thailand** only
- **2027 onward** — expands globally

**India is not in the first enforcement wave**, so a plain sideloaded APK still
installs normally today. But the direction is clear, and registering costs you
nothing, so do it before you hand the APK around.

Unregistered apps will still be installable afterwards via ADB or the "advanced
flow", but that path is deliberately awkward — not something to ask a friend to
do.

---

## Part 1 — Verify the app works

### 1.1 Build a release variant

Debug builds can't be published. Release builds also behave differently — code
shrinking is on, and that can break things debug never surfaced.

```bash
./gradlew assembleRelease
```

### 1.2 Create a signing key

This key **is your app's identity forever**. Lose it and you cannot update your
own app — you'd have to publish a new listing under a new package name.

```bash
keytool -genkey -v -keystore cadence-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias cadence
```

Store `cadence-release.jks` and its passwords somewhere backed up and **outside
the repo**. Put the credentials in `keystore.properties` (gitignored):

```properties
storeFile=/absolute/path/to/cadence-release.jks
storePassword=...
keyAlias=cadence
keyPassword=...
```

Then wire it into `app/build.gradle.kts`:

```kotlin
val keystoreProperties = java.util.Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(f.inputStream())
}

android {
    signingConfigs {
        create("release") {
            if (keystoreProperties.isNotEmpty()) {
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }
}
```

Add to `.gitignore`:

```
keystore.properties
*.jks
```

### 1.3 Re-register your release SHA-1 with Google

Critical and easy to miss: **Google Sign-In will fail in the release build**
until you add the release key's fingerprint as a *second* Android OAuth client.
Your debug SHA-1 only covers debug builds.

```bash
keytool -list -v -keystore cadence-release.jks -alias cadence
```

Add that SHA-1 as a new Android client in Google Auth Platform → Clients
(package `com.devansh.cadence`). Keep the debug one too.

If you use Play App Signing (recommended, and default for new apps), Google
re-signs your app with *their* key. You must then also register the SHA-1 that
Play Console shows under **Setup → App integrity → App signing key certificate**.
Miss this and sign-in works in your local release build but fails for everyone
who installs from Play.

### 1.4 Test the release build on device

```bash
./gradlew installRelease
```

Walk the whole app. Minification is the thing to watch — R8 can strip classes
that are only referenced reflectively. Specifically check:

- Room queries still work (Room generates code, usually fine)
- **kotlinx.serialization still works** — this is the likely breakage. Drive
  backup/restore serialises `DataSnapshot`; if R8 strips serializers, it fails
  only in release. If so, add to `proguard-rules.pro`:
  ```
  -keepattributes *Annotation*, InnerClasses
  -dontnote kotlinx.serialization.**
  -keepclassmembers class com.devansh.cadence.data.** {
      *** Companion;
  }
  -keepclasseswithmembers class com.devansh.cadence.data.** {
      kotlinx.serialization.KSerializer serializer(...);
  }
  ```
- Google Sign-In (needs 1.3 done first)
- Drive backup **and** restore round-trip

### 1.5 Pre-launch checks

- Rotate the screen on every tab — Compose state should survive
- Airplane mode — app works fully offline, sync fails gracefully
- Fresh install — welcome screen, seeding, no crash on empty data
- Dark and light mode
- Font scaling at 130%+ (Settings → Display → Font size) — text shouldn't clip
- `./gradlew lint` and read `app/build/reports/lint-results-debug.html`

---

## Part 2 — Legal requirements

You cannot skip these. Play rejects apps without them.

### 2.1 Privacy policy

**Required**, because the app collects personal data (Google account, and health
data via meals and workouts). It must be a publicly reachable URL — a GitHub
Pages site is fine and free.

It must state what you collect, why, where it goes, and how users delete it. For
Cadence, honestly:

- Google account identifier and email, used to separate one user's data from
  another
- Meals, supplements, workouts, expenses — stored **on the device**
- Backups go to **the user's own Google Drive appDataFolder**; you as developer
  never receive or can access their data
- No analytics, no ads, no third-party sharing
- Deletion: uninstalling removes local data; the Drive backup is deleted from
  the user's own Drive

That last point is genuinely strong for your data-safety form — there is no
server, so there is no data collection by you in Play's sense.

### 2.2 Data safety form

Declare in Play Console → App content → Data safety:

- Personal info → Email address → collected, not shared, for app functionality
- Health and fitness → collected, not shared, for app functionality
- Financial info → the expense tracking counts here
- Encrypted in transit: yes (HTTPS to Drive)
- Users can request deletion: yes

Be accurate. Mismatches between this form and actual behaviour are a common
cause of suspension.

### 2.3 Restricted-permission declaration

You're using the narrow `drive.appdata` scope, which is **not** a restricted
scope and does **not** require Google's OAuth verification or a security
assessment. Broad Drive scopes do. Staying on `appdata` avoids that entirely —
worth not changing.

However, to move your Google Cloud OAuth consent screen out of **Testing** into
**Production** (so any user can sign in, not just the 100 you list), you still
need to publish the consent screen. For non-sensitive scopes this is usually
immediate, without review.

### 2.4 Account deletion URL

If users can create an account, Play requires a way to request deletion —
including from outside the app. A section on your privacy-policy page
explaining how to delete satisfies this.

---

## Part 3 — Play Console

### 3.1 Set up

1. <https://play.google.com/console> → pay $25 → verify identity (government ID,
   can take a few days)
2. Create app → name, default language, App (not Game), Free
3. Accept the declarations

### 3.2 Store listing

You'll need:

- App name (30 chars) and short description (80 chars)
- Full description (4000 chars)
- **App icon** 512×512 PNG
- **Feature graphic** 1024×500 PNG
- **At least 2 phone screenshots**, 16:9 or 9:16, min 320px

Take screenshots from the S24 — Home dashboard, Gym mid-session, History with
the muscle map.

### 3.3 Upload

Build an App Bundle, not an APK:

```bash
./gradlew bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`

### 3.4 Closed testing — the 14-day requirement

For a personal developer account:

1. Create a **closed test** track, upload the AAB
2. Recruit **12 testers** who opt in with their Google accounts
3. They must stay opted in for **14 continuous days**
4. Then apply for production access

Real people with real Google accounts. If testers drop out the clock can reset.
This is the slow part; start recruiting early.

### 3.5 Production

After the 14 days and approval, promote the release to Production. First review
typically takes a few days and can take longer for a new developer.

---

## Part 3.5 — The free route (recommended for you)

Skips the $25, the ID check, the 12 testers and the review entirely.

1. Go to the **Android Developer Console** (distinct from Play Console):
   <https://developer.android.com/developer-verification>
2. Register a **limited distribution** account — email address only, no
   government ID, no fee.
3. Register the app under package name `com.devansh.cadence`.
4. Add the **SHA-256 certificate fingerprint** of your release keystore:
   ```bash
   keytool -list -v -keystore cadence-release.jks -alias cadence
   ```
5. Build and share the APK:
   ```bash
   ./gradlew assembleRelease
   # app/build/outputs/apk/release/app-release.apk
   ```

The cap is **20 devices**. Past that you need a full Play Console account.

Still required even on this route: **register your release SHA-1 as an Android
OAuth client** (Part 1.3), or Google Sign-In fails for everyone including you.

## Part 4 — Sideloading instead

If the goal is you plus a handful of people, skip Play entirely:

```bash
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

Send them the APK. They enable "Install unknown apps" for their browser or file
manager. No $25, no 12 testers, no review, no privacy policy.

Trade-offs: no automatic updates (you resend the APK each time), Play Protect
shows a warning on install, and Google Sign-In still needs the release SHA-1
registered per 1.3.

**Middle ground:** use Play's **internal testing** track — up to 100 testers,
no 14-day requirement, updates delivered automatically through Play. You still
need the $25 account and a privacy policy, but not the closed-testing marathon.
For an app used by you and some friends, this is usually the right answer.

---

## Checklist

```
[ ] Release keystore created and backed up outside the repo
[ ] keystore.properties gitignored
[ ] Release SHA-1 added as an Android OAuth client
[ ] Play App Signing SHA-1 added (if using Play)
[ ] Release build tested on device — sign-in, backup, restore
[ ] Serialization survives R8 (proguard rules if not)
[ ] Privacy policy published at a public URL
[ ] Data safety form completed accurately
[ ] OAuth consent screen moved to Production
[ ] Icon, feature graphic, 2+ screenshots
[ ] AAB uploaded
[ ] Closed test running (12 testers / 14 days) if going to production
```
