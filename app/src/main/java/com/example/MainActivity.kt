package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.data.ThemeAppearanceConfig
import com.example.data.ThemeMode
import com.example.data.ThemePreferenceStore
import com.example.ui.MainShell
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.RigLedgerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Configure Firebase App Check once with launch intent before any Firebase calls.
        configureAppCheck(this, intent)
        setContent {
            val themeStore = remember { ThemePreferenceStore(applicationContext) }
            val themeAppearance by themeStore.themeAppearanceFlow.collectAsStateWithLifecycle(
                initialValue = ThemeAppearanceConfig(),
            )
            val themeMode = themeAppearance.themeMode
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val scope = rememberCoroutineScope()

            RigLedgerTheme(
                darkTheme = isDarkTheme,
                dynamicColor = themeAppearance.useDynamicColor,
                appearance = themeAppearance,
            ) {
                RigLedgerApp(
                    themeMode = themeMode,
                    themeAppearance = themeAppearance,
                    isDarkTheme = isDarkTheme,
                    isUsingSystemTheme = themeMode == ThemeMode.SYSTEM,
                    onSelectThemeMode = { mode ->
                        scope.launch {
                            themeStore.setThemeMode(mode)
                        }
                    },
                    onToggleDarkTheme = { darkEnabled ->
                        scope.launch {
                            themeStore.setDarkTheme(darkEnabled)
                        }
                    },
                    onUpdateThemeAppearance = { updated ->
                        scope.launch {
                            themeStore.saveThemeAppearance(updated)
                        }
                    },
                    onResetThemeAppearance = {
                        scope.launch {
                            themeStore.resetThemeAppearance()
                        }
                    },
                    onSyncSystemBars = { useDarkBars ->
                        enableEdgeToEdge(
                            statusBarStyle = if (useDarkBars) {
                                SystemBarStyle.dark(Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                            },
                            navigationBarStyle = if (useDarkBars) {
                                SystemBarStyle.dark(Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
fun RigLedgerApp(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeAppearance: ThemeAppearanceConfig = ThemeAppearanceConfig(themeMode = themeMode),
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    isUsingSystemTheme: Boolean = true,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onUpdateThemeAppearance: (ThemeAppearanceConfig) -> Unit = {},
    onResetThemeAppearance: () -> Unit = {},
    onSyncSystemBars: (Boolean) -> Unit = {},
    auth: FirebaseAuth = remember { Firebase.auth },
) {
    val authFlow = remember(auth) { auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    var isDemoMode by rememberSaveable { mutableStateOf(false) }
    var suppressAutoSignIn by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(user) {
        if (user != null) {
            isDemoMode = false
            suppressAutoSignIn = false
        }
    }

    // Sign-in hero uses a dark asphalt backdrop regardless of app theme; shell tracks isDarkTheme.
    val useDarkSystemBars = if (user == null && !isDemoMode) true else isDarkTheme
    DisposableEffect(useDarkSystemBars) {
        onSyncSystemBars(useDarkSystemBars)
        onDispose {}
    }

    when {
        user != null -> {
            key(user.uid) {
                MainShell(
                    currentUser = user,
                    isDemoMode = false,
                    onSignedOut = {
                        suppressAutoSignIn = true
                    },
                    themeMode = themeMode,
                    themeAppearance = themeAppearance,
                    isDarkTheme = isDarkTheme,
                    isUsingSystemTheme = isUsingSystemTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onUpdateThemeAppearance = onUpdateThemeAppearance,
                    onResetThemeAppearance = onResetThemeAppearance,
                )
            }
        }
        isDemoMode -> {
            key("demo_guest_session") {
                MainShell(
                    currentUser = null,
                    isDemoMode = true,
                    onSignedOut = {
                        suppressAutoSignIn = true
                        isDemoMode = false
                    },
                    themeMode = themeMode,
                    themeAppearance = themeAppearance,
                    isDarkTheme = isDarkTheme,
                    isUsingSystemTheme = isUsingSystemTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onUpdateThemeAppearance = onUpdateThemeAppearance,
                    onResetThemeAppearance = onResetThemeAppearance,
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isDemoMode = false
                    suppressAutoSignIn = false
                },
                onContinueAsGuest = {
                    isDemoMode = true
                },
                suppressAutoSignIn = suppressAutoSignIn,
            )
        }
    }
}
