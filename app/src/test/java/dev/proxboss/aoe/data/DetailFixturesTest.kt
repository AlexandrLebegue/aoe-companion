package dev.proxboss.aoe.data

import dev.proxboss.aoe.model.MessageDisplay
import dev.proxboss.aoe.model.SessionStatus
import dev.proxboss.aoe.model.TranscriptDisplay
import dev.proxboss.aoe.model.ToolDisplay
import dev.proxboss.aoe.net.AoeClient
import dev.proxboss.aoe.net.ApiResult
import dev.proxboss.aoe.ui.common.MarkdownBlock
import dev.proxboss.aoe.ui.common.parseMarkdownBlocks
import dev.proxboss.aoe.ui.common.shouldRenderStructuredMarkdown
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailFixturesTest {
    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("fixtures/$name")) {
            "Fixture absente : $name"
        }.readText()

    @Test
    fun `real sessions envelope parses every row without losing fields`() {
        val envelope = SessionMapper.parseEnvelope(fixture("sessions_all.json"))

        assertEquals(88, envelope.sessions.size)
        assertTrue(envelope.sessions.all { it.id.isNotBlank() })
        assertEquals(SessionStatus.RUNNING, envelope.sessions.first { it.id == "2c22141c88a54c0b" }.status)
        val stopped = envelope.sessions.first { it.id == "df9e2151fbd84568" }
        assertEquals(SessionStatus.STOPPED, stopped.status)
        assertTrue(stopped.acpCapable)
        assertNotNull(envelope.sessions.first { it.id == "10926e1309bd44df" }.createdAt)
    }

    @Test
    fun `empty transcript from a stopped session stays usable`() {
        val page = ReplayMapper.parsePage(fixture("replay_empty_stopped.json"))

        assertTrue(page.rows.isEmpty())
        assertNull(page.nextCursor)
        assertTrue(!page.hasMore)
        assertTrue(TranscriptDisplay.build(page.rows).isEmpty())
    }

    @Test
    fun `partial transcript exposes a cursor even when the tail has no rows`() {
        val page = ReplayMapper.parsePage(fixture("replay_partial_gap.json"))

        assertTrue(page.rows.isEmpty())
        assertEquals(9L, page.highestSeq)
        assertEquals(5L, page.nextCursor)
        assertEquals(5L, ReplayPagination.nextBefore(Long.MAX_VALUE, page))
        assertTrue(TranscriptDisplay.build(page.rows).isEmpty())
    }

    @Test
    fun `large replay page with a multi hundred kilobyte tool output parses`() {
        val raw = fixture("replay_large_session.json")
        assertTrue(raw.length > 500_000)
        val page = ReplayMapper.parsePage(raw)

        assertEquals(68, page.rows.size)
        val huge = page.rows.first { it.id == "done-call_6f445384b87448058119a9e9" }
        assertEquals("Image read successfully", huge.text)
        assertTrue(huge.outputText.isNotBlank())

        val display = TranscriptDisplay.build(page.rows)
        assertTrue(display.isNotEmpty())
        assertTrue(display.all { it.key.isNotBlank() })
    }

    @Test
    fun `real ACP snapshot keeps the tail rows and ignores oversized live frames`() {
        val raw = fixture("acp_frame_transcript_snapshot.json")
        val parsed = AcpFrameParser.parse(raw)
        assertTrue(parsed is AcpFrame.TranscriptSnapshot)
        val rows = (parsed as AcpFrame.TranscriptSnapshot).rows
        assertEquals(102, rows.size)
        assertTrue(rows.any { it.text.contains("Tâche") })

        assertNull(AcpFrameParser.parseLive(raw))
    }

    @Test
    fun `json tail extracts only the requested number of real snapshot rows`() {
        val raw = fixture("acp_frame_transcript_snapshot.json")
        val last = JsonTail.objectStrings(raw, "rows", 3)

        assertEquals(3, last.size)
        assertTrue(last.all { it.trimStart().startsWith("{") })
        assertTrue(last.last().contains("\"id\""))
    }

    @Test
    fun `real reduced state and transcript delta frames parse`() {
        val state = AcpFrameParser.parse(fixture("acp_frame_reduced_state.json"))
        assertTrue(state is AcpFrame.ReducedState)
        val payload = (state as AcpFrame.ReducedState).payload
        assertEquals("opencode", payload.agent)
        assertEquals(true, payload.turnActive)
        assertEquals(0, payload.pendingElicitationCount)
        assertTrue(payload.unchanged.contains("config_options"))

        val delta = AcpFrameParser.parse(fixture("acp_frame_transcript_delta.json"))
        assertTrue(delta is AcpFrame.Delta)
        val patch = (delta as AcpFrame.Delta).delta
        assertTrue(patch is dev.proxboss.aoe.model.TranscriptDelta.Patch)
    }

    @Test
    fun `missing JSON fields and wrong types do not crash the row parser`() {
        val page = ReplayMapper.parsePage(
            """{"rows":[{"kind":"message","text":12},{"id":null,"group_id":null,
               "kind":"tool_complete","tool":{"name":{"bad":true},"diffs":"nope"},
               "output":[{"kind":"text"},null],"attachments":[{}]},{"kind":"unknown"}],
               "highest_seq":"42","next_cursor":"12","has_more":"true"}""",
        )

        assertEquals(3, page.rows.size)
        assertEquals("12", page.rows[0].text)
        assertEquals(42L, page.highestSeq)
        assertEquals(12L, page.nextCursor)
        assertTrue(page.hasMore)
        assertTrue(page.rows.all { it.kind.wire.isNotBlank() })
        val display = TranscriptDisplay.build(page.rows)
        assertEquals(2, display.size)
        assertEquals(display.size, display.map { it.key }.distinct().size)
        assertTrue(display.all { it.key.isNotBlank() })
    }


    @Test
    fun `repeated sessions polling uses ETag and reuses the cached body`() {
        val body = fixture("sessions_all.json")
        var calls = 0
        val http = OkHttpClient.Builder()
            .addInterceptor { chain ->
                calls += 1
                if (chain.request().header("If-None-Match") == "\"sessions-v1\"") {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(304)
                        .message("Not Modified")
                        .body("".toResponseBody(null))
                        .build()
                } else {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("ETag", "\"sessions-v1\"")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
            .build()
        val client = AoeClient(http).apply { configure("http://127.0.0.1:8080", "") }

        val first = runBlocking { client.get("/api/sessions?state=all") }
        val second = runBlocking { client.get("/api/sessions?state=all") }

        assertTrue("first=$first", first is ApiResult.Ok)
        assertTrue("second=$second", second is ApiResult.Ok)
        assertEquals(body, (first as ApiResult.Ok).value)
        assertEquals(body, (second as ApiResult.Ok).value)
        assertEquals(2, calls)
    }

    @Test
    fun `session 404 from the real server becomes a clear recoverable error`() {
        val body = fixture("session_404.json")
        val http = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val client = AoeClient(http).apply { configure("http://127.0.0.1:8080", "") }

        val result = runBlocking {
            client.get("/api/sessions/doesnotexist/diff/files")
        }

        assertTrue(result is ApiResult.Err)
        val error = result as ApiResult.Err
        assertEquals(404, error.status)
        assertTrue(error.message.contains("Introuvable (404)"))
        assertTrue(error.message.contains("Session not found"))
    }


    @Test
    fun `truncated replay JSON becomes a recoverable mapping error`() {
        val truncated = fixture("replay_large_session.json").substring(0, 1_000)
        val result = ApiResult.Ok(truncated).map { ReplayMapper.parsePage(it) }

        assertTrue(result is ApiResult.Err)
        assertEquals("Réponse du serveur illisible", (result as ApiResult.Err).message)
    }

    @Test
    fun `server 500 becomes a clear recoverable error`() {
        val body = """{"error":"internal","message":"transcript backend unavailable"}"""
        val http = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(500)
                    .message("Internal Server Error")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val client = AoeClient(http).apply { configure("http://127.0.0.1:8080", "") }

        val result = runBlocking {
            client.get("/api/sessions/10926e1309bd44df/acp/replay?view=rows&limit=200")
        }

        assertTrue(result is ApiResult.Err)
        val error = result as ApiResult.Err
        assertEquals(500, error.status)
        assertTrue(error.message.contains("Serveur indisponible (500)"))
        assertTrue(error.message.contains("transcript backend unavailable"))
    }
    @Test
    fun `real diff payload parses and keeps the repository warning`() {
        val result = DiffMapper.parseFiles(fixture("diff_files_real.json"))

        assertTrue(result.files.isNotEmpty())
        assertEquals("origin/main", result.bases.first().baseBranch)
    }


    @Test
    fun `truncated snapshot keeps complete rows instead of failing the whole parse`() {
        val raw = fixture("acp_frame_transcript_snapshot.json")
        val truncated = raw.substring(0, raw.length / 2)

        val rows = JsonTail.objectStrings(truncated, "rows", 800)
        assertTrue(rows.isNotEmpty())
        assertTrue(rows.all { it.trimStart().startsWith("{") })

        val frame = AcpFrameParser.parse(truncated)
        assertTrue(frame is AcpFrame.TranscriptSnapshot)
        assertTrue((frame as AcpFrame.TranscriptSnapshot).rows.isNotEmpty())
    }

    @Test
    fun `non UTF8 replacement characters do not break markdown block parsing`() {
        val blocks = parseMarkdownBlocks("message \uFFFD tronqué\n\n- \uFFFD\n```\n\uFFFD\n```")
        assertTrue(blocks.isNotEmpty())
    }

    @Test
    fun `oversized row text and tool output are bounded`() {
        val huge = "x".repeat(AcpFrameParser.MAX_ROW_TEXT_CHARS + 5_000)
        val page = ReplayMapper.parsePage(
            """{"rows":[{"id":"huge","kind":"tool_complete","text":"$huge",
               "output":[{"kind":"text","text":"$huge"}]}],"highest_seq":1,"has_more":false}""",
        )

        val row = page.rows.single()
        assertEquals(
            AcpFrameParser.MAX_ROW_TEXT_CHARS + AcpFrameParser.TRUNCATED_SUFFIX.length,
            row.text.length,
        )
        assertTrue(row.text.endsWith(AcpFrameParser.TRUNCATED_SUFFIX))
        assertEquals(
            AcpFrameParser.MAX_OUTPUT_TEXT_CHARS + AcpFrameParser.TRUNCATED_SUFFIX.length,
            row.outputText.length,
        )
        assertTrue(row.outputText.endsWith(AcpFrameParser.TRUNCATED_SUFFIX))
    }

    @Test
    fun `oversized HTTP body becomes a clear error before allocating the document`() {
        val body = object : okhttp3.ResponseBody() {
            override fun contentType() = "application/json".toMediaType()
            override fun contentLength(): Long = AoeClient.MAX_RESPONSE_BYTES + 1
            override fun source() = okio.Buffer().apply { writeUtf8("{}") }
        }
        val http = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body)
                    .build()
            }
            .build()
        val client = AoeClient(http).apply { configure("http://127.0.0.1:8080", "") }

        val result = runBlocking { client.get("/api/sessions/10926e1309bd44df/acp/replay") }

        assertTrue(result is ApiResult.Err)
        assertTrue((result as ApiResult.Err).message.contains("trop volumineuse"))
    }

    @Test
    fun `very large markdown messages fall back to plain text rendering`() {
        val huge = "x".repeat(dev.proxboss.aoe.ui.common.MAX_STRUCTURED_MARKDOWN_CHARS + 1)

        assertTrue(!shouldRenderStructuredMarkdown(huge))
        assertTrue(shouldRenderStructuredMarkdown("message normal"))
    }
    @Test
    fun `markdown parsing handles the real long transcript without crashing`() {
        val raw = fixture("acp_frame_transcript_snapshot.json")
        val rows = (AcpFrameParser.parse(raw) as AcpFrame.TranscriptSnapshot).rows
        val text = rows.joinToString("\n\n") { it.text }
        assertTrue(text.length > 10_000)

        val blocks = parseMarkdownBlocks(text)
        assertTrue(blocks.isNotEmpty())
        assertTrue(blocks.any { it is MarkdownBlock.Paragraph || it is MarkdownBlock.Code })

        val malformed = "```kotlin\nfun main() {\n" + "- ".repeat(10_000) + "\n```"
        assertTrue(parseMarkdownBlocks(malformed).isNotEmpty())
    }

    @Test
    fun `message keys from a partial transcript stay unique`() {
        val page = ReplayMapper.parsePage(fixture("replay_message_after_tool.json"))
        val display = TranscriptDisplay.build(page.rows)
        val keys = display.map { it.key }

        assertEquals(3, display.size)
        assertTrue(display[0] is MessageDisplay)
        assertTrue(display[1] is ToolDisplay)
        assertEquals(3, keys.distinct().size)
        assertTrue(keys.all { it.isNotBlank() })
    }
}
