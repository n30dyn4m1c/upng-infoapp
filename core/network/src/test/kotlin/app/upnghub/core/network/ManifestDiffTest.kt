package app.upnghub.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestDiffTest {
    private fun manifest(vararg collections: Pair<String, String>, schema: Int = 1, minApp: Int = 1) =
        ManifestDto(
            schemaVersion = schema,
            builtAt = "2026-12-06T00:00:00Z",
            minAppVersion = minApp,
            collections = collections.associate { (name, hash) -> name to CollectionRefDto("$name.$hash.json", hash) },
        )

    @Test
    fun `new device downloads every known collection`() {
        val m = manifest("topics" to "a", "faqs" to "b", "future-thing" to "c")
        assertEquals(listOf("topics", "faqs"), changedCollections(m, emptyMap()))
    }

    @Test
    fun `only changed hashes are downloaded`() {
        val m = manifest("topics" to "a", "guides" to "new", "faqs" to "b")
        val stored = mapOf("topics" to "a", "guides" to "old", "faqs" to "b")
        assertEquals(listOf("guides"), changedCollections(m, stored))
    }

    @Test
    fun `compatibility checks schema and min app version`() {
        assertTrue(manifest(minApp = 3).isCompatible(appVersionCode = 3))
        assertFalse(manifest(minApp = 4).isCompatible(appVersionCode = 3))
        assertFalse(manifest(schema = 2).isCompatible(appVersionCode = 99))
    }
}
