package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.AppNavigation
import com.example.ui.state.AidViewModel
import com.example.ui.theme.AmorNoCoracaoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AidViewModel = viewModel(factory = AidViewModel.Factory)
            val largeTextMode by viewModel.largeTextMode.collectAsStateWithLifecycle()

            AmorNoCoracaoTheme(largeTextMode = largeTextMode) {
                AppNavigation(
                    viewModel = viewModel,
                    largeTextMode = largeTextMode,
                )
            }
        }
    }
}
