package com.devansh.cadence.domain

/**
 * Privacy policy and terms, bundled in the app rather than only hosted online so
 * they're readable offline and before the user has agreed to anything.
 *
 * Keep this in sync with PRIVACY_POLICY.md in the project root, which is the
 * copy published at a public URL for Google Cloud / Play.
 */
object LegalText {

    const val VERSION = 1

    const val PRIVACY_POLICY = """
Cadence — Privacy Policy
Last updated: December 2026

THE SHORT VERSION

Cadence has no server. Your data lives on your phone. If you sign in with
Google, backups go to your own Google Drive. The developer never receives,
stores or can access your data.

WHAT CADENCE STORES

On your device, in a private app database:
  • Meals you log, the foods you define, and their nutrition values
  • Supplements you define and tick off
  • Workouts: splits, exercises, sets, reps and weights
  • Expenses: descriptions and amounts
  • Your display name and, if you choose one, a profile photo

If you sign in with Google, additionally:
  • Your Google account identifier and email address, used only to keep one
    person's data separate from another's on the same device

WHERE IT GOES

Cadence sends it nowhere unless you turn on backup. Separately, if Android's
own backup is switched on for your phone, Android may copy the app's data to
your Google Account.

If you sign in and use backup, a copy of the above is written to the
appDataFolder of YOUR Google Drive. This is a private, per-app folder:
  • It does not appear alongside your normal Drive files
  • It counts against your own Google storage
  • Only Cadence can read it
  • The developer cannot access it

Cadence requests only the drive.appdata permission. It cannot see, read or
modify any other file in your Drive.

WHAT CADENCE DOES NOT DO

  • No analytics or tracking of any kind
  • No advertising, and no advertising identifiers
  • No selling or sharing of data with anyone
  • No third-party servers — the only network calls are to Google Drive,
    on your behalf, with your account

Cadence works fully offline. Signing in is optional.

HEALTH AND FITNESS DATA

Meals, supplements and workouts count as health and fitness data. It is treated
exactly like everything else here: stored on your device, backed up only to your
own Drive if you choose, never transmitted to the developer.

CHILDREN

Cadence is not directed at children under 13 and does not knowingly collect
their data.

DELETING YOUR DATA

  • On-device data: uninstall the app, or clear its storage in Android Settings
  • Android's own backup may hold a copy too: manage it in your phone's
    backup settings
  • Drive backup: sign in to your Google account, go to
    Drive settings → Manage apps → Cadence → Delete hidden app data
  • Revoke access entirely: myaccount.google.com → Security →
    Third-party apps with account access → Cadence → Remove access

Because the developer holds no copy of your data, there is nothing to request
deletion of from us.

CHANGES

If this policy changes materially, you'll be asked to review and accept the new
version in the app.

CONTACT

devanshkadu2005@gmail.com
"""

    const val TERMS = """
Cadence — Terms of Use
Last updated: August 2026

WHAT THIS IS

Cadence is a personal tracking app provided free of charge, as-is, by an
individual developer. It is not a commercial product and comes with no
warranty, uptime guarantee or support commitment.

NOT MEDICAL OR NUTRITIONAL ADVICE

Cadence records what you tell it. It does not verify nutrition figures, assess
whether a diet or training plan is appropriate for you, or provide medical
advice.

  • Nutrition values are whatever you or the starter presets entered. They may
    be wrong. Check them against the actual product.
  • Calorie and macro totals are arithmetic on those values, nothing more.
  • Nothing in this app is a recommendation about what to eat, how to train,
    or how much to lift.

Consult a doctor or qualified professional before starting or changing a diet
or exercise programme, particularly if you have any health condition.

YOUR DATA IS YOUR RESPONSIBILITY

Backup is manual and optional, plus one automatic attempt each night. Backups
can fail — no network, no storage, revoked permission. Do not treat Cadence as
the only copy of anything you can't afford to lose.

Restoring from a backup REPLACES the data currently on your device.

LIMITATION OF LIABILITY

To the extent permitted by law, the developer is not liable for any loss or
damage arising from use of this app, including lost data or decisions made on
the basis of information it displays.

ACCEPTABLE USE

Don't use Cadence to break the law. Don't redistribute modified builds as if
they were the original.

CHANGES

These terms may change. Continued use after an update means acceptance.

CONTACT

devanshkadu2005@gmail.com
"""
}
