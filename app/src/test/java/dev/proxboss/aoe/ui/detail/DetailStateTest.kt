package dev.proxboss.aoe.ui.detail

import dev.proxboss.aoe.data.ReplayMapper
import dev.proxboss.aoe.model.TranscriptDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailStateTest {
    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("fixtures/$name")) {
            "Fixture absente : $name"
        }.readText()

    @Test
    fun `existing display fix keeps keys unique when a group resumes after a tool`() {
        val page = ReplayMapper.parsePage(fixture("replay_message_after_tool.json"))
        val display = TranscriptDisplay.build(page.rows)

        assertEquals(3, display.size)
        assertEquals(display.size, display.map { it.key }.distinct().size)
        assertTrue(display.all { it.key.isNotBlank() })
    }

    @Test
    fun `existing display fix gives blank partial ids a unique fallback key`() {
        val page = ReplayMapper.parsePage(
            """{"rows":[{"kind":"notice","text":"vide"},{"kind":"notice","text":"vide aussi"},
               {"id":"notice-1","kind":"notice","text":"ok"}],"highest_seq":1,"has_more":false}""",
        )
        val display = TranscriptDisplay.build(page.rows)

        assertEquals(3, display.size)
        assertEquals(3, display.map { it.key }.distinct().size)
        assertTrue(display.all { it.key.isNotBlank() })
    }

    @Test
    fun `missing session gets a clear error instead of an empty transcript`() {
        assertEquals(MISSING_SESSION_MESSAGE, missingSessionError(false))
        assertEquals(null, missingSessionError(true))
    }
}
