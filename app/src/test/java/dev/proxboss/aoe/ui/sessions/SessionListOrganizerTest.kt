package dev.proxboss.aoe.ui.sessions

import dev.proxboss.aoe.data.CreateSessionDraft
import dev.proxboss.aoe.data.SessionMapper
import dev.proxboss.aoe.data.SessionStore
import dev.proxboss.aoe.model.Session
import dev.proxboss.aoe.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SessionListOrganizerTest {
    private fun sessions(): List<Session> {
        val raw = checkNotNull(javaClass.classLoader?.getResource("fixtures/sessions_all.json")).readText()
        return SessionMapper.parseEnvelope(raw).sessions
    }

    private fun idleBase(): Session =
        sessions().first {
            it.status == SessionStatus.IDLE && !it.isArchived && !it.isTrashed
        }

    @Test
    fun `ongoing sessions stay at the top over pinned and recent idle ones`() {
        val idle = idleBase()
        val pinnedRecent = idle.copy(
            id = "pinned-recent",
            title = "Épinglée récente",
            status = SessionStatus.IDLE,
            pinnedAt = "2026-11-11T12:00:00Z",
            favorited = true,
            lastAccessedAt = Instant.parse("2030-01-01T00:00:00Z"),
        )
        val ongoingOld = idle.copy(
            id = "ongoing-old",
            title = "En cours ancienne",
            status = SessionStatus.RUNNING,
            pinnedAt = null,
            favorited = false,
            lastAccessedAt = Instant.parse("2020-01-01T00:00:00Z"),
        )

        val byActivity = sortSessionsForList(
            listOf(pinnedRecent, ongoingOld),
            SessionSortMode.ACTIVITY,
            emptyMap(),
        )
        assertEquals("ongoing-old", byActivity.first().id)

        val manual = sortSessionsForList(
            listOf(pinnedRecent, ongoingOld),
            SessionSortMode.MANUAL,
            mapOf("pinned-recent" to 0, "ongoing-old" to 1),
        )
        assertEquals("ongoing-old", manual.first().id)

        val waiting = ongoingOld.copy(id = "waiting", status = SessionStatus.WAITING)
        val starting = ongoingOld.copy(id = "starting", status = SessionStatus.STARTING)
        val creating = ongoingOld.copy(id = "creating", status = SessionStatus.CREATING)
        assertTrue(listOf(waiting, starting, creating).all { it.isOngoing })
    }

    @Test
    fun `recent folder keeps ongoing conversations first and excludes archived ones`() {
        val idle = idleBase()
        val olderOngoing = idle.copy(
            id = "ongoing",
            status = SessionStatus.RUNNING,
            lastAccessedAt = Instant.parse("2020-01-01T00:00:00Z"),
            pinnedAt = null,
            archivedAt = null,
            trashedAt = null,
        )
        val recentIdle = idle.copy(
            id = "recent",
            status = SessionStatus.IDLE,
            lastAccessedAt = Instant.parse("2030-01-01T00:00:00Z"),
            pinnedAt = null,
            archivedAt = null,
            trashedAt = null,
        )
        val archived = recentIdle.copy(
            id = "archived",
            archivedAt = "2026-11-11T12:00:00Z",
            lastAccessedAt = Instant.parse("2031-01-01T00:00:00Z"),
        )

        val recent = recentConversations(listOf(recentIdle, olderOngoing, archived), limit = 2)

        assertEquals(listOf("ongoing", "recent"), recent.map { it.id })
    }

    @Test
    fun `creating from a project pre-fills the project path group and tool`() {
        val session = sessions().first {
            it.projectPath.isNotBlank() && it.tool.isNotBlank() && !it.scratch
        }.copy(groupPath = "equipe/projet")
        val workspace = WorkspaceUi(
            id = session.projectPath,
            label = "Projet",
            projectPath = session.projectPath,
            sessions = listOf(session),
        )

        val draft = createDraftForWorkspace(workspace)

        assertEquals(session.projectPath, draft.path)
        assertEquals("equipe/projet", draft.group)
        assertEquals(session.tool, draft.tool)
        assertTrue(!draft.scratch)
    }

    @Test
    fun `creating from the scratch folder requests a scratch session`() {
        val session = sessions().first { it.scratch }
        val workspace = WorkspaceUi(
            id = "__scratch__",
            label = "Scratch",
            projectPath = "__scratch__",
            sessions = listOf(session),
            scratch = true,
        )

        val draft = createDraftForWorkspace(workspace)

        assertTrue(draft.scratch)
        assertEquals("", draft.path)
        assertEquals(session.tool, draft.tool)
    }

    @Test
    fun `pending create draft is consumed once`() {
        val store = SessionStore()
        val draft = CreateSessionDraft(path = "/repo", group = "g", tool = "opencode")

        store.requestCreateSession(draft)

        assertEquals(draft, store.consumeCreateSessionDraft())
        assertNull(store.consumeCreateSessionDraft())
    }
}
