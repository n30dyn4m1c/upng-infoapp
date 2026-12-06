package app.upnghub.push

/**
 * A notice push, read from an FCM message.
 *
 * The publish pipeline sends data messages with these keys (all strings):
 * - `noticeId`: the notice to open
 * - `title`, `body`: notification text
 * - `urgent`: "true" for the Urgent channel (sound); anything else is quiet
 * - `link` (optional): an upnghub:// link to open instead of the notice
 *
 * Messages composed in the Firebase console are notification messages; their title and body
 * come from the notification part and `noticeId` from the custom data.
 */
data class PushMessage(
    val noticeId: String?,
    val title: String,
    val body: String,
    val urgent: Boolean,
    val link: String?,
) {
    /** The upnghub:// link the notification opens. */
    val target: String
        get() = link ?: noticeId?.let { "upnghub://notice/$it" } ?: "upnghub://notices"

    /** Stable per notice, so a repeated push replaces the earlier notification. */
    val notificationId: Int
        get() = (noticeId ?: title).hashCode()

    companion object {
        fun parse(data: Map<String, String>, notificationTitle: String?, notificationBody: String?): PushMessage? {
            val title = data["title"]?.takeIf { it.isNotBlank() } ?: notificationTitle?.takeIf { it.isNotBlank() }
                ?: return null
            return PushMessage(
                noticeId = data["noticeId"]?.trim()?.takeIf { it.isNotEmpty() },
                title = title,
                body = data["body"] ?: notificationBody.orEmpty(),
                urgent = data["urgent"]?.lowercase() in setOf("true", "1", "yes"),
                link = data["link"]?.takeIf { it.startsWith("upnghub://") },
            )
        }
    }
}
