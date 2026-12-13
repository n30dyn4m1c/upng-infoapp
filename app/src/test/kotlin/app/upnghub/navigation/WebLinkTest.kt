package app.upnghub.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** App Links: web app paths (https://<webHost>/...) open the matching screen. */
class WebLinkTest {
    @Test
    fun `guide topic and troubleshooter paths carry their slug`() {
        assertEquals(GuideKey("connecting-to-campus-wifi"), parseWebLink(listOf("guides", "connecting-to-campus-wifi")))
        assertEquals(TopicKey("wifi"), parseWebLink(listOf("topics", "wifi", "")))
        assertEquals(TroubleshooterKey("lost-id-card"), parseWebLink(listOf("troubleshoot", "lost-id-card")))
        assertEquals(TroubleshootersKey, parseWebLink(listOf("troubleshoot")))
    }

    @Test
    fun `key routes map to screens and unknown paths are ignored`() {
        assertEquals(HomeKey, parseWebLink(emptyList()))
        assertEquals(GetHelpKey, parseWebLink(listOf("help")))
        assertEquals(HelpRequestKey(), parseWebLink(listOf("help", "request")))
        assertEquals(StatusKey, parseWebLink(listOf("status")))
        assertNull(parseWebLink(listOf("guides")))
        assertNull(parseWebLink(listOf("wp-admin")))
    }
}
