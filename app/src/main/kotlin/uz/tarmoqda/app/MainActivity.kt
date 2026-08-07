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
import androidx.core.view.WindowCompat
import org.koin.android.ext.android.inject
import uz.tarmoqda.core.navigation.DeepLinkDispatcher

class MainActivity : ComponentActivity() {
    private val deepLinkDispatcher: DeepLinkDispatcher by inject()
    private val requestNotificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hands off from the splash theme before the first frame, so the splash background never
        // persists behind the app.
        setTheme(R.style.AppTheme)
        super.onCreate(savedInstanceState)
        // Draw behind the transparent system bars. Compose consumes the insets itself: the
        // navigation bar via TarmoqdaBottomBar, the status bar via the app shell.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        deepLinkDispatcher.submit(intent?.dataString)
        setContent {
            App(
                onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                onAppearanceResolved = ::applySystemBarAppearance,
            )
        }
    }

    /**
     * Matches system-bar icon contrast to what the app is actually painting.
     *
     * The app's appearance follows a stored preference (system, light or dark), so a resource
     * qualifier cannot decide this — only the composition knows the resolved value. Light icons on
     * a dark app, dark icons on a light one; the bars themselves stay transparent.
     */
    private fun applySystemBarAppearance(darkTheme: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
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
