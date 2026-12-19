package com.devansh.cadence.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks which account's data the app is currently showing. Signed out, this is
 * [LOCAL_OWNER_ID]; after Google sign-in it becomes the account's stable id.
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("cadence_session", Context.MODE_PRIVATE)

    private val _ownerId = MutableStateFlow(prefs.getString(KEY_OWNER, LOCAL_OWNER_ID) ?: LOCAL_OWNER_ID)
    val ownerId: StateFlow<String> = _ownerId.asStateFlow()

    val isSignedIn: Boolean get() = _ownerId.value != LOCAL_OWNER_ID

    fun signIn(ownerId: String) {
        prefs.edit().putString(KEY_OWNER, ownerId).apply()
        _ownerId.value = ownerId
    }

    fun signOut() {
        // The next account has its own Drive file.
        prefs.edit().remove(KEY_OWNER).remove(KEY_DRIVE_FILE).apply()
        _ownerId.value = LOCAL_OWNER_ID
    }

    var driveFileId: String?
        get() = prefs.getString(KEY_DRIVE_FILE, null)
        set(value) = prefs.edit().putString(KEY_DRIVE_FILE, value).apply()

    /**
     * True once the user has chosen to use Cadence without an account, so the
     * welcome screen isn't shown again on every launch.
     */
    private val _hasSkippedSignIn = MutableStateFlow(prefs.getBoolean(KEY_SKIPPED, false))
    val hasSkippedSignIn: StateFlow<Boolean> = _hasSkippedSignIn.asStateFlow()

    fun skipSignIn() {
        prefs.edit().putBoolean(KEY_SKIPPED, true).apply()
        _hasSkippedSignIn.value = true
    }

    /**
     * Which version of the privacy policy and terms the user has accepted.
     * Stored as a version number rather than a boolean so that bumping
     * [com.devansh.cadence.domain.LegalText.VERSION] re-prompts everyone after a
     * material change.
     */
    private val _acceptedLegalVersion = MutableStateFlow(prefs.getInt(KEY_LEGAL, 0))
    val acceptedLegalVersion: StateFlow<Int> = _acceptedLegalVersion.asStateFlow()

    fun acceptLegal(version: Int) {
        prefs.edit().putInt(KEY_LEGAL, version).apply()
        _acceptedLegalVersion.value = version
    }

    private companion object {
        const val KEY_OWNER = "owner_id"
        const val KEY_DRIVE_FILE = "drive_file_id"
        const val KEY_SKIPPED = "skipped_sign_in"
        const val KEY_LEGAL = "accepted_legal_version"
    }
}
