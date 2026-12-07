package app.obol.data.changelog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ChangelogLoaderTest {

    @Test
    fun `parses sample changelog json structure`() {
        val sample = """
            [
              {
                "version": "1.0.0",
                "date": "2026-12-07",
                "title": "Initial Release",
                "highlights": ["Item A", "Item B"]
              }
            ]
        """.trimIndent()

        val entries = ChangelogParser.parse(sample)
        assertEquals(1, entries.size)
        assertEquals("1.0.0", entries.first().version)
        assertEquals("2026-12-07", entries.first().date)
        assertEquals(listOf("Item A", "Item B"), entries.first().highlights)
    }

    @Test
    fun `project raw changelog json resource is valid and non-empty`() {
        val candidates = listOf(
            File("src/main/res/raw/changelog.json"),
            File("app/src/main/res/raw/changelog.json")
        )
        val rawFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected changelog.json to exist", rawFile != null)

        val entries = ChangelogParser.parse(rawFile!!.readText())
        assertTrue(entries.isNotEmpty())
        assertTrue(entries.first().highlights.isNotEmpty())
    }
}
