package app.upnghub.core.model

import java.time.Instant
import java.time.LocalDate

/** A student-facing topic such as "Registration and enrolment". Topics are data, ordered by [order]. */
data class Topic(
    val slug: String,
    val title: String,
    val icon: String,
    val summary: String,
    val order: Int,
)

/** A step-by-step article written in Markdown. */
data class Guide(
    val slug: String,
    val topic: String,
    val title: String,
    val summary: String,
    val bodyMarkdown: String,
    val reviewedAt: LocalDate,
    val owner: String,
    val related: List<String>,
    val popular: Boolean,
)

data class Faq(
    val id: String,
    val topic: String,
    val question: String,
    val answerMarkdown: String,
)

/**
 * An external link. When [isSystem] is true it is one of UPNG's official online systems
 * (ERP, Moodle, email) and appears in the systems directory and the Home grid.
 */
data class Link(
    val id: String,
    val title: String,
    val url: String,
    val description: String,
    val topic: String?,
    val isSystem: Boolean,
    val loginGuide: String?,
    val order: Int,
)

sealed interface SurveyMode {
    /** Phase 1: the survey is an external form (for example Google Forms) opened in a Custom Tab. */
    data class External(val url: String) : SurveyMode

    /** Phase 3: native in-app survey. Not implemented yet. */
    data object Native : SurveyMode
}

data class Survey(
    val id: String,
    val title: String,
    val description: String,
    val opensAt: Instant?,
    val closesAt: Instant?,
    val mode: SurveyMode,
    val requiresSignIn: Boolean,
) {
    fun isOpen(now: Instant): Boolean =
        (opensAt == null || !now.isBefore(opensAt)) && (closesAt == null || now.isBefore(closesAt))
}

enum class SearchResultType { GUIDE, FAQ, LINK, TOPIC, NOTICE }

data class SearchResult(
    val type: SearchResultType,
    /** Slug or id of the matched item. */
    val refId: String,
    val title: String,
    /** Short excerpt with the matched terms wrapped in [SNIPPET_MARK_START] and [SNIPPET_MARK_END]. */
    val snippet: String,
) {
    companion object {
        const val SNIPPET_MARK_START = "\u0002"
        const val SNIPPET_MARK_END = "\u0003"
    }
}

/** The topic page: everything for one task, in three sections. */
data class TopicDetail(
    val topic: Topic,
    val guides: List<Guide>,
    val faqs: List<Faq>,
    val links: List<Link>,
)

/** Where the content currently shown on the device came from, and when. */
data class ContentStatus(
    val builtAt: Instant?,
    val lastSyncedAt: Instant?,
    val source: ContentSource,
    val syncEnabled: Boolean,
)

enum class ContentSource { SEED, NETWORK, NONE }

/** A dated announcement, such as a registration deadline or a campus closure. */
data class Notice(
    val id: String,
    val title: String,
    val bodyMarkdown: String,
    /** Category key, for example "registration". See [NoticeCategories]. */
    val category: String,
    val publishedAt: Instant,
    val expiresAt: Instant?,
    val pinned: Boolean,
    val urgent: Boolean,
    val source: String,
    val sourceUrl: String?,
    val links: List<NoticeLink>,
    val isRead: Boolean,
) {
    fun isExpired(now: Instant): Boolean = expiresAt != null && !now.isBefore(expiresAt)
}

data class NoticeLink(val title: String, val url: String)

/** Category keys the app has labels for. Content may use others; they show as [GENERAL]. */
object NoticeCategories {
    const val GENERAL = "general"
    const val ACADEMIC = "academic"
    const val REGISTRATION = "registration"
    const val FEES = "fees"
    const val EXAMS = "exams"
    const val EVENTS = "events"
    const val CAMPUS = "campus"
    const val APP = "app"
    val ALL = listOf(GENERAL, ACADEMIC, REGISTRATION, FEES, EXAMS, EVENTS, CAMPUS, APP)

    fun normalize(key: String): String = key.lowercase().takeIf { it in ALL } ?: GENERAL
}

/**
 * A Firebase Cloud Messaging topic a student can follow. The publish pipeline sends each
 * notice to one topic (default [ALL]).
 */
enum class PushTopic(val id: String, val enabledByDefault: Boolean) {
    ALL("all", enabledByDefault = true),
    CAMPUS_WAIGANI("campus-waigani", enabledByDefault = false),
    CAMPUS_TAURAMA("campus-taurama", enabledByDefault = false),
    FIRST_YEAR("first-year", enabledByDefault = false),
    POSTGRADUATE("postgraduate", enabledByDefault = false),
    ;

    companion object {
        fun fromId(id: String): PushTopic? = entries.firstOrNull { it.id == id }
        val defaults: Set<PushTopic> = entries.filter { it.enabledByDefault }.toSet()
    }
}

/** The student's alert choices and whether this build can receive pushes at all. */
data class NotificationSettings(
    val topics: Set<PushTopic>,
    /** False when the build has no Firebase config (app/google-services.json). */
    val pushAvailable: Boolean,
    /** Whether the one-time "turn on alerts" card has been shown. */
    val promptShown: Boolean,
)
