package app.upnghub.core.model

import java.time.Duration
import java.time.Instant

/** The state of one ICT system, as published by the ICT Division in the content bundle. */
enum class ServiceState(val id: String, val severity: Int) {
    OUTAGE("outage", 4),
    DEGRADED("degraded", 3),
    MAINTENANCE("maintenance", 2),
    OPERATIONAL("operational", 1),

    /** No status has been published. Never shown as "working". */
    UNKNOWN("unknown", 0),
    ;

    /** A problem students should know about before they try the system. */
    val isProblem: Boolean get() = this == OUTAGE || this == DEGRADED || this == MAINTENANCE

    companion object {
        fun fromId(id: String?): ServiceState = entries.firstOrNull { it.id == id } ?: UNKNOWN
    }
}

/** One core system (Wi-Fi, student email, UIS, a Moodle site) and its last published state. */
data class ServiceStatus(
    val id: String,
    val name: String,
    /** Campuses the system serves. Empty means every campus. */
    val campusScope: Set<Campus>,
    val state: ServiceState,
    val summary: String,
    /** When the ICT Division last updated this entry. Null if it didn't parse. */
    val updatedAt: Instant?,
    val relatedGuideSlug: String?,
    /** Where the status comes from, for example the Announcements page. */
    val source: String?,
    val order: Int = 0,
) {
    fun isFor(profile: StudentProfile): Boolean =
        campusScope.isEmpty() || profile.campus == null || profile.campus in campusScope

    /**
     * A reported problem older than [maxAge] may already be fixed, so the app says so instead of
     * showing it as current. An "unknown" or "operational" entry is never stale.
     */
    fun isStale(now: Instant, maxAge: Duration = Duration.ofDays(3)): Boolean =
        state.isProblem && updatedAt != null && Duration.between(updatedAt, now) > maxAge
}

/** How fresh the status on screen is, so students know whether to trust it. */
enum class StatusFreshness {
    /** Downloaded from the hosted bundle recently, and the phone is online. */
    LIVE,

    /** Downloaded earlier: "Cached · Last checked …". */
    CACHED,

    /** Only the status built into the app: "Bundled status — connect to refresh". */
    BUNDLED,
}

/**
 * Decides which freshness label to show. Status arrives with the content bundle, so it is only as
 * fresh as the last successful sync ([lastCheckedAt]).
 */
fun statusFreshness(
    source: ContentSource,
    lastCheckedAt: Instant?,
    now: Instant,
    online: Boolean,
    liveWindow: Duration = Duration.ofHours(6),
): StatusFreshness = when {
    source != ContentSource.NETWORK || lastCheckedAt == null -> StatusFreshness.BUNDLED
    online && !lastCheckedAt.isAfter(now) && Duration.between(lastCheckedAt, now) <= liveWindow -> StatusFreshness.LIVE
    else -> StatusFreshness.CACHED
}

/** The headline for a set of systems: the most severe state, or UNKNOWN if nothing is published. */
fun List<ServiceStatus>.overallState(): ServiceState = maxByOrNull { it.state.severity }?.state ?: ServiceState.UNKNOWN
