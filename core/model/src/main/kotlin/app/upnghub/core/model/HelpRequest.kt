package app.upnghub.core.model

/**
 * Non-personal details attached to a help request so the ICT Division can triage it quickly.
 * Never include names, ID numbers, account names or passwords here.
 */
data class HelpDiagnostics(
    val appVersion: String,
    /** "Android 14 (API 34)", or the browser on the web. */
    val platform: String,
    val online: Boolean,
    /** Local date and time the request was prepared, already formatted. */
    val preparedAt: String,
)

/** A structured "Prepare help request" (Smart Escalation), filled in on the phone, offline. */
data class HelpRequest(
    val campus: String?,
    val serviceCategory: String?,
    val affectedSystem: String?,
    val studentType: String?,
    val description: String,
    val triedGuides: List<String> = emptyList(),
    val troubleshooterTitle: String? = null,
    val troubleshooterPath: List<String> = emptyList(),
    val diagnostics: HelpDiagnostics,
) {
    val isReady: Boolean get() = description.isNotBlank()

    fun emailSubject(): String = buildString {
        append("ICT help request")
        serviceCategory?.takeIf { it.isNotBlank() }?.let { append(": ").append(it) }
        campus?.takeIf { it.isNotBlank() }?.let { append(" (").append(it).append(")") }
    }

    /** Plain text that reads well in WhatsApp, an email, a web form or on a phone shown at the desk. */
    fun format(): String = buildString {
        appendLine("UPNG ICT help request")
        appendLine()
        appendLine("Campus: ${campus.orNotGiven()}")
        appendLine("Service: ${serviceCategory.orNotGiven()}")
        appendLine("Affected system: ${affectedSystem.orNotGiven()}")
        appendLine("Student: ${studentType.orNotGiven()}")
        appendLine("Problem: ${description.trim().take(MAX_DESCRIPTION).ifBlank { NOT_GIVEN }}")
        if (triedGuides.isNotEmpty() || troubleshooterPath.isNotEmpty()) {
            appendLine()
            appendLine("What I already tried:")
            triedGuides.forEach { appendLine("- Guide: $it") }
            if (troubleshooterPath.isNotEmpty()) {
                appendLine("- Step-by-step fix: ${troubleshooterTitle.orNotGiven()}")
                troubleshooterPath.forEachIndexed { i, step -> appendLine("  ${i + 1}. $step") }
            }
        }
        appendLine()
        appendLine("Device details (no personal information):")
        appendLine("- App: UPNG ICT Services ${diagnostics.appVersion}")
        appendLine("- System: ${diagnostics.platform}")
        appendLine("- Connection: ${if (diagnostics.online) "Online" else "Offline"} when this was written")
        appendLine("- Written: ${diagnostics.preparedAt}")
        appendLine()
        appendLine("Student ID number: (add it here)")
        append("Never send your password to anyone, including the ICT Division.")
    }

    companion object {
        const val MAX_DESCRIPTION = 1000
        private const val NOT_GIVEN = "Not given"
        private fun String?.orNotGiven(): String = this?.takeIf { it.isNotBlank() } ?: NOT_GIVEN

        private val secretPattern = Regex(
            """\b(password|passwd|paswod|pasword|pw|pin)\b\s*(is|:|=)\s*\S+""",
            RegexOption.IGNORE_CASE,
        )

        /** True when the text seems to contain a password, so the screen can warn before sharing. */
        fun looksLikeSecret(text: String): Boolean = secretPattern.containsMatchIn(text)
    }
}
