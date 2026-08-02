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
        setContent { App(onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded) }
    }

    // Invoked only after the signed-in user intentionally opens Notification Center. Android 13+
    // requires runtime consent to show notifications; a declined request remains a valid outcome.
    private fun requestNotificationPermissionIfNeeded() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (shouldRequestNotificationPermission(Build.VERSION.SDK_INT, granted)) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkDispatcher.submit(intent.dataString)
    }
}

internal fun shouldRequestNotificationPermission(sdkInt: Int, granted: Boolean): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU && !granted
