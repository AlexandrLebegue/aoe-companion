package dev.proxboss.aoe.ui.create

import dev.proxboss.aoe.data.CreateSessionDraft
import dev.proxboss.aoe.model.AgentInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateSessionDraftTest {
    private val opencode = AgentInfo(
        name = "opencode",
        displayName = "OpenCode",
        kind = "acp",
        installed = true,
        acpCapable = true,
        acpInstalled = true,
        acpCreateReady = true,
        acpAllowed = true,
        alwaysYolo = false,
        acpAlwaysYolo = false,
    )
    private val claude = opencode.copy(name = "claude", displayName = "Claude", acpInstalled = false)

    @Test
    fun `draft pre-fills path group and chooses an installed project tool`() {
        val base = CreateUiState(selectedAgent = "claude", path = "/ancien")
        val draft = CreateSessionDraft(path = "/projet", group = "equipe", tool = "opencode")

        val resolved = applyCreateDraft(base, draft, listOf(claude, opencode))

        assertEquals("/projet", resolved.path)
        assertEquals("equipe", resolved.group)
        assertFalse(resolved.scratch)
        assertEquals("opencode", resolved.selectedAgent)
        assertTrue(resolved.structured)
    }

    @Test
    fun `scratch draft clears the project path and ignores an unknown tool`() {
        val base = CreateUiState(selectedAgent = "claude", path = "/ancien")
        val draft = CreateSessionDraft(path = "/ignore", group = "", scratch = true, tool = "absent")

        val resolved = applyCreateDraft(base, draft, listOf(claude, opencode))

        assertTrue(resolved.scratch)
        assertEquals("", resolved.path)
        assertEquals("claude", resolved.selectedAgent)
    }

    @Test
    fun `no draft keeps the current form values`() {
        val base = CreateUiState(selectedAgent = "claude", path = "/ancien", group = "g")

        assertEquals(base, applyCreateDraft(base, null, listOf(claude, opencode)))
    }
}
