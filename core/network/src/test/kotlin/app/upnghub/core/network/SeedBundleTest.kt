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

        assertEquals(manifest.collections.getValue(Collections.GUIDES).count, guides.size)
        val topicSlugs = topics.map { it.slug }.toSet()
        assertTrue(guides.all { it.topic in topicSlugs })
        assertTrue(faqs.all { it.topic in topicSlugs })
        assertTrue(links.any { it.isSystem })
    }
}
