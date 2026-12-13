package app.upnghub

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.designsystem.HubTheme
import app.upnghub.feature.onboarding.WelcomeScreen
import app.upnghub.navigation.parseDeepLink
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var preferences: HubPreferences

    private val pendingDeepLink = mutableStateOf<NavKey?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pendingDeepLink.value = parseDeepLink(intent?.data, BuildConfig.WEB_HOST)
        setContent {
            HubTheme {
                // Null until the setting has loaded, so returning students never see the welcome
                // screen flash. Deep links skip the welcome screen (it can be done later in Settings).
                val setupDone by preferences.setupDone.collectAsStateWithLifecycle(initialValue = null)
                when {
                    setupDone == false && pendingDeepLink.value == null -> WelcomeScreen(onDone = {})
                    setupDone != null -> HubApp(
                        deepLink = pendingDeepLink.value,
                        onDeepLinkHandled = { pendingDeepLink.value = null },
                        appVersion = BuildConfig.VERSION_NAME,
                        feedbackEmail = BuildConfig.FEEDBACK_EMAIL,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseDeepLink(intent.data, BuildConfig.WEB_HOST)?.let { pendingDeepLink.value = it }
    }
}
