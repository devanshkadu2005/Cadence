package com.devansh.cadence.sync

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleAccount(
    val id: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String?,
)

sealed interface DriveAuthResult {
    data class Granted(val accessToken: String) : DriveAuthResult
    /** Google needs to show a consent screen; the caller must launch this intent. */
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthResult
    data class Failed(val message: String) : DriveAuthResult
}

class GoogleAuthManager(private val context: Context) {

    private val credentialManager by lazy { CredentialManager.create(context) }

    /**
     * Shows the Google account picker and returns the chosen account.
     *
     * Uses [GetSignInWithGoogleOption] rather than GetGoogleIdOption: the latter
     * is the automatic one-tap bottom sheet, which by design stays silent when
     * it can't match an existing credential. For an explicit button press we
     * want the picker to appear unconditionally.
     */
    suspend fun signIn(activity: Activity): Result<GoogleAccount> {
        if (!GoogleConfig.isConfigured) {
            return Result.failure(IllegalStateException("Google sign-in is not configured yet."))
        }
        return try {
            val option = GetSignInWithGoogleOption.Builder(GoogleConfig.WEB_CLIENT_ID).build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential

            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(
                    IllegalStateException("Unexpected credential type: ${credential.type}"),
                )
            }

            val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
            Result.success(
                GoogleAccount(
                    id = googleCredential.id,
                    displayName = googleCredential.displayName
                        ?: googleCredential.givenName
                        ?: googleCredential.id.substringBefore('@'),
                    email = googleCredential.id.takeIf { it.contains('@') },
                    photoUrl = googleCredential.profilePictureUri?.toString(),
                ),
            )
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in cancelled."))
        } catch (e: NoCredentialException) {
            Result.failure(
                IllegalStateException(
                    "No Google account available. Add one in your phone's Settings, " +
                        "and check this account is listed as a test user in Google Cloud.",
                ),
            )
        } catch (e: Throwable) {
            // Surface the exception type — Credential Manager failures are
            // otherwise almost impossible to diagnose from the UI.
            Result.failure(IllegalStateException("${e.javaClass.simpleName}: ${e.message}"))
        }
    }

    /**
     * Requests the narrow `drive.appdata` scope. This only ever grants access to
     * a private folder Cadence owns — never the user's actual Drive files.
     */
    suspend fun authorizeDrive(activity: Activity): DriveAuthResult = withContext(Dispatchers.Main) {
        if (!GoogleConfig.isConfigured) {
            return@withContext DriveAuthResult.Failed("Google sync is not configured yet.")
        }
        val request = AuthorizationRequest.Builder()
            .setRequestedScopes(listOf(Scope(GoogleConfig.DRIVE_APPDATA_SCOPE)))
            .build()

        runCatching {
            suspendCancellableCoroutine { continuation ->
                Identity.getAuthorizationClient(activity)
                    .authorize(request)
                    .addOnSuccessListener { result ->
                        val pending = result.pendingIntent
                        val outcome = when {
                            result.hasResolution() && pending != null -> DriveAuthResult.NeedsConsent(pending)
                            result.accessToken != null -> DriveAuthResult.Granted(result.accessToken!!)
                            else -> DriveAuthResult.Failed("Drive access was not granted.")
                        }
                        continuation.resume(outcome)
                    }
                    .addOnFailureListener { continuation.resumeWithException(it) }
            }
        }.getOrElse { DriveAuthResult.Failed(it.message ?: "Drive authorization failed.") }
    }

    /** Extracts the access token after the consent screen returns. */
    fun accessTokenFromConsent(activity: Activity, data: Intent?): String? = runCatching {
        Identity.getAuthorizationClient(activity)
            .getAuthorizationResultFromIntent(data)
            .accessToken
    }.getOrNull()

    suspend fun signOut() {
        runCatching {
            androidx.credentials.ClearCredentialStateRequest().let { request ->
                credentialManager.clearCredentialState(request)
            }
        }
    }
}
