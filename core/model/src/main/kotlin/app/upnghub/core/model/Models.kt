package app.upnghub.core.model

import java.time.Instant
import java.time.LocalDate

/**
 * A task group such as "Wi-Fi and internet" or "Student ID card". Groups are data, ordered by [order].
 * (Called a topic in the content bundle for compatibility.)
 */
data class Topic(
    val slug: String,
    val title: String,
    val icon: String,
    val summary: String,
    val order: Int,
)

/** A task guide: a short "In short" answer first, then step-by-step Markdown. */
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
    /** One- to three-sentence answer shown at the top of the guide. */
    val inShort: String = "",
    /** When the owning office must re-check this guide. Null means no review date was set. */
    val reviewDue: LocalDate? = null,
    /** Ids of links (systems, forms and documents) to show under the guide. */
    val links: List<String> = emptyList(),
    /** Ids of contacts to show under "Who can help". */
    val contacts: List<String> = emptyList(),
    val audience: Audience = Audience.EVERYONE,
)

/** Who a piece of content is for. Empty lists mean "everyone". */
data class Audience(
    val campuses: Set<Campus> = emptySet(),
    val students: Set<StudentType> = emptySet(),
) {
    /** True when content with this audience should be shown to [profile]. Unknown answers see everything. */
    fun includes(profile: StudentProfile): Boolean =
        (campuses.isEmpty() || profile.campus == null || profile.campus in campuses) &&
            (students.isEmpty() || profile.studentType == null || profile.studentType in students)

    companion object {
        val EVERYONE = Audience()
    }
}

enum class Campus(val id: String) {
    WAIGANI("waigani"),
    TAURAMA("taurama"),
    OPEN_COLLEGE("open-college"),
    ;

    companion object {
        fun fromId(id: String?): Campus? = entries.firstOrNull { it.id == id }
    }
}

enum class StudentType(val id: String) {
    NEW("new"),
    CONTINUING("continuing"),
    POSTGRADUATE("postgraduate"),
    ;

    companion object {
        fun fromId(id: String?): StudentType? = entries.firstOrNull { it.id == id }
    }
}

/** The two optional setup answers. Stored only on the phone. Null means "not answered". */
data class StudentProfile(
    val campus: Campus? = null,
    val studentType: StudentType? = null,
)

/** How current a guide is, from its review date. */
enum class Freshness { CURRENT, OVERDUE_GRACE, OUT_OF_DATE }

/**
 * Students see a warning only once a guide is more than [graceDays] past its review date
 * (proposal section 2.5). Before that, the overdue report nags the owning office instead.
 */
fun Guide.freshness(today: LocalDate, graceDays: Long = 30): Freshness {
    val due = reviewDue ?: return Freshness.CURRENT
    return when {
        !today.isAfter(due) -> Freshness.CURRENT
        today.isAfter(due.plusDays(graceDays)) -> Freshness.OUT_OF_DATE
        else -> Freshness.OVERDUE_GRACE
    }
}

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
    /** Campuses this link is for, for example one Moodle site per campus. Empty means every campus. */
    val campuses: Set<Campus> = emptySet(),
    /** "pdf" for documents, or null for web pages. */
    val fileType: String? = null,
    /** Download size, shown before the student opens a document. */
    val sizeBytes: Long? = null,
) {
    /** The host shown under the title, so students can see where a link goes. */
    val host: String get() = url.substringAfter("://").substringBefore('/').removePrefix("www.")

    fun isFor(profile: StudentProfile): Boolean =
        campuses.isEmpty() || profile.campus == null || profile.campus in campuses
}

/** An office or emergency service students can call, email or visit. */
data class Contact(
    val id: String,
    val name: String,
    val summary: String,
    val phones: List<String>,
    val emails: List<String>,
    val hours: List<String>,
    val location: String,
    val topic: String?,
    /** A guide with more detail, for example the clinic's services. */
    val guide: String?,
    /** Shown on the Get help now page. */
    val urgent: Boolean,
    val order: Int,
    /** A caveat shown with the contact, for example that a number is still being confirmed. */
    val note: String,
    val source: String?,
    val reviewedAt: LocalDate?,
    /** The office that Prepare help request emails (the ICT Division). */
    val escalation: Boolean = false,
)

/** A key date from an official notice, such as an application deadline. */
data class KeyDate(
    val id: String,
    val title: String,
    val start: LocalDate,
    val end: LocalDate?,
    val detail: String,
    val guide: String?,
    val source: String?,
    val audience: Audience,
) {
    val last: LocalDate get() = end ?: start

    fun isPast(today: LocalDate): Boolean = last.isBefore(today)

    /** Happening now, or starting within [withinDays]: worth a "Right now" card on Home. */
    fun isRightNow(today: LocalDate, withinDays: Long = 21): Boolean =
        !isPast(today) && !start.isAfter(today.plusDays(withinDays))
}

/** One step of the new-student checklist. */
data class ChecklistItem(
    val id: String,
    val title: String,
    val guide: String?,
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

enum class SearchResultType { GUIDE, FAQ, LINK, TOPIC, CONTACT, TROUBLESHOOTER }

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

/** The task group page: its guides, questions, contacts and links. */
data class TopicDetail(
    val topic: Topic,
    val guides: List<Guide>,
    val faqs: List<Faq>,
    val links: List<Link>,
    val contacts: List<Contact> = emptyList(),
)

/** Where the content currently shown on the device came from, and when. */
data class ContentStatus(
    val builtAt: Instant?,
    val lastSyncedAt: Instant?,
    val source: ContentSource,
    val syncEnabled: Boolean,
)

enum class ContentSource { SEED, NETWORK, NONE }
