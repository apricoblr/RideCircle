package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.MockData
import com.example.firebase.GoogleAuthManager
import com.example.hardware.RideNotificationHelper
import com.example.navigation.RideCircleApp
import com.example.store.RideCircleStore
import com.example.store.RideCircleStoreFactory
import com.example.ui.i18n.AppLocalization
import com.example.ui.i18n.ProvideAppLocalization
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.RideCircleTheme
import com.example.ui.theme.RideCircleThemePreset
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var incomingQrPayload by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        RideNotificationHelper.ensureChannels(this)
        incomingQrPayload = extractQrPayload(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val currentUser by GoogleAuthManager.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val preAuthLanguage = remember {
                AppLocalization.loadSavedLanguage(this@MainActivity)
            }
            var pendingOnboarding by remember {
                mutableStateOf<Triple<String, Set<String>, String?>?>(null)
            }
            var isSigningIn by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()
            val view = LocalView.current

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    GoogleAuthManager.attemptAutoSignIn(this@MainActivity)
                }
            }

            if (currentUser == null) {
                val preset = RideCircleThemePreset.ASPHALT_EMBER
                SideEffect {
                    val window = (view.context as? Activity)?.window
                    if (window != null) {
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !preset.isDark
                        controller.isAppearanceLightNavigationBars = !preset.isDark
                    }
                }
                RideCircleTheme(preset = preset) {
                    ProvideAppLocalization(languageName = preAuthLanguage) {
                        OnboardingScreen(
                            groups = MockData.groups,
                            isSigningIn = isSigningIn,
                            authError = authError,
                            onFinish = { style, groupIds, detectedCity ->
                                if (isSigningIn) return@OnboardingScreen
                                authError = null
                                isSigningIn = true
                                pendingOnboarding = Triple(style, groupIds, detectedCity)
                                scope.launch {
                                    val result = GoogleAuthManager.onGoogleSignInClicked(this@MainActivity)
                                    isSigningIn = false
                                    result.onFailure { err ->
                                        pendingOnboarding = null
                                        authError = if (err is GetCredentialCancellationException) {
                                            "Google Sign-In cancelled. Tap Enter RideCircle or Skip to sign in."
                                        } else {
                                            err.localizedMessage ?: "Google Sign-In failed. Please try again."
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            } else {
                val signedInUser = currentUser!!
                key(signedInUser.uid) {
                    val storeFactory = remember(signedInUser.uid) {
                        RideCircleStoreFactory(this@MainActivity, signedInUser)
                    }
                    val store: RideCircleStore = viewModel(
                        key = "ridecircle_store_${signedInUser.uid}",
                        factory = storeFactory
                    )
                    val state by store.uiState.collectAsStateWithLifecycle()
                    val preset = state.settings.themePreset

                    LaunchedEffect(signedInUser.uid, pendingOnboarding) {
                        val pending = pendingOnboarding
                        if (pending != null) {
                            store.completeOnboarding(pending.first, pending.second, pending.third)
                            pendingOnboarding = null
                        }
                    }

                    SideEffect {
                        val window = (view.context as? Activity)?.window
                        if (window != null) {
                            val controller = WindowCompat.getInsetsController(window, view)
                            controller.isAppearanceLightStatusBars = !preset.isDark
                            controller.isAppearanceLightNavigationBars = !preset.isDark
                        }
                    }

                    RideCircleTheme(preset = preset) {
                        ProvideAppLocalization(languageName = state.settings.language) {
                            RideCircleApp(
                                store = store,
                                incomingQrPayload = incomingQrPayload,
                                onConsumeIncomingQr = { incomingQrPayload = null },
                                onSignOut = {
                                    scope.launch {
                                        GoogleAuthManager.signOut(this@MainActivity) {
                                            store.prepareForSignOut()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!intent.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN").isNullOrBlank()) {
            configureAppCheck(this, intent)
        }
        incomingQrPayload = extractQrPayload(intent)
    }

    private fun extractQrPayload(intent: Intent?): String? {
        return intent?.dataString?.takeIf { it.startsWith("ridecircle://") || it.contains("ridecircle.in/") }
    }
}
