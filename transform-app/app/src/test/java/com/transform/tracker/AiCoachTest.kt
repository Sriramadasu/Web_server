package com.transform.tracker

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import com.transform.tracker.ai.AiCoach
import com.transform.tracker.data.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Drives the real Anthropic SDK request path against a local fake Messages API. */
class AiCoachTest {
    @Test fun sendsPhotoSchemaAndFallbackAndParsesSuggestions() {
        var body = ""
        var beta = ""
        val reply = buildJsonObject {
            put("reply", "Your skin looks a bit dehydrated around the cheeks. Add a hydrating step at night and two more glasses of water.")
            putJsonArray("suggestions") {
                addJsonObject { put("area", "Skin"); put("title", "Add hyaluronic serum"); put("detail", "Hydration at night"); put("field", "add_night_skin_step"); put("value", "Hyaluronic acid serum") }
                addJsonObject { put("area", "Water"); put("title", "Drink 14 glasses"); put("detail", "You're often under target"); put("field", "water_glasses"); put("value", "14") }
                addJsonObject { put("area", "Training"); put("title", "Slow negatives"); put("detail", "3 s lowering"); put("field", "none"); put("value", "") }
            }
        }.toString()
        val server = MockWebServer()
        val resp = buildJsonObject {
            put("id", "msg_test"); put("type", "message"); put("role", "assistant"); put("model", "claude-opus-5-5")
            putJsonArray("content") { addJsonObject { put("type", "text"); put("text", reply) } }
            put("stop_reason", "end_turn"); put("stop_sequence", JsonNull)
            putJsonObject("usage") { put("input_tokens", 1200); put("output_tokens", 150) }
        }.toString()
        server.enqueue(MockResponse().setHeader("content-type", "application/json").setBody(resp))
        server.start()
        try {
            val data = Defaults.data().copy(photos = listOf(PhotoEntry(id = "p1", date = "2026-12-01", kind = "face")))
            val history = listOf(ChatMessage(role = "user", text = "Check my skin", photoIds = listOf("p1")))
            val r = AiCoach("sk-test-key-000000000000000000", "claude-opus-5-5", server.url("/").toString().trimEnd('/'))
                .ask(AiCoach.system(data, LocalDate.of(2026, 12, 2)), history) { byteArrayOf(1, 2, 3) }

            val recorded = server.takeRequest()
            body = recorded.body.readUtf8()
            beta = recorded.getHeader("anthropic-beta") ?: ""
            assertEquals("/v1/messages", recorded.path)
            val req = Json.parseToJsonElement(body).jsonObject
            assertEquals("claude-opus-5-5", req["model"]!!.jsonPrimitive.content)
            assertEquals("default", req["fallbacks"]!!.jsonPrimitive.content)
            assertTrue(beta.contains("server-side-fallback-2026-07-01"))
            assertEquals("json_schema", req["output_config"]!!.jsonObject["format"]!!.jsonObject["type"]!!.jsonPrimitive.content)
            assertEquals("medium", req["output_config"]!!.jsonObject["effort"]!!.jsonPrimitive.content)
            val content = req["messages"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray
            assertEquals("image", content[0].jsonObject["type"]!!.jsonPrimitive.content)
            assertTrue(req["system"]!!.jsonPrimitive.content.contains("2150 kcal"))

            assertTrue(r.text.startsWith("Your skin"))
            assertEquals(3, r.suggestions.size)
            assertEquals(PlanFields.PM_STEP, r.suggestions[0].field)
            assertNull(r.suggestions[2].field)
            val plan = PlanFields.apply(data.plan, r.suggestions[1].field, r.suggestions[1].value)!!
            assertEquals(14, plan.waterGlasses)
        } finally {
            server.shutdown()
        }
    }
}
