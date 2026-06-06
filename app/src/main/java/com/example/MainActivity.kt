package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.ui.MainViewModel
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Parse deep link if app is launched from browser redirect
        intent?.data?.let { uri ->
            viewModel.handleDeepLink(uri)
        }

        setContent {
            MyApplicationTheme {
                val snackbarHostState = remember { SnackbarHostState() }

                // Observe snackbar notification triggers from ViewModel
                LaunchedEffect(viewModel) {
                    viewModel.uiEvents.collectLatest { eventMessage ->
                        snackbarHostState.showSnackbar(
                            message = eventMessage,
                            actionLabel = "OK"
                        )
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    MainScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Parse deep link when activity is resumed via browser redirect
        intent.data?.let { uri ->
            viewModel.handleDeepLink(uri)
        }
    }
}

