package app.upnghub.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks that the seed bundled in the APK parses with the same DTOs the app uses at runtime. */
class SeedBundleTest {
    private val seedDir = File("../../app/src/main/assets/seed")

    @Test
    fun `seed manifest and collections parse`() {
        val manifest = decodeManifest(File(seedDir, "manifest.json").readText())
        assertTrue(manifest.isCompatible(appVersionCode = 1))
        assertEquals(Collections.ALL.toSet(), manifest.collections.keys)

        fun file(name: String) = File(seedDir, manifest.collections.getValue(name).file).readText()
        val topics = decodeCollection(file(Collections.TOPICS), TopicDto.serializer())
        val guides = decodeCollection(file(Collections.GUIDES), GuideDto.serializer())
        val faqs = decodeCollection(file(Collections.FAQS), FaqDto.serializer())
        val links = decodeCollection(file(Collections.LINKS), LinkDto.serializer())
        decodeCollection(file(Collections.SURVEYS), SurveyDto.serializer())
        val contacts = decodeCollection(file(Collections.CONTACTS), ContactDto.serializer())
        val dates = decodeCollection(file(Collections.DATES), KeyDateDto.serializer())
        val checklist = decodeCollection(file(Collections.CHECKLIST), ChecklistItemDto.serializer())

        assertEquals(manifest.collections.getValue(Collections.GUIDES).count, guides.size)
        val topicSlugs = topics.map { it.slug }.toSet()
        assertTrue(guides.all { it.topic in topicSlugs })
        assertTrue(faqs.all { it.topic in topicSlugs })
        assertTrue(links.any { it.isSystem })

        // Every guide leads with a short answer, and its references resolve.
        val guideSlugs = guides.map { it.slug }.toSet()
        val linkIds = links.map { it.id }.toSet()
        val contactIds = contacts.map { it.id }.toSet()
        assertTrue(guides.all { it.inShort.isNotBlank() })
        assertTrue(guides.all { g -> g.links.all { it in linkIds } && g.contacts.all { it in contactIds } })
        assertTrue(checklist.all { it.guide == null || it.guide in guideSlugs })
        assertTrue(dates.all { it.guide == null || it.guide in guideSlugs })

        // Get help now must never be empty: it has to work offline from the seed alone.
        assertTrue(contacts.any { it.urgent })
    }
}
