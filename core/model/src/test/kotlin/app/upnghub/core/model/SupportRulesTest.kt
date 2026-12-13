package app.upnghub.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SynonymDictionaryTest {
    private val dictionary = SynonymDictionary(
        listOf(
            SynonymGroup("uis", listOf("uis", "usis", "student portal", "results")),
            SynonymGroup("password", listOf("password", "paswod")),
            SynonymGroup("id-card", listOf("id", "id card", "kard", "lost card")),
            SynonymGroup("wifi", listOf("wifi", "wi-fi", "netwok")),
        ),
    )

    @Test
    fun `typos and shorthand become the group tag`() {
        assertEquals("zsynpassword", dictionary.ftsQuery("paswod"))
        assertEquals("zsynuis", dictionary.ftsQuery("USIS"))
        assertEquals("zsynwifi", dictionary.ftsQuery("Wi-Fi"))
    }

    @Test
    fun `longest phrase wins and other words stay prefix terms`() {
        assertEquals("zsynidcard", dictionary.ftsQuery("lost card"))
        assertEquals("zsynuis login*", dictionary.ftsQuery("student portal login"))
        assertEquals("regist* fee*", dictionary.ftsQuery("regist fee"))
    }

    @Test
    fun `repeated groups collapse and empty input gives null`() {
        assertEquals("zsynidcard", dictionary.ftsQuery("id kard"))
        assertNull(dictionary.ftsQuery("  !!  "))
    }

    @Test
    fun `query is FTS safe`() {
        val query = dictionary.ftsQuery("""wifi" OR -password (x) *""")!!
        assertTrue(query.all { it.isLetterOrDigit() || it == ' ' || it == '*' })
    }

    @Test
    fun `index tags cover phrases, plurals and every group mentioned`() {
        val tags = dictionary.tagsFor("Lost your student ID card? Reset passwords on the Student Portal.")
        assertEquals(setOf("zsynidcard", "zsynpassword", "zsynuis"), tags)
        assertTrue(dictionary.tagsFor("Nothing relevant here").isEmpty())
    }

    @Test
    fun `expand lists the whole group`() {
        assertEquals(listOf("password", "paswod"), dictionary.expand("paswod"))
        assertTrue(dictionary.expand("library").isEmpty())
    }
}

class TroubleshooterRunTest {
    private val tree = Troubleshooter(
        id = "wifi",
        title = "Wi-Fi won't connect",
        summary = "",
        serviceId = "wifi",
        topic = "wifi",
        startNodeId = "a",
        nodes = listOf(
            TroubleshooterNode(
                "a", "In a Wi-Fi area?", "",
                listOf(
                    TroubleshooterOption("Yes", OptionTarget.Next("b")),
                    TroubleshooterOption("No", OptionTarget.Escalate("wifi")),
                ),
            ),
            TroubleshooterNode(
                "b", "Restarted Wi-Fi?", "",
                listOf(
                    TroubleshooterOption("Fixed", OptionTarget.Guide("connecting-to-campus-wifi")),
                    TroubleshooterOption("Slow", OptionTarget.Next("c")),
                    TroubleshooterOption("Broken link", OptionTarget.Next("missing")),
                ),
            ),
            TroubleshooterNode("c", "Others affected?", "", listOf(TroubleshooterOption("Yes", OptionTarget.Escalate("other")))),
        ),
    )

    @Test
    fun `next moves forward and records the path`() {
        val run = TroubleshooterRun(tree).choose(0)
        assertEquals("b", run.currentNode?.id)
        assertEquals(listOf("In a Wi-Fi area? → Yes"), run.pathSummary())
        assertTrue(run.canGoBack)
    }

    @Test
    fun `guide option resolves and escalate option gets stuck with its category`() {
        val resolved = TroubleshooterRun(tree).choose(0).choose(0)
        assertEquals(TroubleshooterOutcome.Resolved("connecting-to-campus-wifi"), resolved.outcome)
        assertNull(resolved.currentNode)
        assertEquals(1f, resolved.progress)

        val stuck = TroubleshooterRun(tree).choose(1)
        assertEquals(TroubleshooterOutcome.StillStuck("wifi"), stuck.outcome)
    }

    @Test
    fun `not solved after a guide escalates in the tree's topic`() {
        val run = TroubleshooterRun(tree).choose(0).choose(0).notSolved()
        assertEquals(TroubleshooterOutcome.StillStuck("wifi"), run.outcome)
        assertEquals(2, run.history.size)
    }

    @Test
    fun `back undoes answers including a finished run`() {
        val finished = TroubleshooterRun(tree).choose(0).choose(0)
        val back = finished.back()
        assertNull(back.outcome)
        assertEquals("b", back.currentNode?.id)
        val start = back.back()
        assertEquals("a", start.currentNode?.id)
        assertTrue(start.history.isEmpty())
        assertFalse(start.canGoBack)
        assertEquals(start, start.back())
    }

    @Test
    fun `invalid choices change nothing and broken links escalate`() {
        val run = TroubleshooterRun(tree)
        assertEquals(run, run.choose(9))
        val broken = run.choose(0).choose(2)
        assertEquals(TroubleshooterOutcome.StillStuck("wifi"), broken.outcome)
    }

    @Test
    fun `progress uses the longest remaining path`() {
        val run = TroubleshooterRun(tree)
        assertEquals(0f, run.progress) // a -> b -> c: 3 questions left
        assertEquals(1f / 3f, run.choose(0).progress, 0.001f) // 1 done, b -> c left
        assertEquals(2f / 3f, run.choose(0).choose(1).progress, 0.001f)
    }
}

