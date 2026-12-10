package app.upnghub.navigation

import android.net.Uri
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Every screen's navigation key. Features never reference each other; this module maps
// their callbacks to keys.

@Serializable data object HomeKey : NavKey
@Serializable data object BrowseKey : NavKey
@Serializable data object DatesKey : NavKey
@Serializable data object SavedKey : NavKey
@Serializable data class TopicKey(val slug: String) : NavKey
@Serializable data class GuideKey(val slug: String) : NavKey
@Serializable data class FaqsKey(val topic: String? = null) : NavKey
@Serializable data object SystemsKey : NavKey
@Serializable data object SearchKey : NavKey
@Serializable data object SurveysKey : NavKey
@Serializable data object GetHelpKey : NavKey
@Serializable data class ContactsKey(val highlight: String? = null) : NavKey
@Serializable data object ChecklistKey : NavKey
@Serializable data object SettingsKey : NavKey
@Serializable data object AboutKey : NavKey
@Serializable data object PrivacyKey : NavKey

/** Top-level destinations shown in the bottom bar. Dates becomes Notices in phase 2. */
val TopLevelKeys: List<NavKey> = listOf(HomeKey, BrowseKey, DatesKey, SavedKey)

/**
 * Parses upnghub:// deep links, used by notices and pushes:
 * upnghub://guide/{slug}, upnghub://topic/{slug}, upnghub://faqs, upnghub://search,
 * upnghub://surveys, upnghub://systems, upnghub://help, upnghub://contacts, upnghub://dates,
 * upnghub://saved, upnghub://checklist
 */
fun parseDeepLink(uri: Uri?): NavKey? {
    if (uri == null || uri.scheme != "upnghub") return null
    val arg = uri.pathSegments.firstOrNull()
    return when (uri.host) {
        "guide" -> arg?.let(::GuideKey)
        "topic" -> arg?.let(::TopicKey)
        "faqs" -> FaqsKey(arg)
        "search" -> SearchKey
        "surveys" -> SurveysKey
        "systems" -> SystemsKey
        "help" -> GetHelpKey
        "contacts" -> ContactsKey(arg)
        "dates" -> DatesKey
        "saved" -> SavedKey
        "checklist" -> ChecklistKey
        else -> null
    }
}
