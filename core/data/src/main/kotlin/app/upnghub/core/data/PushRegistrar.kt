package app.upnghub.core.data

/**
 * Subscribes this install to Firebase Cloud Messaging topics. The app module provides the
 * Firebase implementation, so core modules don't depend on Firebase.
 */
interface PushRegistrar {
    /** False when the build has no Firebase config; then nothing is subscribed. */
    val isAvailable: Boolean

    /** Throws if the request fails (for example with no connection); it is retried later. */
    suspend fun subscribe(topic: String)

    suspend fun unsubscribe(topic: String)
}
