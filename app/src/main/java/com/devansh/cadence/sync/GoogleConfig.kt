package com.devansh.cadence.sync

/**
 * Google Cloud OAuth configuration.
 *
 * Cadence ships with a placeholder so the project always compiles and runs.
 * Until a real Web client ID is pasted in here, Settings shows sync as
 * "not configured" and every sync action is disabled — nothing crashes.
 *
 * To enable sync, see SYNC_SETUP.md in the project root.
 */
object GoogleConfig {

    const val WEB_CLIENT_ID = "439386562144-r58vqtsrgkqvo6nd89c5lqueea0raml9.apps.googleusercontent.com"

    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

    const val BACKUP_FILE_NAME = "cadence-backup.json"

    val isConfigured: Boolean
        get() = !WEB_CLIENT_ID.startsWith("REPLACE_WITH_YOUR")
}
