package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.NgoAuthConfig
import com.example.auth.authStateFlow
import com.example.data.local.AccessibilityPreferences
import com.example.ui.navigation.AppNavigation
import com.example.ui.screens.AuthScreen
import com.example.ui.state.AidViewModel
import com.example.ui.theme.AmorNoCoracaoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accessibilityPrefs = remember(context) { AccessibilityPreferences(context.applicationContext) }
    val globalLargeText by accessibilityPrefs.largeTextMode.collectAsStateWithLifecycle(initialValue = false)

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AmorNoCoracaoTheme(largeTextMode = globalLargeText) {
            AuthScreen(
                largeTextMode = globalLargeText,
                onToggleLargeText = {
                    scope.launch {
                        accessibilityPrefs.setLargeTextMode(!globalLargeText)
                    }
                },
                onAuthSuccess = {},
            )
        }
    } else {
        val uid = user.uid
        val isAdmin = NgoAuthConfig.isVerifiedAdmin(user)
        key(uid) {
            val viewModel: AidViewModel = viewModel(
                key = uid,
                factory = AidViewModel.provideFactory(
                    currentUserId = uid,
                    isAdmin = isAdmin,
                ),
            )
            val largeTextMode by viewModel.largeTextMode.collectAsStateWithLifecycle()
            AmorNoCoracaoTheme(largeTextMode = largeTextMode) {
                AppNavigation(
                    viewModel = viewModel,
                    userEmail = user.email.orEmpty(),
                    isAdmin = isAdmin,
                    largeTextMode = largeTextMode,
                )
            }
        }
    }
}
