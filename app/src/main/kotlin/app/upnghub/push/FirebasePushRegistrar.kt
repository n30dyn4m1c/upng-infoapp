package app.upnghub.push

import android.content.Context
import app.upnghub.BuildConfig
import app.upnghub.core.data.PushRegistrar
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * FCM topic subscriptions. Without app/google-services.json, Firebase never initialises and
 * [isAvailable] is false, so nothing here touches Firebase.
 */
class FirebasePushRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
) : PushRegistrar {
    override val isAvailable: Boolean
        get() = BuildConfig.FIREBASE_CONFIGURED && FirebaseApp.getApps(context).isNotEmpty()

    override suspend fun subscribe(topic: String) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic).await()
    }

    override suspend fun unsubscribe(topic: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic).await()
    }
}
