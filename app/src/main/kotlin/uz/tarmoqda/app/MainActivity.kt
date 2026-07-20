package uz.tarmoqda.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import org.koin.android.ext.android.inject
import uz.tarmoqda.core.navigation.DeepLinkDispatcher

class MainActivity : ComponentActivity() {
    private val deepLinkDispatcher: DeepLinkDispatcher by inject()
    private val requestNotificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkDispatcher.submit(intent?.dataString)
        requestNotificationPermissionIfNeeded()
        setContent { App() }
    }

    // Android 13+ requires runtime consent to show notifications. Declined is a valid,
    // silent outcome: push registration still happens, the OS just won't display anything.
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted) requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkDispatcher.submit(intent.dataString)
    }
}
