package com.transform.tracker.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.BadRequestException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.errors.RateLimitException
import com.anthropic.models.messages.*
import com.transform.tracker.coach.CoachEngine
import com.transform.tracker.data.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Base64

/**
 * The optional AI coach, backed by Claude through the official Anthropic Java SDK.
 * Only runs when the person adds their own API key and taps send; nothing is sent in the background.
 */
class AiCoach(
    apiKey: String,
    private val model: String,
    baseUrl: String? = null,
) {
    data class Reply(val text: String, val suggestions: List<PlanSuggestion>)

    class CoachException(message: String) : Exception(message)

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .apply { if (baseUrl != null) baseUrl(baseUrl) }
        .build()

    @Serializable
    private data class OutSuggestion(val area: String, val title: String, val detail: String, val field: String, val value: String)

    @Serializable
    private data class Out(val reply: String, val suggestions: List<OutSuggestion> = emptyList())

    private val json = Json { ignoreUnknownKeys = true }

    /** Blocking: call from Dispatchers.IO. */
    fun ask(system: String, history: List<ChatMessage>, imageFor: (String) -> ByteArray?): Reply {
        return try {
            send(system, history, imageFor, withFallback = true)
        } catch (e: BadRequestException) {
            // Accounts without the server-side fallback beta: retry once without it.
            if (e.message?.contains("fallback", ignoreCase = true) == true) send(system, history, imageFor, withFallback = false)
            else throw CoachException("The request was rejected: ${e.message}")
        } catch (e: UnauthorizedException) {
            throw CoachException("Your API key was rejected. Check it in Plan → AI coach.")
        } catch (e: RateLimitException) {
            throw CoachException("Rate limited by the API. Try again in a minute.")
        } catch (e: AnthropicServiceException) {
            throw CoachException("The AI service returned an error (${e.statusCode()}). Try again.")
        } catch (e: CoachException) {
            throw e
        } catch (e: Exception) {
            throw CoachException("Couldn't reach the AI coach. Check your internet connection.")
        }
    }

    private fun send(system: String, history: List<ChatMessage>, imageFor: (String) -> ByteArray?, withFallback: Boolean): Reply {
        val b = MessageCreateParams.builder()
            .model(model)
            .maxTokens(16000L)
            .system(system)
            .outputConfig(
                OutputConfig.builder()
                    .effort(OutputConfig.Effort.MEDIUM)
                    .format(JsonOutputFormat.builder().schema(schema()).build())
                    .build()
            )
        if (withFallback) {
            // Server-side refusal fallback (beta): a refused request is retried on a fallback model.
            b.putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
            b.putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
        }
        val turns = normalise(history)
        val lastUserIndex = turns.indexOfLast { it.role == "user" }
        turns.forEachIndexed { i, m ->
            if (m.role == "assistant") b.addAssistantMessage(m.text)
            else {
                val blocks = mutableListOf<ContentBlockParam>()
                if (i == lastUserIndex) {
                    m.photoIds.forEach { id ->
                        imageFor(id)?.let { bytes ->
                            blocks += ContentBlockParam.ofImage(
                                Base64ImageSource.builder()
                                    .data(Base64.getEncoder().encodeToString(bytes))
                                    .mediaType(Base64ImageSource.MediaType.IMAGE_JPEG)
                                    .build()
                            )
                        }
                    }
                }
                val note = if (i != lastUserIndex && m.photoIds.isNotEmpty()) "\n[${m.photoIds.size} photo(s) were shared earlier]" else ""
                blocks += ContentBlockParam.ofText(m.text + note)
                b.addUserMessageOfContentBlockParams(blocks)
            }
        }

        val msg = client.messages().create(b.build())
        val stop = msg.stopReason().orElse(null)
        if (stop == StopReason.REFUSAL) {
            return Reply("I can't help with that request. Try rephrasing, or ask about your training, food, skin or money plan.", emptyList())
        }
        if (stop == StopReason.MAX_TOKENS) throw CoachException("The reply was cut off. Try a shorter question.")
        val text = msg.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("")
        return parse(text)
    }

    /** Messages must start with the user and alternate; drop failed replies and merge consecutive user turns. */
    private fun normalise(history: List<ChatMessage>): List<ChatMessage> {
        val out = mutableListOf<ChatMessage>()
        for (m in history.filterNot { it.error }.takeLast(24)) {
            val last = out.lastOrNull()
            if (last == null && m.role == "assistant") continue
            if (last != null && last.role == m.role) {
                out[out.size - 1] = last.copy(text = last.text + "\n\n" + m.text, photoIds = last.photoIds + m.photoIds)
            } else out += m
        }
        if (out.lastOrNull()?.role == "assistant") out.removeAt(out.size - 1)
        return out
    }

    internal fun parse(text: String): Reply {
        val o = try { json.decodeFromString(Out.serializer(), text) } catch (e: Exception) { return Reply(text, emptyList()) }
        return Reply(o.reply.trim(), o.suggestions.map { s ->
            val field = s.field.takeIf { it in PlanFields.all }
            PlanSuggestion(area = s.area, title = s.title, detail = s.detail, field = field, value = if (field == null) null else s.value)
        })
    }

    private fun schema(): JsonOutputFormat.Schema {
        val suggestion = mapOf(
            "type" to "object",
            "properties" to mapOf(
                "area" to mapOf("type" to "string", "description" to "One of: Training, Nutrition, Skin, Sleep, Water, Money, Mindset"),
                "title" to mapOf("type" to "string", "description" to "Short imperative title, max 6 words"),
                "detail" to mapOf("type" to "string", "description" to "One or two sentences: what and why"),
                "field" to mapOf("type" to "string", "enum" to PlanFields.all + "none",
                    "description" to "Plan field this changes, or none for advice"),
                "value" to mapOf("type" to "string", "description" to "New value for the field, empty when field is none"),
            ),
            "required" to listOf("area", "title", "detail", "field", "value"),
            "additionalProperties" to false,
        )
        return JsonOutputFormat.Schema.builder()
            .putAdditionalProperty("type", JsonValue.from("object"))
            .putAdditionalProperty("properties", JsonValue.from(mapOf(
                "reply" to mapOf("type" to "string", "description" to "Your message to the user, plain text, short paragraphs or '-' bullets"),
                "suggestions" to mapOf("type" to "array", "items" to suggestion),
            )))
            .putAdditionalProperty("required", JsonValue.from(listOf("reply", "suggestions")))
            .putAdditionalProperty("additionalProperties", JsonValue.from(false))
            .build()
    }

    companion object {
        const val PERSONA = """You are Ascend Coach, a personal transformation coach inside the Ascend app. You coach one person on four things: home dumbbell training, nutrition (Indian food), skin care, and personal finance (emergency fund and spending).

How to coach:
- Be specific to the data below. Quote their numbers. No generic advice.
- Be warm, direct and brief: 60–180 words in `reply` unless they ask for detail. Use short paragraphs or '-' bullets, no markdown headings.
- When a plan change would help, add it to `suggestions`. Use a plan `field` only for: kcal_target (integer kcal), protein_target (integer g), water_glasses (integer), sleep_hours (number), monthly_saving (rupees), goal (recomp | lean_bulk | cut), add_morning_skin_step / add_night_skin_step (short step text). Use field "none" for advice like exercise swaps or recipes. Give at most 4 suggestions, and none when nothing should change.
- Never propose calories below 1,600 or protein above 2.4 g/kg for this person.
- Photos: when the person shares a face or body photo, describe only what is visible and relevant to their goals (skin texture, redness, acne, dark circles, visible muscle definition, posture, relative leanness). Be kind and factual; never comment on attractiveness, and don't guess body-fat to the decimal (give a broad range only if asked). Compare with earlier photos only if they're described in the context.
- You are not a doctor. For persistent acne, rashes, pain, injuries or anything medical, recommend a dermatologist or doctor.
- Money: practical Indian context (savings account, liquid funds, UPI spends). No specific stock picks."""

        /** Everything the coach knows about the person, rebuilt each request from on-device data. */
        fun context(data: AppData, today: LocalDate = LocalDate.now()): String {
            val p = data.plan
            val pr = p.profile
            val sb = StringBuilder()
            sb.appendLine("Today: $today (${today.dayOfWeek})")
            sb.appendLine("Person: ${pr.name.ifBlank { "the user" }}, ${pr.age}, ${pr.sex}, ${pr.heightCm} cm, start weight ${trim1(pr.startWeightKg)} kg. Goal: ${goalLabel(pr.goal)}. Diet: ${pr.diet}.")
            sb.appendLine("Targets: ${p.kcalTarget} kcal, ${p.proteinTarget} g protein, ${p.waterGlasses}×${p.glassMl} ml water, ${trim1(p.sleepTargetH)} h sleep.")
            val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            sb.appendLine("Training (home dumbbells): " + p.schedule.mapIndexed { i, id -> "${days[i]} ${p.workouts.firstOrNull { it.id == id }?.name ?: "Rest"}" }.joinToString(", "))
            p.workouts.forEach { w -> sb.appendLine("  ${w.name}: " + w.exercises.joinToString("; ") { "${it.name} ${it.sets}×${it.reps}" }) }
            sb.appendLine("Skin AM: " + p.morningSkin.joinToString(", ") { it.text })
            sb.appendLine("Skin PM: " + p.nightSkin.joinToString(", ") { it.text })
            sb.appendLine("Last 14 days (date | workout | kcal | protein g | water | sleep h | skin AM/PM):")
            for (i in 13 downTo 0) {
                val d = today.minusDays(i.toLong())
                val l = data.days[d.toString()] ?: continue
                val w = data.workoutFor(d)
                val wk = if (w == null) "rest" else if (l.workoutDone) "${w.name} done" else "${w.name} missed"
                val am = if (p.morningSkin.isNotEmpty() && l.skinAm.containsAll(p.morningSkin.map { it.id })) "Y" else "N"
                val pm = if (p.nightSkin.isNotEmpty() && l.skinPm.containsAll(p.nightSkin.map { it.id })) "Y" else "N"
                sb.appendLine("  $d | $wk | ${l.kcal()} | ${l.protein()} | ${l.water} | ${l.sleepH?.let { trim1(it) } ?: "-"} | $am/$pm")
            }
            val ci = data.checkIns.sortedBy { it.date }.takeLast(8)
            if (ci.isNotEmpty()) {
                sb.appendLine("Weekly check-ins (date | weight kg | waist cm | ${p.liftNames.joinToString(" | ")} kg):")
                ci.forEach { c -> sb.appendLine("  ${c.date} | ${c.weightKg?.let { trim1(it) } ?: "-"} | ${c.waistCm?.let { trim1(it) } ?: "-"} | " + c.lifts.joinToString(" | ") { it?.let { v -> trim1(v) } ?: "-" }) }
            }
            CoachEngine.weeklyRate(data.checkIns)?.let { sb.appendLine("Weight trend: ${trim1(it)} kg/week") }
            sb.appendLine("Money: emergency fund ${rupees(data.totalSaved())} of ${rupees(p.emergencyGoal)}, saving ${rupees(p.monthlySaving)}/month; this month saved ${rupees(data.savedIn(java.time.YearMonth.from(today)))}, spent ${rupees(data.expensesIn(java.time.YearMonth.from(today)).sumOf { it.amount })}" +
                (if (p.monthlySpendBudget > 0) " of ${rupees(p.monthlySpendBudget)} budget." else "."))
            if (data.photos.isNotEmpty()) sb.appendLine("Progress photos on file: " + data.photos.sortedBy { it.date }.takeLast(10).joinToString(", ") { "${it.kind} ${it.date}" })
            val ins = CoachEngine.insights(data, today).take(5)
            if (ins.isNotEmpty()) sb.appendLine("App's own observations: " + ins.joinToString("; ") { it.title })
            return sb.toString()
        }

        fun system(data: AppData, today: LocalDate = LocalDate.now()) = PERSONA + "\n\n<person_data>\n" + context(data, today) + "</person_data>"
    }
}
