package com.devansh.cadence.sync

import android.content.Context
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.DataSnapshot
import com.devansh.cadence.data.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Whole-file sync against the user's Google Drive `appDataFolder` — a private,
 * per-app folder that is invisible in the user's normal Drive UI and counts
 * against their quota, not ours. The entire dataset is one JSON document, so a
 * sync is a single upload or download.
 *
 * Because this is coarse (last write wins on the whole file), it is not safe for
 * simultaneous edits on two devices. That trade-off is inherent to the
 * appDataFolder approach.
 */
class DriveSyncManager(
    context: Context,
    private val repository: CadenceRepository,
    private val session: SessionManager,
) {
    private val appContext = context.applicationContext
    val authManager = GoogleAuthManager(appContext)

    private val client = OkHttpClient()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private companion object {
        const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    }

    /**
     * Fetches a Drive access token without any UI, for the nightly backup.
     * Only succeeds once the user has already granted the drive.appdata scope
     * interactively; returns null otherwise so the worker can back off.
     */
    suspend fun silentAccessToken(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val request = com.google.android.gms.auth.api.identity.AuthorizationRequest.Builder()
                .setRequestedScopes(
                    listOf(com.google.android.gms.common.api.Scope(GoogleConfig.DRIVE_APPDATA_SCOPE)),
                )
                .build()

            val result = com.google.android.gms.tasks.Tasks.await(
                com.google.android.gms.auth.api.identity.Identity
                    .getAuthorizationClient(appContext)
                    .authorize(request),
            )
            // hasResolution() means Google wants to show a consent screen, which
            // we can't do from a worker — treat that as "not available".
            if (result.hasResolution()) null else result.accessToken
        }.getOrNull()
    }

    /** Uploads a fresh snapshot of everything the current owner has locally. */
    suspend fun push(accessToken: String, automatic: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existingId = session.driveFileId ?: findBackupFileId(accessToken)
            // A phone that has never backed up or restored (a new one, say) must not
            // overwrite an existing backup on its own. The Back up button asks first.
            if (automatic && existingId != null && repository.lastSyncedAt() == null) {
                return@runCatching
            }

            val snapshot = repository.exportSnapshot().copy(exportedAt = System.currentTimeMillis())
            val payload = json.encodeToString(DataSnapshot.serializer(), snapshot)

            if (existingId == null) {
                createFile(accessToken, payload)?.also { session.driveFileId = it }
            } else {
                updateFile(accessToken, existingId, payload)
                session.driveFileId = existingId
            }

            repository.markSynced(System.currentTimeMillis())
        }
    }

    /** Replaces local data with whatever is in Drive. */
    suspend fun pull(accessToken: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val fileId = session.driveFileId ?: findBackupFileId(accessToken)
            if (fileId == null) {
                false
            } else {
                session.driveFileId = fileId
                val body = downloadFile(accessToken, fileId)
                val snapshot = json.decodeFromString(DataSnapshot.serializer(), body)
                repository.importSnapshot(snapshot)
                repository.markSynced(System.currentTimeMillis())
                true
            }
        }
    }

    private fun findBackupFileId(accessToken: String): String? {
        val url = "$FILES_URL?spaces=appDataFolder" +
            "&q=" + java.net.URLEncoder.encode("name = '${GoogleConfig.BACKUP_FILE_NAME}'", "UTF-8") +
            "&fields=files(id,name,modifiedTime)"

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Drive lookup failed: ${response.code}")
            val files = JSONObject(response.body?.string().orEmpty()).optJSONArray("files")
            return if (files != null && files.length() > 0) files.getJSONObject(0).getString("id") else null
        }
    }

    private fun createFile(accessToken: String, payload: String): String? {
        val metadata = JSONObject()
            .put("name", GoogleConfig.BACKUP_FILE_NAME)
            .put("parents", listOf("appDataFolder").let { org.json.JSONArray(it) })
            .toString()

        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(payload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        val request = Request.Builder()
            .url("$UPLOAD_URL?uploadType=multipart&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Drive upload failed: ${response.code}")
            return JSONObject(response.body?.string().orEmpty()).optString("id").takeIf { it.isNotBlank() }
        }
    }

    private fun updateFile(accessToken: String, fileId: String, payload: String) {
        val request = Request.Builder()
            .url("$UPLOAD_URL/$fileId?uploadType=media")
            .header("Authorization", "Bearer $accessToken")
            .patch(payload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Drive update failed: ${response.code}")
        }
    }

    private fun downloadFile(accessToken: String, fileId: String): String {
        val request = Request.Builder()
            .url("$FILES_URL/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Drive download failed: ${response.code}")
            return response.body?.string().orEmpty()
        }
    }
}
