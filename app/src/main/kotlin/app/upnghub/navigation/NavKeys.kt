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
@Serializable data object StatusKey : NavKey
@Serializable data object TroubleshootersKey : NavKey
@Serializable data class TroubleshooterKey(val id: String) : NavKey

/** Prepare help request, with whatever the opening screen already knows. */
@Serializable
data class HelpRequestKey(
    val category: String? = null,
    val guideSlug: String? = null,
    val troubleshooterId: String? = null,
    val path: List<String> = emptyList(),
) : NavKey

/** Top-level destinations shown in the bottom bar. Dates becomes Notices in phase 2. */
val TopLevelKeys: List<NavKey> = listOf(HomeKey, BrowseKey, DatesKey, SavedKey)

/**
 * Parses deep links, used by notices, pushes and shared web links:
 * upnghub://guide/{slug}, upnghub://topic/{slug}, upnghub://faqs, upnghub://search,
 * upnghub://surveys, upnghub://systems, upnghub://help, upnghub://contacts, upnghub://dates,
 * upnghub://saved, upnghub://checklist, upnghub://status, upnghub://troubleshoot[/{id}],
 * upnghub://request
 *
 * When the build sets -Pupng.webHost, https://{webHost}/ links to the web app open here too
 * (Android App Links): see [parseWebLink].
 */
fun parseDeepLink(uri: Uri?, webHost: String = ""): NavKey? {
    if (uri == null) return null
    if (uri.scheme == "https") return if (webHost.isNotBlank() && uri.host == webHost) parseWebLink(uri.pathSegments) else null
    if (uri.scheme != "upnghub") return null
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
        "status" -> StatusKey
        "troubleshoot" -> arg?.let(::TroubleshooterKey) ?: TroubleshootersKey
        "request" -> HelpRequestKey(category = arg)
        else -> null
    }
}

/**
 * Maps the web app's paths (the same content, built by scripts/build_web.py) to screens:
 * /guides/{slug}/, /topics/{slug}/, /help/, /help/request/, /status/, /troubleshoot/[{id}/],
 * /faqs/, /systems/, /checklist/, /saved/, /dates/, /search/ and / (Home).
 */
fun parseWebLink(segments: List<String>): NavKey? {
    val parts = segments.filter { it.isNotBlank() }
    val arg = parts.getOrNull(1)
    return when (parts.firstOrNull()) {
        null -> HomeKey
        "guides" -> arg?.let(::GuideKey)
        "topics" -> arg?.let(::TopicKey)
        "help" -> if (arg == "request") HelpRequestKey() else GetHelpKey
        "status" -> StatusKey
        "troubleshoot" -> arg?.let(::TroubleshooterKey) ?: TroubleshootersKey
        "faqs" -> FaqsKey()
        "systems" -> SystemsKey
        "checklist" -> ChecklistKey
        "saved" -> SavedKey
        "dates" -> DatesKey
        "search" -> SearchKey
        else -> null
    }
}
