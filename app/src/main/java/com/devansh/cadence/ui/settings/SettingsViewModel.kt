package com.devansh.cadence.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.FoodItem
import com.devansh.cadence.data.SessionManager
import com.devansh.cadence.data.Supplement
import com.devansh.cadence.data.TemplateWithItems
import com.devansh.cadence.data.UserProfile
import com.devansh.cadence.data.WorkoutTemplate
import com.devansh.cadence.data.WorkoutTemplateExercise
import com.devansh.cadence.domain.MuscleGroup
import com.devansh.cadence.sync.DriveAuthResult
import com.devansh.cadence.sync.DriveSyncManager
import com.devansh.cadence.sync.GoogleConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@Immutable
data class SyncUiState(
    val isConfigured: Boolean = GoogleConfig.isConfigured,
    val isBusy: Boolean = false,
    val message: String? = null,
)

class SettingsViewModel(
    private val repository: CadenceRepository,
    private val syncManager: DriveSyncManager,
    private val sessionManager: SessionManager,
) : ViewModel() {

    val profile: StateFlow<UserProfile?> = repository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val foods: StateFlow<List<FoodItem>> = repository.foods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mealTemplates: StateFlow<List<TemplateWithItems>> = repository.mealTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supplements: StateFlow<List<Supplement>> = repository.allSupplements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutTemplates: StateFlow<List<WorkoutTemplate>> = repository.workoutTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templateExercises: StateFlow<List<WorkoutTemplateExercise>> = repository.workoutTemplateExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sync = MutableStateFlow(SyncUiState())
    val sync: StateFlow<SyncUiState> = _sync.asStateFlow()

    private var cachedAccessToken: String? = null

    // ---- profile ----

    fun updateName(name: String) {
        viewModelScope.launch { repository.updateProfile(name, profile.value?.photoPath) }
    }

    /** Copies the picked image into app storage so it survives the source going away. */
    fun updatePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val path = runCatching {
                val target = File(context.filesDir, "profile_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.absolutePath
            }.getOrNull()
            repository.updateProfile(profile.value?.displayName ?: "You", path)
        }
    }

    // ---- foods ----

    fun saveFood(food: FoodItem) {
        viewModelScope.launch { repository.saveFood(food) }
    }

    fun deleteFood(food: FoodItem) {
        viewModelScope.launch { repository.deleteFood(food) }
    }

    // ---- meal templates ----

    fun saveMealTemplate(name: String, templateId: Long?, items: List<Pair<Long, Double>>) {
        viewModelScope.launch { repository.saveMealTemplate(name, templateId, items) }
    }

    fun deleteMealTemplate(template: com.devansh.cadence.data.MealTemplate) {
        viewModelScope.launch { repository.deleteMealTemplate(template) }
    }

    // ---- supplements ----

    fun saveSupplement(id: Long, name: String, dose: String) {
        viewModelScope.launch {
            val order = supplements.value.firstOrNull { it.id == id }?.orderIndex
                ?: repository.nextSupplementOrder()
            repository.saveSupplement(
                Supplement(id = id, ownerId = "", name = name, dose = dose, orderIndex = order),
            )
        }
    }

    fun deleteSupplement(supplement: Supplement) {
        viewModelScope.launch { repository.deleteSupplement(supplement) }
    }

    // ---- workout templates ----

    fun saveWorkoutTemplate(id: Long, name: String) {
        viewModelScope.launch {
            val order = workoutTemplates.value.firstOrNull { it.id == id }?.orderIndex
                ?: repository.nextWorkoutTemplateOrder()
            repository.saveWorkoutTemplate(
                WorkoutTemplate(id = id, ownerId = "", name = name, orderIndex = order),
            )
        }
    }

    fun deleteWorkoutTemplate(template: WorkoutTemplate) {
        viewModelScope.launch { repository.deleteWorkoutTemplate(template) }
    }

    fun saveTemplateExercise(
        id: Long,
        templateId: Long,
        name: String,
        defaultSets: Int,
        muscles: Set<MuscleGroup>,
    ) {
        viewModelScope.launch {
            val existing = templateExercises.value.filter { it.templateId == templateId }
            val order = existing.firstOrNull { it.id == id }?.orderIndex ?: existing.size
            repository.saveTemplateExercise(
                WorkoutTemplateExercise(
                    id = id,
                    templateId = templateId,
                    exerciseName = name,
                    defaultSets = defaultSets.coerceAtLeast(1),
                    orderIndex = order,
                    muscleGroups = MuscleGroup.encode(muscles),
                ),
            )
        }
    }

    fun deleteTemplateExercise(exercise: WorkoutTemplateExercise) {
        viewModelScope.launch { repository.deleteTemplateExercise(exercise) }
    }

    // ---- sync ----

    fun signIn(activity: Activity) {
        if (!GoogleConfig.isConfigured) {
            _sync.value = _sync.value.copy(message = "Google sync isn't configured in this build.")
            return
        }
        viewModelScope.launch {
            _sync.value = _sync.value.copy(isBusy = true, message = null)
            try {
                syncManager.authManager.signIn(activity)
                    .onSuccess { account ->
                        repository.adoptSignedOutData(account.id)
                        sessionManager.signIn(account.id)
                        repository.linkGoogleAccount(
                            account.id,
                            account.displayName,
                            account.email,
                            account.photoUrl,
                        )
                        _sync.value = _sync.value.copy(message = "Signed in as ${account.displayName}")
                    }
                    .onFailure {
                        _sync.value = _sync.value.copy(message = it.message ?: "Sign-in failed.")
                    }
            } finally {
                // Always clear the spinner, even if the coroutine is cancelled.
                _sync.value = _sync.value.copy(isBusy = false)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            syncManager.authManager.signOut()
            sessionManager.signOut()
            cachedAccessToken = null
            repository.seedIfNeeded()
            _sync.value = _sync.value.copy(message = "Signed out. Showing local data.")
        }
    }

    /**
     * Ensures we hold a Drive access token, returning a consent intent for the
     * caller to launch if Google needs to ask the user first.
     */
    fun ensureDriveAccess(activity: Activity, onNeedsConsent: (android.app.PendingIntent) -> Unit, onReady: () -> Unit) {
        cachedAccessToken?.let { onReady(); return }
        viewModelScope.launch {
            _sync.value = _sync.value.copy(isBusy = true, message = null)
            when (val result = syncManager.authManager.authorizeDrive(activity)) {
                is DriveAuthResult.Granted -> {
                    cachedAccessToken = result.accessToken
                    _sync.value = _sync.value.copy(isBusy = false)
                    onReady()
                }
                is DriveAuthResult.NeedsConsent -> {
                    _sync.value = _sync.value.copy(isBusy = false)
                    onNeedsConsent(result.pendingIntent)
                }
                is DriveAuthResult.Failed -> {
                    _sync.value = _sync.value.copy(isBusy = false, message = result.message)
                }
            }
        }
    }

    fun onConsentResult(activity: Activity, data: Intent?) {
        val token = syncManager.authManager.accessTokenFromConsent(activity, data)
        if (token == null) {
            _sync.value = _sync.value.copy(message = "Drive access was declined.")
        } else {
            cachedAccessToken = token
            _sync.value = _sync.value.copy(message = "Drive connected.")
        }
    }

    fun backupNow() {
        val token = cachedAccessToken ?: run {
            _sync.value = _sync.value.copy(message = "Connect Drive first.")
            return
        }
        viewModelScope.launch {
            _sync.value = _sync.value.copy(isBusy = true, message = null)
            syncManager.push(token)
                .onSuccess { _sync.value = _sync.value.copy(isBusy = false, message = "Backed up to Drive.") }
                .onFailure { _sync.value = _sync.value.copy(isBusy = false, message = it.message ?: "Backup failed.") }
        }
    }

    fun restoreNow() {
        val token = cachedAccessToken ?: run {
            _sync.value = _sync.value.copy(message = "Connect Drive first.")
            return
        }
        viewModelScope.launch {
            _sync.value = _sync.value.copy(isBusy = true, message = null)
            syncManager.pull(token)
                .onSuccess { found ->
                    _sync.value = _sync.value.copy(
                        isBusy = false,
                        message = if (found) "Restored from Drive." else "No backup found in Drive yet.",
                    )
                }
                .onFailure { _sync.value = _sync.value.copy(isBusy = false, message = it.message ?: "Restore failed.") }
        }
    }

    fun clearMessage() {
        _sync.value = _sync.value.copy(message = null)
    }
}
