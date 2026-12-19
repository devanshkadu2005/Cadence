# Building a shareable APK

Everything needed to hand Cadence to a friend. Roughly 20 minutes the first
time, then one command for every build after.

---

## 1. Create your signing key (once, ever)

This key **is** your app's identity. Lose it and you can never ship an update —
every install would have to be uninstalled and replaced.

```bash
keytool -genkey -v -keystore cadence-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias cadence
```

Answer the prompts, pick a password you'll remember. Put `cadence-release.jks`
somewhere backed up and **outside the project folder**.

Then create `keystore.properties` in the project root:

```properties
storeFile=C:/Users/LENOVO/keys/cadence-release.jks
storePassword=yourpassword
keyAlias=cadence
keyPassword=yourpassword
```

Use forward slashes, even on Windows. This file and `*.jks` are gitignored —
they must never be committed.

The build reads it automatically. If it's missing, release builds fall back to
debug signing so the project still compiles for anyone who clones it.

---

## 2. Register the release key with Google (or sign-in breaks)

**The most common way a release build fails.** Your debug SHA-1 only authorises
debug builds. Signed with the release key, Google Sign-In will fail for everyone
including you, with no useful error.

Get the release fingerprint:

```bash
keytool -list -v -keystore cadence-release.jks -alias cadence
```

Copy both the **SHA1** and **SHA-256** lines. Then in
[Google Auth Platform → Clients](https://console.cloud.google.com/auth/clients):

1. **Create client → Android**
2. Package name: `com.devansh.cadence`
3. SHA-1: the release fingerprint
4. Create

Keep the existing debug client too — you want both to work.

---

## 3. Let your friends actually sign in

While the OAuth consent screen is in **Testing**, only listed test users can
sign in. Two options:

**Add each friend as a test user** — Google Auth Platform → Audience → Test
users → Add. Up to 100. Note that in Testing mode, sign-in tokens expire every
7 days, so they'd re-authenticate weekly.

**Or publish the consent screen** — Google Auth Platform → Audience → Publish
app. Because Cadence only uses the non-sensitive `drive.appdata` scope, this
normally goes through without a verification review, and removes both the test
user list and the weekly expiry.

Publishing is the better experience. Don't widen the Drive scope — broader
scopes trigger a security assessment.

Either way, friends can always use "Use without an account" and skip Google
entirely. The app is fully functional offline.

---

## 4. Build it

```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

That single file is what you send — WhatsApp, Drive, email, anything.

---

## 5. Test the release build before sharing

Release builds run R8, which behaves differently from debug. Install on your own
phone first:

```bash
./gradlew installRelease
```

Check specifically:

- [ ] App opens, welcome screen appears with the policy checkbox
- [ ] Both policy links open and scroll
- [ ] Nothing proceeds until the box is ticked
- [ ] "Use without an account" works
- [ ] Google Sign-In works (needs step 2 done)
- [ ] **Back up, then Restore** — this is the one R8 is most likely to break;
      `proguard-rules.pro` has rules for it, but verify rather than assume
- [ ] Log a meal, a workout, an expense; force-close; reopen and confirm they
      persisted

---

## 6. Register as a verified developer (free)

Google now requires apps on certified Android devices to come from a registered
developer, including sideloaded ones. Not enforced in India yet — enforcement
starts 30 Sept 2026 in Brazil, Indonesia, Singapore and Thailand, expanding
globally in 2027 — but it costs nothing to do now.

1. <https://developer.android.com/developer-verification>
2. Register a **limited distribution** account — email only, no government ID,
   no fee, up to **20 devices**
3. Add package `com.devansh.cadence` and your release **SHA-256** from step 2

---

## 7. What to tell your friends

Android will warn about installing outside the Play Store. That's expected for
any sideloaded app. Send them this:

> 1. Download the APK
> 2. Tap it. Android will say installing from this source isn't allowed —
>    tap **Settings** and enable it for your browser or Files app
> 3. Go back and tap Install
> 4. Play Protect may show "unsafe app blocked" — tap **More details → Install
>    anyway**. It says this for any app not distributed through Play.
>
> The app works fully without signing in. Signing in only enables backup to
> your own Google Drive.

---

## Shipping updates

Bump `versionCode` (and usually `versionName`) in `app/build.gradle.kts` —
Android refuses to install over an existing app without a higher `versionCode`.

```kotlin
versionCode = 3
versionName = "2.1"
```

Then `./gradlew assembleRelease` and send the new APK. As long as it's signed
with the same keystore it installs over the old one and keeps all data.

---

## Quick reference

```bash
# Every release build
./gradlew assembleRelease

# Install on your own device to test
./gradlew installRelease

# Fingerprints for Google Cloud
keytool -list -v -keystore cadence-release.jks -alias cadence

# Confirm the APK is signed correctly
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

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
