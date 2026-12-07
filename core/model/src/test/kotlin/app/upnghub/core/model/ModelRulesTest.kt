package app.upnghub.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ModelRulesTest {
    private val today = LocalDate.of(2027, 2, 1)

    private fun guide(reviewDue: LocalDate?) = Guide(
        slug = "g", topic = "start", title = "Guide", summary = "", bodyMarkdown = "",
        reviewedAt = LocalDate.of(2026, 12, 1), owner = "Registrar's Office", related = emptyList(),
        popular = false, reviewDue = reviewDue,
    )

    @Test
    fun `freshness waits 30 days past the review date before warning students`() {
        assertEquals(Freshness.CURRENT, guide(null).freshness(today))
        assertEquals(Freshness.CURRENT, guide(today).freshness(today))
        assertEquals(Freshness.OVERDUE_GRACE, guide(today.minusDays(1)).freshness(today))
        assertEquals(Freshness.OVERDUE_GRACE, guide(today.minusDays(30)).freshness(today))
        assertEquals(Freshness.OUT_OF_DATE, guide(today.minusDays(31)).freshness(today))
    }

    @Test
    fun `audience shows everything to students who skipped setup`() {
        val waiganiNew = Audience(setOf(Campus.WAIGANI), setOf(StudentType.NEW))
        assertTrue(waiganiNew.includes(StudentProfile()))
        assertTrue(waiganiNew.includes(StudentProfile(Campus.WAIGANI, StudentType.NEW)))
        assertFalse(waiganiNew.includes(StudentProfile(Campus.TAURAMA, null)))
        assertFalse(waiganiNew.includes(StudentProfile(null, StudentType.CONTINUING)))
        assertTrue(Audience.EVERYONE.includes(StudentProfile(Campus.OPEN_COLLEGE, StudentType.POSTGRADUATE)))
    }

    @Test
    fun `links for one campus are hidden from students at another campus`() {
        val moodle = Link("moodle-taurama", "Moodle", "https://smhs.upng.ac.pg", "", "study", true, null, 1, setOf(Campus.TAURAMA))
        assertTrue(moodle.isFor(StudentProfile()))
        assertTrue(moodle.isFor(StudentProfile(campus = Campus.TAURAMA)))
        assertFalse(moodle.isFor(StudentProfile(campus = Campus.WAIGANI)))
        assertEquals("smhs.upng.ac.pg", moodle.host)
        assertEquals("upng.ac.pg", moodle.copy(url = "https://www.upng.ac.pg/announcements").host)
    }

    @Test
    fun `key dates are right now when running or within three weeks`() {
        fun date(start: LocalDate, end: LocalDate? = null) =
            KeyDate("d", "Deadline", start, end, "", null, null, Audience.EVERYONE)
        assertTrue(date(today).isRightNow(today))
        assertTrue(date(today.plusDays(21)).isRightNow(today))
        assertFalse(date(today.plusDays(22)).isRightNow(today))
        assertTrue(date(today.minusDays(5), today.plusDays(2)).isRightNow(today))
        assertFalse(date(today.minusDays(1)).isRightNow(today))
        assertTrue(date(today.minusDays(1)).isPast(today))
    }
}
