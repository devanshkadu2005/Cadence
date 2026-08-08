# Enabling Google Drive sync

Cadence works fully offline with no setup. Everything below is only needed to
turn on **Google Sign-In and Drive backup**.

Until you finish these steps, the Settings screen shows *"Sync isn't configured
in this build"* and the sync buttons stay disabled. Nothing crashes, and every
other feature works normally.

Budget roughly 15 minutes. All of it happens in the Google Cloud Console under
your own account — it can't be done from the app side.

---

## What you're setting up, and why

Drive sync uses the `drive.appdata` scope. That grants access to a **private
folder that only Cadence can see** — not your documents, not your photos, not
anything else in your Drive. The folder doesn't appear in the normal Drive UI,
and it counts against your storage quota, not anyone else's.

You need two OAuth client IDs, which trips most people up:

- an **Android** client ID — proves the request comes from your actual app
- a **Web** client ID — the string the app passes to Credential Manager

The app only stores the Web one. The Android one is never referenced in code;
Google matches it behind the scenes using your app's signing fingerprint.

---

## Step 1 — Get your signing fingerprint

In a terminal in the project root:

```bash
./gradlew signingReport
```

Find the `debug` variant block and copy the **SHA1** line. It looks like:

```
SHA1: A1:B2:C3:D4:E5:...:99
```

Keep it handy. Note this is your *debug* key — if you later build a release APK
or publish to Play, you'll need to repeat Step 3 with the release SHA-1 too, or
sign-in will silently fail on that build.

---

## Step 2 — Create the project and enable the Drive API

1. Go to <https://console.cloud.google.com/>
2. Create a new project — name it `Cadence`
3. Make sure it's selected in the project dropdown at the top
4. Go to **APIs & Services → Library**
5. Search for **Google Drive API**, open it, click **Enable**

---

## Step 3 — Configure the consent screen

> Google reorganized this area into **Google Auth Platform**, split across four
> pages: **Branding**, **Audience**, **Data Access**, and **Clients**. Older
> tutorials referring to a single "OAuth consent screen" wizard are out of date.
> The important consequence: **scopes and client IDs are now on different
> pages.** You will not find a scope option while creating a client ID.

1. Go to **Google Auth Platform → Branding**
   - App name: `Cadence`
   - User support email: your email
   - Developer contact email: your email
   - **Save**
2. Go to **Audience**
   - User type: **External**
   - Under **Test users**, click **Add Users** and add your own Google account
   - **Save**
3. Go to **Data Access**
   - Click **Add or remove scopes**
   - The Drive appdata scope usually isn't in the checkbox list. Paste it into
     the **"Manually add scopes"** box at the bottom of the panel:
     ```
     https://www.googleapis.com/auth/drive.appdata
     ```
   - Click **Add to table**, then **Update**, then **Save**

### About Testing vs Production

Leave the app in **Testing** mode. In Testing:

- only accounts you list as test users can sign in (up to 100)
- sign-in tokens expire every 7 days, so you'll re-authenticate weekly

That's fine for personal use. If you ever want other people using this without
being added by hand, you'd need to **Publish** the app, which for a sensitive
scope like Drive means Google's verification process — a privacy policy, a
homepage, and a security review. Worth knowing before you promise the app to
anyone else.

---

## Step 4 — Create the credentials

**Google Auth Platform → Clients → Create client.**

Do this twice. Note there is deliberately **no scope field on this screen** —
scopes were already set in Step 3 and apply to the whole project.

**First — Android:**
- Application type: **Android**
- Name: `Cadence Android`
- Package name: `com.devansh.cadence`
- SHA-1: the fingerprint from Step 1
- **Create**

**Second — Web:**
- Application type: **Web application**
- Name: `Cadence Web`
- Leave redirect URIs empty
- **Create**
- **Copy the Client ID** it shows you — this is the one you need

---

## Step 5 — Paste it into the app

Open:

```
app/src/main/java/com/devansh/cadence/sync/GoogleConfig.kt
```

Replace the placeholder:

```kotlin
const val WEB_CLIENT_ID = "REPLACE_WITH_YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"
```

with your **Web** client ID from Step 4:

```kotlin
const val WEB_CLIENT_ID = "123456789012-abcdefghijklmnop.apps.googleusercontent.com"
```

Rebuild and reinstall. Settings should now show a **Sign in with Google** button.

> Don't commit this to a public repo. A Web client ID isn't a secret in the
> password sense, but there's no reason to publish it either.

---

## Step 6 — Try it

1. Settings → **Sign in with Google**, pick your account
2. Tap **Back up** — Google asks for Drive permission the first time
3. Tap **Restore** on a second device, or after reinstalling

---

## How sync actually behaves

Worth understanding before you rely on it:

- **It's whole-file, last-write-wins.** The entire dataset is one JSON document.
  A backup overwrites whatever was in Drive; a restore overwrites everything
  local. There is no per-record merging.
- **It is not safe to edit on two devices simultaneously.** If you log a workout
  on your phone and a meal on a tablet, whichever backs up second wins outright
  and the other's changes are gone. This is inherent to the appDataFolder
  approach, not a bug.
- **It's manual.** Nothing syncs in the background — you tap Back up and Restore.
- **Signing in switches accounts, it doesn't merge them.** Data is scoped per
  account. Signing in shows that account's data; signing out returns you to the
  local set. Nothing is deleted either way.
- **Restore replaces, it doesn't append.** Restoring wipes local data for that
  account first.
- **Profile photos aren't uploaded.** Only the file path is stored, so a photo
  picked on one device won't appear on another.

If you later want true multi-device editing, that needs a real backend with
per-record timestamps and conflict resolution — Firestore is the usual answer.
This design deliberately trades that away for having no server to run.

---

## Troubleshooting

**Sign-in dialog opens then immediately closes**
Almost always a fingerprint mismatch. Confirm the SHA-1 in Step 1 matches the
build you're running, and that the package name is exactly
`com.devansh.cadence`.

**"Drive access was declined"**
The consent screen was dismissed. Tap Back up again and accept.

**Sign-in works, backup fails with 403**
The Drive API isn't enabled (Step 2), or the `drive.appdata` scope is missing
from the consent screen (Step 3).

**Worked last week, now asks me to sign in again**
Expected in Testing mode — tokens expire after 7 days.

**Nothing happens and Settings still says "not configured"**
The placeholder is still in `GoogleConfig.kt`, or the build wasn't rebuilt after
editing it.
