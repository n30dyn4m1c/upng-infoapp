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
    const val NOTICES = "notices"
    val ALL = listOf(TOPICS, GUIDES, FAQS, LINKS, SURVEYS, NOTICES)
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

/**
 * A dated announcement. The publish pipeline also reads `push` (send an FCM message when the
 * notice is first published) and `pushTopic` (default "all"); the app ignores those fields.
 */
@Serializable
data class NoticeDto(
    val id: String,
    val title: String,
    val body: String,
    /** One of the categories listed in docs/content.md; unknown values show as "General". */
    val category: String = "general",
    /** ISO-8601 instant. */
    val publishedAt: String,
    /** ISO-8601 instant after which the app hides the notice. */
    val expiresAt: String? = null,
    val pinned: Boolean = false,
    val urgent: Boolean = false,
    /** Who issued the original notice, for example "UPNG Registrar". */
    val source: String = "",
    /** Where students can read the original, official notice. */
    val sourceUrl: String? = null,
    /** Attachments and related pages, shown as buttons under the notice. */
    val links: List<NoticeLinkDto> = emptyList(),
)

@Serializable
data class NoticeLinkDto(
    val title: String,
    val url: String,
)
