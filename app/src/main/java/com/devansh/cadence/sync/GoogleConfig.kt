package com.devansh.cadence.sync

/**
 * Google Cloud OAuth configuration.
 *
 * The client ID below belongs to the author's Google project. A client ID is not
 * a secret: Google only accepts it from builds signed with a key registered to
 * that project. To use sync in your own build, replace it with yours, as
 * described in docs/SYNC_SETUP.md.
 */
object GoogleConfig {

    const val WEB_CLIENT_ID = "439386562144-r58vqtsrgkqvo6nd89c5lqueea0raml9.apps.googleusercontent.com"

    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

    const val BACKUP_FILE_NAME = "cadence-backup.json"

    val isConfigured: Boolean
        get() = !WEB_CLIENT_ID.startsWith("REPLACE_WITH_YOUR")
}
