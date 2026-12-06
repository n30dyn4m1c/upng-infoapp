package app.upnghub

import app.upnghub.navigation.FaqsKey
import app.upnghub.navigation.GuideKey
import app.upnghub.navigation.NoticeKey
import app.upnghub.navigation.NoticesKey
import app.upnghub.navigation.NotificationSettingsKey
import app.upnghub.navigation.deepLinkKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkTest {
    @Test
    fun `notice links open the notice or the list`() {
        assertEquals(NoticeKey("fees-deadline-2027"), deepLinkKey("notice", listOf("fees-deadline-2027")))
        assertEquals(NoticesKey, deepLinkKey("notices", emptyList()))
        assertEquals(NotificationSettingsKey, deepLinkKey("alerts", emptyList()))
    }

    @Test
    fun `links that need an id are ignored without one`() {
        assertNull(deepLinkKey("notice", emptyList()))
        assertNull(deepLinkKey("guide", listOf("")))
    }

    @Test
    fun `phase 1 links still work`() {
        assertEquals(GuideKey("how-to-register-online"), deepLinkKey("guide", listOf("how-to-register-online")))
        assertEquals(FaqsKey(null), deepLinkKey("faqs", emptyList()))
        assertEquals(FaqsKey("fees"), deepLinkKey("faqs", listOf("fees")))
        assertNull(deepLinkKey("unknown", emptyList()))
    }
}
