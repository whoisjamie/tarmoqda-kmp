package uz.tarmoqda.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.koin.android.ext.android.inject
import uz.tarmoqda.core.navigation.DeepLinkDispatcher

class MainActivity : ComponentActivity() {
    private val deepLinkDispatcher: DeepLinkDispatcher by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkDispatcher.submit(intent?.dataString)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkDispatcher.submit(intent.dataString)
    }
}
