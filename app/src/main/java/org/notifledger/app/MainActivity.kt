package org.notifledger.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import org.notifledger.app.model.ColorSource
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.ui.NotifLedgerNavGraph
import org.notifledger.app.ui.NotifLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application as NotifLedgerApp
            val colorSource by app.settings.colorSource.collectAsStateWithLifecycle(
                initialValue = SettingsManager.DEFAULT_COLOR_SOURCE,
            )

            val blackBackground by app.settings.blackBackground.collectAsStateWithLifecycle(
                initialValue = SettingsManager.DEFAULT_BLACK_BACKGROUND,
            )

            NotifLedgerTheme(
                colorSource = ColorSource.fromValue(colorSource),
                blackBackground = blackBackground,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    // The persistent "listening" notification (NotificationHelper) requires
                    // POST_NOTIFICATIONS on API 33+; request it once on launch.
                    val permissionLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { /* result ignored; status notification simply won't show if denied */ }
                    LaunchedEffect(Unit) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    val navController = rememberNavController()
                    NotifLedgerNavGraph(navController = navController)
                }
            }
        }
    }
}
