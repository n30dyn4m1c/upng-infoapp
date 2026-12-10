package app.upnghub.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The wire format of the content bundle (schema version 1).
 *
 * The bundle is a folder with a small `manifest.json` and one JSON array file per collection.
 * Hosted bundles use content-addressed file names (for example `faqs.3f9a2c.json`) that are cached
 * forever; only the manifest is re-checked. The app ships the same format in `assets/seed/`.
 */
object ContentJson {
    val default: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
}

/** Collections the app understands, in the order they are applied. */
object Collections {
    const val TOPICS = "topics"
    const val GUIDES = "guides"
    const val FAQS = "faqs"
    const val LINKS = "links"
    const val SURVEYS = "surveys"
    const val CONTACTS = "contacts"
    const val DATES = "dates"
    const val CHECKLIST = "checklist"
    val ALL = listOf(TOPICS, GUIDES, FAQS, LINKS, SURVEYS, CONTACTS, DATES, CHECKLIST)
}

const val SUPPORTED_SCHEMA_VERSION = 1

@Serializable
data class ManifestDto(
    val schemaVersion: Int,
    /** ISO-8601 instant at which the bundle was built. */
    val builtAt: String,
    /** Oldest app versionCode that can read this bundle. */
    val minAppVersion: Int = 1,
    val collections: Map<String, CollectionRefDto>,
)

@Serializable
data class CollectionRefDto(
    val file: String,
    val hash: String,
    val count: Int = 0,
)

@Serializable
data class TopicDto(
    val slug: String,
    val title: String,
    val icon: String = "info",
    val summary: String = "",
    val order: Int = 0,
)

@Serializable
data class GuideDto(
    val slug: String,
    val topic: String,
    val title: String,
    val summary: String = "",
    val body: String,
    /** ISO-8601 date, for example 2026-12-06. */
    val reviewedAt: String,
    val owner: String = "",
    val related: List<String> = emptyList(),
    val popular: Boolean = false,
    val inShort: String = "",
    /** ISO-8601 date by which the owning office must re-check the guide. */
    val reviewDue: String? = null,
    val links: List<String> = emptyList(),
    val contacts: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val campuses: List<String> = emptyList(),
    val students: List<String> = emptyList(),
)

@Serializable
data class FaqDto(
    val id: String,
    val topic: String,
    val question: String,
    val answer: String,
)

@Serializable
data class LinkDto(
    val id: String,
    val title: String,
    val url: String,
    val description: String = "",
    val topic: String? = null,
    @SerialName("system") val isSystem: Boolean = false,
    val loginGuide: String? = null,
    val order: Int = 0,
    val campuses: List<String> = emptyList(),
    val fileType: String? = null,
    val sizeBytes: Long? = null,
)

@Serializable
data class SurveyDto(
    val id: String,
    val title: String,
    val description: String = "",
    val opensAt: String? = null,
    val closesAt: String? = null,
    /** "external" (phase 1) or "native" (phase 3). */
    val type: String = "external",
    val url: String? = null,
    val requiresSignIn: Boolean = false,
)

@Serializable
data class ContactDto(
    val id: String,
    val name: String,
    val summary: String = "",
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val hours: List<String> = emptyList(),
    val location: String = "",
    val topic: String? = null,
    val guide: String? = null,
    val urgent: Boolean = false,
    val order: Int = 0,
    val note: String = "",
    val source: String? = null,
    val reviewedAt: String? = null,
)

@Serializable
data class KeyDateDto(
    val id: String,
    val title: String,
    /** ISO-8601 date. */
    val start: String,
    val end: String? = null,
    val detail: String = "",
    val guide: String? = null,
    val source: String? = null,
    val campuses: List<String> = emptyList(),
    val students: List<String> = emptyList(),
)

@Serializable
data class ChecklistItemDto(
    val id: String,
    val title: String,
    val guide: String? = null,
    val order: Int = 0,
)
