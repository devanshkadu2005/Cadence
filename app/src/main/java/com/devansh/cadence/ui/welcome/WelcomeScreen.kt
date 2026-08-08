package com.devansh.cadence.ui.welcome

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.domain.LegalText
import com.devansh.cadence.sync.GoogleConfig
import com.devansh.cadence.ui.findActivity
import com.devansh.cadence.ui.settings.SettingsViewModel
import com.devansh.cadence.ui.simpleViewModel

/**
 * First-launch screen. Nothing proceeds — sign-in or local use — until the
 * privacy policy and terms have been read and accepted.
 */
@Composable
fun WelcomeScreen(
    onContinueWithoutAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CadenceApplication
    val activity = context.findActivity()
    val session = app.sessionManager
    val viewModel = simpleViewModel {
        SettingsViewModel(app.repository, app.syncManager, app.sessionManager)
    }

    val sync by viewModel.sync.collectAsStateWithLifecycle()
    val acceptedVersion by session.acceptedLegalVersion.collectAsStateWithLifecycle()

    var accepted by remember(acceptedVersion) {
        mutableStateOf(acceptedVersion >= LegalText.VERSION)
    }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val markScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.6f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "welcome-mark",
    )

    /** Records acceptance before running whichever path the user picked. */
    fun proceed(action: () -> Unit) {
        session.acceptLegal(LegalText.VERSION)
        action()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(88.dp)
                    .scale(markScale),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "C",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "Cadence",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Meals, training and spending — tracked in one place.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(20.dp))

            // Plain-language summary, so the choice is informed without
            // requiring anyone to read the full policy first.
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Your data stays on this phone. There's no server. If you sign " +
                        "in, backups go to a private folder in your own Google Drive " +
                        "that only Cadence can see. No ads, no tracking, nothing " +
                        "shared with anyone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(checked = accepted, onCheckedChange = { accepted = it })
                Column(Modifier.padding(start = 4.dp)) {
                    Text(
                        "I've read and agree to the",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        Text(
                            "Privacy Policy",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { showPrivacy = true },
                        )
                        Text(
                            "  and  ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Terms of Use",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { showTerms = true },
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (GoogleConfig.isConfigured) {
                Button(
                    onClick = { activity?.let { act -> proceed { viewModel.signIn(act) } } },
                    enabled = accepted && !sync.isBusy && activity != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (sync.isBusy) "Signing in…" else "Continue with Google")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Enables backup to your own Drive and restore on another device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
            }

            TextButton(
                onClick = { proceed(onContinueWithoutAccount) },
                enabled = accepted && !sync.isBusy,
            ) {
                Text("Use without an account")
            }

            if (!accepted) {
                Text(
                    "Accept the policy above to continue.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            if (!GoogleConfig.isConfigured) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Google sync isn't configured in this build. See SYNC_SETUP.md.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            if (sync.isBusy) {
                Spacer(Modifier.height(20.dp))
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }

            sync.message?.let { message ->
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }

    if (showPrivacy) {
        LegalDialog("Privacy Policy", LegalText.PRIVACY_POLICY) { showPrivacy = false }
    }
    if (showTerms) {
        LegalDialog("Terms of Use", LegalText.TERMS) { showTerms = false }
    }
}
