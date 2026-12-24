package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigation.SoninkeTextAppRoot
import com.example.ui.MainViewModel
import com.example.ui.theme.SoninkeTextTheme

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels {
        val container = (application as SoninkeTextApp).container
        MainViewModel.Factory(
            documentRepository = container.documentRepository,
            settingsRepository = container.settingsRepository,
            dictionaryRepository = container.dictionaryRepository,
            ecosystemRepository = container.ecosystemRepository,
            cloudSyncProvider = container.cloudSyncProvider
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            SoninkeTextTheme(themeMode = settings.themeMode) {
                SoninkeTextAppRoot(viewModel = mainViewModel)
            }
        }
    }
}
