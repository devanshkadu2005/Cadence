package com.devansh.cadence

import android.app.Application
import android.util.Log
import com.devansh.cadence.data.AppDatabase
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.SessionManager
import com.devansh.cadence.sync.BackupWorker
import com.devansh.cadence.sync.DriveSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CadenceApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val sessionManager: SessionManager by lazy { SessionManager(this) }

    val repository: CadenceRepository by lazy {
        CadenceRepository(AppDatabase.getInstance(this), sessionManager)
    }

    val syncManager: DriveSyncManager by lazy {
        DriveSyncManager(this, repository, sessionManager)
    }

    override fun onCreate() {
        super.onCreate()

        // Both of these run at launch, and an uncaught throw here takes the whole
        // process down before any UI appears. Neither is worth crashing over:
        // seeding retries next launch, and a missing backup schedule just means
        // no automatic backup.
        applicationScope.launch {
            runCatching { repository.seedIfNeeded() }
                .onFailure { Log.e(TAG, "Seeding failed", it) }
        }

        runCatching { BackupWorker.schedule(this) }
            .onFailure { Log.e(TAG, "Could not schedule nightly backup", it) }
    }

    private companion object {
        const val TAG = "Cadence"
    }
}
