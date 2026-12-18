package com.dellanio.easyfileexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dellanio.easyfileexplorer.data.settings.Settings
import com.dellanio.easyfileexplorer.ui.AppNav
import com.dellanio.easyfileexplorer.ui.permission.AllFilesAccessGate
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as EasyApp
        setContent {
            val settings by app.settingsStore.settings.collectAsStateWithLifecycle(Settings())
            EasyTheme(settings.themeMode) {
                AllFilesAccessGate { AppNav() }
            }
        }
    }
}