class ServiceStatusTest {
    private val now = Instant.parse("2026-12-13T10:00:00Z")

    private fun status(state: ServiceState, updated: Instant? = now, scope: Set<Campus> = emptySet()) =
        ServiceStatus("x", "X", scope, state, "", updated, null, null)

    @Test
    fun `bundled seed is always labelled bundled`() {
        assertEquals(StatusFreshness.BUNDLED, statusFreshness(ContentSource.SEED, now, now, online = true))
        assertEquals(StatusFreshness.BUNDLED, statusFreshness(ContentSource.NETWORK, null, now, online = true))
    }

    @Test
    fun `recent network check is live only while online`() {
        val checked = now.minus(Duration.ofHours(2))
        assertEquals(StatusFreshness.LIVE, statusFreshness(ContentSource.NETWORK, checked, now, online = true))
        assertEquals(StatusFreshness.CACHED, statusFreshness(ContentSource.NETWORK, checked, now, online = false))
        assertEquals(StatusFreshness.CACHED, statusFreshness(ContentSource.NETWORK, now.minus(Duration.ofHours(7)), now, online = true))
        // A clock that went backwards is never "live".
        assertEquals(StatusFreshness.CACHED, statusFreshness(ContentSource.NETWORK, now.plusSeconds(60), now, online = true))
    }

    @Test
    fun `old problems are stale but unknown never is`() {
        val old = now.minus(Duration.ofDays(4))
        assertTrue(status(ServiceState.OUTAGE, old).isStale(now))
        assertFalse(status(ServiceState.OUTAGE, now.minus(Duration.ofDays(1))).isStale(now))
        assertFalse(status(ServiceState.UNKNOWN, old).isStale(now))
        assertFalse(status(ServiceState.OPERATIONAL, old).isStale(now))
    }

    @Test
    fun `overall state is the most severe and unknown ids fall back`() {
        assertEquals(ServiceState.UNKNOWN, emptyList<ServiceStatus>().overallState())
        assertEquals(ServiceState.UNKNOWN, listOf(status(ServiceState.UNKNOWN)).overallState())
        assertEquals(ServiceState.OPERATIONAL, listOf(status(ServiceState.UNKNOWN), status(ServiceState.OPERATIONAL)).overallState())
        assertEquals(ServiceState.OUTAGE, listOf(status(ServiceState.MAINTENANCE), status(ServiceState.OUTAGE)).overallState())
        assertEquals(ServiceState.UNKNOWN, ServiceState.fromId("on-fire"))
    }

    @Test
    fun `campus scope filters like links`() {
        val waigani = status(ServiceState.UNKNOWN, scope = setOf(Campus.WAIGANI))
        assertTrue(waigani.isFor(StudentProfile()))
        assertTrue(waigani.isFor(StudentProfile(campus = Campus.WAIGANI)))
        assertFalse(waigani.isFor(StudentProfile(campus = Campus.TAURAMA)))
    }
}

class HelpRequestTest {
    private val diagnostics = HelpDiagnostics("0.2.0", "Android 14 (API 34)", online = false, preparedAt = "13 Dec 2026, 10:00")

    @Test
    fun `formats every section in order`() {
        val text = HelpRequest(
            campus = "Waigani",
            serviceCategory = "Wi-Fi and internet",
            affectedSystem = "Campus Wi-Fi",
            studentType = "New student",
            description = "  Can't connect in the library  ",
            triedGuides = listOf("Connecting to campus Wi-Fi"),
            troubleshooterTitle = "Campus Wi-Fi won't connect",
            troubleshooterPath = listOf("In a Wi-Fi area? → Yes", "Restarted? → No"),
            diagnostics = diagnostics,
        ).format()
        val expected = """
            UPNG ICT help request

            Campus: Waigani
            Service: Wi-Fi and internet
            Affected system: Campus Wi-Fi
            Student: New student
            Problem: Can't connect in the library

            What I already tried:
            - Guide: Connecting to campus Wi-Fi
            - Step-by-step fix: Campus Wi-Fi won't connect
              1. In a Wi-Fi area? → Yes
              2. Restarted? → No

            Device details (no personal information):
            - App: UPNG ICT Services 0.2.0
            - System: Android 14 (API 34)
            - Connection: Offline when this was written
            - Written: 13 Dec 2026, 10:00

            Student ID number: (add it here)
            Never send your password to anyone, including the ICT Division.
        """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun `missing answers say not given and nothing tried is omitted`() {
        val request = HelpRequest(null, null, "", null, "", diagnostics = diagnostics.copy(online = true))
        val text = request.format()
        assertTrue(text.contains("Campus: Not given"))
        assertTrue(text.contains("Affected system: Not given"))
        assertTrue(text.contains("Problem: Not given"))
        assertTrue(text.contains("Connection: Online"))
        assertFalse(text.contains("What I already tried"))
        assertFalse(request.isReady)
        assertEquals("ICT help request", request.emailSubject())
    }

    @Test
    fun `subject and length limit`() {
        val request = HelpRequest("Taurama", "Student email", null, null, "x".repeat(5000), diagnostics = diagnostics)
        assertEquals("ICT help request: Student email (Taurama)", request.emailSubject())
        assertTrue(request.format().contains("Problem: " + "x".repeat(HelpRequest.MAX_DESCRIPTION) + "\n"))
    }

    @Test
    fun `password-like text is flagged`() {
        assertTrue(HelpRequest.looksLikeSecret("my password is hunter2"))
        assertTrue(HelpRequest.looksLikeSecret("PW: abc123"))
        assertFalse(HelpRequest.looksLikeSecret("I forgot my password"))
    }
}
