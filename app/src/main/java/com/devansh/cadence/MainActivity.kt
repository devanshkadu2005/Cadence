package com.devansh.cadence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devansh.cadence.data.LOCAL_OWNER_ID
import com.devansh.cadence.domain.LegalText
import com.devansh.cadence.ui.CadenceApp
import com.devansh.cadence.ui.theme.AuroraBackground
import com.devansh.cadence.ui.theme.CadenceTheme
import com.devansh.cadence.ui.theme.LocalHazeState
import com.devansh.cadence.ui.welcome.WelcomeScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CadenceRoot() }
    }
}

@Composable
private fun CadenceRoot() {
    val app = LocalContext.current.applicationContext as CadenceApplication
    val session = app.sessionManager

    val ownerId by session.ownerId.collectAsStateWithLifecycle()
    val hasSkipped by session.hasSkippedSignIn.collectAsStateWithLifecycle()
    val acceptedLegal by session.acceptedLegalVersion.collectAsStateWithLifecycle()

    // Welcome shows until the user has accepted the current policy AND either
    // signed in or explicitly chosen to continue locally. Bumping
    // LegalText.VERSION brings everyone back here to re-accept.
    val needsLegal = acceptedLegal < LegalText.VERSION
    val needsChoice = ownerId == LOCAL_OWNER_ID && !hasSkipped
    val showWelcome = needsLegal || needsChoice

    val dark = isSystemInDarkTheme()
    // rememberHazeState() is a later addition; this form works across 1.x.
    val hazeState = remember { HazeState() }

    CadenceTheme(darkTheme = dark) {
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            Box(Modifier.fillMaxSize()) {
                // The blur source must be a *sibling* drawn beneath the content,
                // not an ancestor — a hazeEffect can't sample its own parent.
                AuroraBackground(
                    dark = dark,
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = hazeState),
                )

                AnimatedContent(
                    targetState = showWelcome,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(280)) togetherWith
                            fadeOut(animationSpec = tween(200))
                    },
                    label = "root",
                ) { welcome ->
                    if (welcome) {
                        WelcomeScreen(onContinueWithoutAccount = { session.skipSignIn() })
                    } else {
                        CadenceApp()
                    }
                }
            }
        }
    }
}
