package app.upnghub.navigation

import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Every screen's navigation key. Features never reference each other; this module maps
// their callbacks to keys.

@Serializable data object HomeKey : NavKey
@Serializable data object ExploreKey : NavKey
@Serializable data object NoticesKey : NavKey
@Serializable data object MoreKey : NavKey
@Serializable data class TopicKey(val slug: String) : NavKey
@Serializable data class GuideKey(val slug: String) : NavKey
@Serializable data class NoticeKey(val id: String) : NavKey
@Serializable data class FaqsKey(val topic: String? = null) : NavKey
@Serializable data object SystemsKey : NavKey
@Serializable data object SearchKey : NavKey
@Serializable data object SurveysKey : NavKey
@Serializable data object NotificationSettingsKey : NavKey
@Serializable data object AboutKey : NavKey
@Serializable data object PrivacyKey : NavKey

/** Top-level destinations shown in the bottom bar. */
val TopLevelKeys: List<NavKey> = listOf(HomeKey, ExploreKey, NoticesKey, MoreKey)

/** Intent extras set by pushes sent from the Firebase console (custom data keys). */
const val EXTRA_NOTICE_ID = "noticeId"
const val EXTRA_LINK = "link"

/**
 * The screen an incoming intent asks for: an upnghub:// link in the intent data, or the
 * data keys of a console-sent push, which Android passes as extras when it shows the
 * notification itself (app in the background).
 */
fun intentDeepLink(intent: Intent?): NavKey? {
    if (intent == null) return null
    return parseDeepLink(intent.data)
        ?: intent.getStringExtra(EXTRA_NOTICE_ID)?.takeIf { it.isNotBlank() }?.let(::NoticeKey)
        ?: intent.getStringExtra(EXTRA_LINK)?.let { parseDeepLink(Uri.parse(it)) }
}

/** Parses upnghub:// links. See [deepLinkKey] for the list. */
fun parseDeepLink(uri: Uri?): NavKey? {
    if (uri == null || uri.scheme != DEEP_LINK_SCHEME) return null
    return deepLinkKey(uri.host, uri.pathSegments.orEmpty())
}

const val DEEP_LINK_SCHEME = "upnghub"

/**
 * Maps the host and path of an upnghub:// link to a screen:
 * upnghub://notice/{id}, upnghub://notices, upnghub://guide/{slug}, upnghub://topic/{slug},
 * upnghub://faqs[/{topic}], upnghub://search, upnghub://surveys, upnghub://systems,
 * upnghub://alerts (notice alert settings).
 */
fun deepLinkKey(host: String?, pathSegments: List<String>): NavKey? {
    val arg = pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
    return when (host) {
        "notice" -> arg?.let(::NoticeKey)
        "notices" -> NoticesKey
        "guide" -> arg?.let(::GuideKey)
        "topic" -> arg?.let(::TopicKey)
        "faqs" -> FaqsKey(arg)
        "search" -> SearchKey
        "surveys" -> SurveysKey
        "systems" -> SystemsKey
        "alerts" -> NotificationSettingsKey
        else -> null
    }
}
