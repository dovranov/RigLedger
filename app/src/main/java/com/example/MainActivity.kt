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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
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
            val themeMode by themeStore.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM,
            )
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val scope = rememberCoroutineScope()

            RigLedgerTheme(darkTheme = isDarkTheme) {
                RigLedgerApp(
                    isDarkTheme = isDarkTheme,
                    isUsingSystemTheme = themeMode == ThemeMode.SYSTEM,
                    onToggleDarkTheme = { darkEnabled ->
                        scope.launch {
                            themeStore.setDarkTheme(darkEnabled)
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
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    isUsingSystemTheme: Boolean = true,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSyncSystemBars: (Boolean) -> Unit = {},
    auth: FirebaseAuth = remember { Firebase.auth },
) {
    val authFlow = remember(auth) { auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    // Sign-in hero uses a dark asphalt backdrop regardless of app theme; signed-in shell tracks isDarkTheme.
    val useDarkSystemBars = if (user == null) true else isDarkTheme
    DisposableEffect(useDarkSystemBars) {
        onSyncSystemBars(useDarkSystemBars)
        onDispose {}
    }

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            MainShell(
                currentUser = user,
                onSignedOut = {},
                isDarkTheme = isDarkTheme,
                isUsingSystemTheme = isUsingSystemTheme,
                onToggleDarkTheme = onToggleDarkTheme,
            )
        }
    }
}
