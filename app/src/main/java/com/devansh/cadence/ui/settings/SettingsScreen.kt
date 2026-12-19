package com.devansh.cadence.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.domain.LegalText
import com.devansh.cadence.sync.GoogleConfig
import com.devansh.cadence.ui.welcome.LegalDialog
import com.devansh.cadence.ui.findActivity
import com.devansh.cadence.ui.simpleViewModel
import java.io.File

@Composable
fun SettingsScreen(
    onEditMeals: () -> Unit,
    onEditSupplements: () -> Unit,
    onEditSplits: () -> Unit,
    onEditFoods: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CadenceApplication
    val activity = context.findActivity()
    val viewModel = simpleViewModel {
        SettingsViewModel(app.repository, app.syncManager, app.sessionManager)
    }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()

    var nameDraft by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var isEditingProfile by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.updatePhoto(context, uri) }

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> activity?.let { viewModel.onConsentResult(it, result.data) } }

    LaunchedEffect(sync.message) {
        if (sync.message != null) {
            kotlinx.coroutines.delay(4000)
            viewModel.clearMessage()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "profile") {
            SettingsCard("Profile") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        val photo = profile?.photoPath
                        if (photo != null) {
                            AsyncImage(
                                // Local photos are stored as absolute paths; a bare
                                // path string parses as a schemeless Uri and fails
                                // to load, so hand Coil a File. Google account
                                // photos are real https URLs and pass through.
                                model = if (photo.startsWith("http")) photo else File(photo),
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp),
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.size(16.dp))

                    Column(Modifier.weight(1f)) {
                        Text(
                            profile?.displayName ?: "You",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        profile?.email?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    IconButton(onClick = { isEditingProfile = !isEditingProfile }) {
                        Icon(
                            if (isEditingProfile) Icons.Outlined.Close else Icons.Outlined.Edit,
                            contentDescription = if (isEditingProfile) "Cancel editing" else "Edit profile",
                        )
                    }
                }

                // Name field and photo picker stay tucked away until the edit
                // icon is tapped, so the card reads as a profile, not a form.
                if (isEditingProfile) {
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.updateName(nameDraft.ifBlank { "You" })
                                isEditingProfile = false
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Save") }

                        TextButton(
                            onClick = {
                                photoPicker.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            },
                        ) { Text("Change photo") }
                    }
                }
            }
        }

        item(key = "customise") {
            SettingsCard("Customise") {
                SettingsRow("Foods & nutrition", "Ingredients and their per-unit macros", onEditFoods)
                HorizontalDivider()
                SettingsRow("Meals", "Build your own meals from foods", onEditMeals)
                HorizontalDivider()
                SettingsRow("Supplements", "Your daily supplement checklist", onEditSupplements)
                HorizontalDivider()
                SettingsRow("Workout splits", "Splits and the exercises in them", onEditSplits)
            }
        }

        item(key = "legal") {
            SettingsCard("Privacy & data") {
                Text(
                    "Cadence has no server. Everything is stored on this phone. " +
                        "Backups, if you enable them, go to a private folder in your " +
                        "own Google Drive that only Cadence can read.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showPrivacy = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("Privacy Policy") }
                    OutlinedButton(
                        onClick = { showTerms = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("Terms") }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "To delete your Drive backup: Google Drive → Settings → Manage " +
                        "apps → Cadence → Delete hidden app data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (showPrivacy) {
                    LegalDialog("Privacy Policy", LegalText.PRIVACY_POLICY) { showPrivacy = false }
                }
                if (showTerms) {
                    LegalDialog("Terms of Use", LegalText.TERMS) { showTerms = false }
                }
            }
        }

        item(key = "sync") {
            SettingsCard("Google Drive sync") {
                if (!GoogleConfig.isConfigured) {
                    Text(
                        "Sync isn't configured in this build. Follow SYNC_SETUP.md to add a " +
                            "Google OAuth client ID, then rebuild to enable sign-in and backup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "Your data is stored in a private Cadence folder in your Google Drive. " +
                            "It doesn't appear alongside your normal Drive files.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))

                    if (profile?.email == null) {
                        Button(
                            onClick = { activity?.let(viewModel::signIn) },
                            enabled = !sync.isBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Sign in with Google") }
                    } else {
                        // null = no question open, true = restore, false = back up
                        var confirmRestore by remember { mutableStateOf<Boolean?>(null) }
                        fun withDrive(action: () -> Unit) {
                            activity?.let { act ->
                                viewModel.ensureDriveAccess(
                                    activity = act,
                                    onNeedsConsent = { pending ->
                                        consentLauncher.launch(
                                            IntentSenderRequest.Builder(pending.intentSender).build(),
                                        )
                                    },
                                    onReady = action,
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    // Never synced from this phone: Drive may hold a fuller backup.
                                    if (profile?.lastSyncedAt == null) {
                                        confirmRestore = false
                                    } else {
                                        withDrive { viewModel.backupNow() }
                                    }
                                },
                                enabled = !sync.isBusy,
                                modifier = Modifier.weight(1f),
                            ) { Text("Back up") }

                            OutlinedButton(
                                onClick = { confirmRestore = true },
                                enabled = !sync.isBusy,
                                modifier = Modifier.weight(1f),
                            ) { Text("Restore") }
                        }

                        confirmRestore?.let { restore ->
                            AlertDialog(
                                onDismissRequest = { confirmRestore = null },
                                title = { Text(if (restore) "Restore from Drive?" else "Back up to Drive?") },
                                text = {
                                    Text(
                                        if (restore) {
                                            "The data on this phone is replaced with your Drive backup."
                                        } else {
                                            "This phone hasn't synced yet. If Drive already has a backup, " +
                                                "it is replaced with what's on this phone."
                                        },
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            confirmRestore = null
                                            withDrive {
                                                if (restore) viewModel.restoreNow() else viewModel.backupNow()
                                            }
                                        },
                                    ) { Text(if (restore) "Restore" else "Back up") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmRestore = null }) { Text("Cancel") }
                                },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Cadence also backs up automatically each night around " +
                                "midnight. Android batches background work, so the exact " +
                                "time varies and it may be skipped while the phone is in " +
                                "deep sleep — use Back up when you want it saved now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = viewModel::signOut) { Text("Sign out") }
                    }

                    profile?.lastSyncedAt?.let { at ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Last synced: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(at))}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                if (sync.isBusy) {
                    Spacer(Modifier.height(12.dp))
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
                sync.message?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onClick) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit $title")
        }
    }
}

/** Shared small delete affordance used by the editor screens. */
@Composable
fun DeleteIconButton(contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.error,
        )
    }
}
