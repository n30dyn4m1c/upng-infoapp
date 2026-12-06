package app.upnghub

import app.upnghub.push.PushMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushMessageTest {
    @Test
    fun `pipeline data message opens its notice`() {
        val push = PushMessage.parse(
            mapOf("noticeId" to "n1", "title" to "Fees deadline", "body" to "Pay by Friday", "urgent" to "true"),
            notificationTitle = null,
            notificationBody = null,
        )!!
        assertEquals("upnghub://notice/n1", push.target)
        assertTrue(push.urgent)
        assertEquals("Pay by Friday", push.body)
    }

    @Test
    fun `console notification message uses the notification text`() {
        val push = PushMessage.parse(mapOf("noticeId" to "n2"), "Campus closed", "Closed today")!!
        assertEquals("Campus closed", push.title)
        assertEquals("Closed today", push.body)
        assertFalse(push.urgent)
        assertEquals("upnghub://notice/n2", push.target)
    }

    @Test
    fun `link overrides the notice and only app links are accepted`() {
        val toGuide = PushMessage.parse(mapOf("title" to "t", "link" to "upnghub://guide/x"), null, null)!!
        assertEquals("upnghub://guide/x", toGuide.target)
        val external = PushMessage.parse(mapOf("title" to "t", "link" to "https://example.com"), null, null)!!
        assertEquals("upnghub://notices", external.target)
    }

    @Test
    fun `message without a title is dropped`() {
        assertNull(PushMessage.parse(mapOf("noticeId" to "n3"), null, null))
    }

    @Test
    fun `same notice gets the same notification id`() {
        val a = PushMessage.parse(mapOf("noticeId" to "n4", "title" to "A"), null, null)!!
        val b = PushMessage.parse(mapOf("noticeId" to "n4", "title" to "A (updated)"), null, null)!!
        assertEquals(a.notificationId, b.notificationId)
    }
}
