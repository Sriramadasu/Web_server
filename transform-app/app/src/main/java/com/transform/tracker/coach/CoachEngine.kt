package com.transform.tracker.coach

import com.transform.tracker.data.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class InsightKind { WORKOUT, FOOD, SKIN, WATER, SLEEP, BODY, MONEY, MINDSET }

sealed interface InsightAction {
    data class Apply(val suggestion: PlanSuggestion) : InsightAction
    data object OpenRecipes : InsightAction
    data object OpenCheckIn : InsightAction
    data object OpenPhotos : InsightAction
}

data class Insight(
    val id: String,
    val kind: InsightKind,
    val title: String,
    val body: String,
    val priority: Int,
    val action: InsightAction? = null,
    val actionLabel: String? = null,
)

data class Tip(val kind: InsightKind, val title: String, val body: String)

/**
 * The offline coach. Pure functions over AppData — no network, deterministic, testable.
 * Produces today's insights (ranked) and suggestions that can be applied to the plan in one tap.
 */
object CoachEngine {

    fun weeklyRate(checkIns: List<CheckIn>): Double? {
        val pts = checkIns.filter { it.weightKg != null }.sortedBy { it.date }.takeLast(4)
        if (pts.size < 2) return null
        val days = ChronoUnit.DAYS.between(LocalDate.parse(pts.first().date), LocalDate.parse(pts.last().date))
        if (days < 6) return null
        return (pts.last().weightKg!! - pts.first().weightKg!!) / days * 7
    }

    /** Healthy weekly weight-change window for a goal, in kg/week. */
    fun targetRange(goal: String): ClosedFloatingPointRange<Double> = when (goal) {
        "lean_bulk" -> 0.1..0.35
        "cut" -> -0.6..-0.2
        else -> -0.25..0.15
    }

    fun insights(data: AppData, today: LocalDate = LocalDate.now(), now: LocalTime = LocalTime.now()): List<Insight> {
        val out = mutableListOf<Insight>()
        val p = data.plan
        val log = data.log(today)
        val key = today.toString()

        // ---- Body composition: steer calories from the real weight trend ----
        weeklyRate(data.checkIns)?.let { rate ->
            val range = targetRange(p.profile.goal)
            val goal = goalLabel(p.profile.goal).lowercase()
            val r = trim1(rate)
            when {
                rate > range.endInclusive -> {
                    val newK = p.kcalTarget - 150
                    out += Insight("body-high-${p.kcalTarget}", InsightKind.BODY,
                        "Weight is rising faster than planned",
                        "You're averaging ${if (rate > 0) "+" else ""}$r kg/week; for $goal aim for ${"%+.2f".format(range.start)} to ${"%+.2f".format(range.endInclusive)}. Trim 150 kcal — mostly from oil and snacks, not protein.",
                        95, InsightAction.Apply(PlanSuggestion(area = "Nutrition", title = "Calories to $newK", detail = "Slow the gain", field = PlanFields.KCAL, value = "$newK")),
                        "Set $newK kcal")
                }
                rate < range.start -> {
                    val newK = p.kcalTarget + 150
                    out += Insight("body-low-${p.kcalTarget}", InsightKind.BODY,
                        "You're losing faster than planned",
                        "Averaging $r kg/week. For $goal that risks losing muscle. Add 150 kcal (an extra roti + curd).",
                        95, InsightAction.Apply(PlanSuggestion(area = "Nutrition", title = "Calories to $newK", detail = "Protect muscle", field = PlanFields.KCAL, value = "$newK")),
                        "Set $newK kcal")
                }
                else -> out += Insight("body-ok-$key", InsightKind.BODY, "Weight trend is on track",
                    "${if (rate > 0) "+" else ""}$r kg/week fits a $goal. Keep calories where they are.", 30)
            }
        }

        // ---- Protein target sanity: ~1.8–2.2 g/kg ----
        val weight = data.checkIns.lastOrNull { it.weightKg != null }?.weightKg ?: p.profile.startWeightKg
        val ideal = (weight * 2.0).toInt()
        if (p.proteinTarget < weight * 1.6) {
            out += Insight("protein-target-${p.proteinTarget}", InsightKind.FOOD, "Protein target is low for your weight",
                "At ${trim1(weight)} kg, ~${ideal} g/day (2 g/kg) supports muscle gain.", 70,
                InsightAction.Apply(PlanSuggestion(area = "Nutrition", title = "Protein to $ideal g", detail = "2 g/kg", field = PlanFields.PROTEIN, value = "$ideal")),
                "Set $ideal g")
        }

        // ---- Today: food pace ----
        val proteinLeft = p.proteinTarget - log.protein()
        if (now.hour >= 15 && proteinLeft > 30) {
            out += Insight("protein-gap-$key", InsightKind.FOOD, "$proteinLeft g protein still to go",
                "Plan a protein-first dinner. Soya, paneer, chicken or eggs + a curd bowl closes it.", 85,
                InsightAction.OpenRecipes, "See recipes")
        }
        if (log.kcal() > p.kcalTarget * 1.1) {
            out += Insight("kcal-over-$key", InsightKind.FOOD, "Over today's calories",
                "${log.kcal() - p.kcalTarget} kcal above target. No stress — keep dinner light and protein-heavy, walk 20 min.", 60)
        }

        // ---- Water pace (8:00 → 22:00) ----
        val expected = (((now.toSecondOfDay() - 8 * 3600).coerceAtLeast(0)) / (14.0 * 3600) * p.waterGlasses).toInt().coerceAtMost(p.waterGlasses)
        if (expected - log.water >= 3) {
            out += Insight("water-$key-${log.water}", InsightKind.WATER, "Behind on water",
                "You'd usually be at $expected glasses by now; you're at ${log.water}. Have two glasses now.", 55)
        }

        // ---- Sleep: last 3 nights ----
        val nights = (1..3).mapNotNull { data.log(today.minusDays(it.toLong())).sleepH }
        if (nights.size >= 2 && nights.average() < p.sleepTargetH - 0.5) {
            out += Insight("sleep-$key", InsightKind.SLEEP, "Sleep debt is building",
                "Averaging ${trim1(nights.average())} h vs ${trim1(p.sleepTargetH)} h target. Recovery and skin both suffer — screens off 30 min earlier tonight.", 75)
        }

        // ---- Skin consistency: night routine ----
        val missedPm = (1..3).count { d -> val l = data.log(today.minusDays(d.toLong())); p.nightSkin.isNotEmpty() && !l.skinPm.containsAll(p.nightSkin.map { it.id }) }
        if (missedPm >= 2) {
            out += Insight("skin-pm-$key", InsightKind.SKIN, "Night routine slipped",
                "Missed on $missedPm of the last 3 nights. Night is when treatments work — keep it to 3 minutes if you must.", 50)
        }
        if (p.morningSkin.none { it.text.contains("SPF", true) || it.text.contains("sunscreen", true) }) {
            out += Insight("spf-missing", InsightKind.SKIN, "Add sunscreen to mornings",
                "SPF is the single best thing for even skin tone and acne marks in Indian sun.", 65,
                InsightAction.Apply(PlanSuggestion(area = "Skin", title = "Add sunscreen", detail = "Morning step", field = PlanFields.AM_STEP, value = "Sunscreen SPF 50")),
                "Add step")
        }

        // ---- Training: lifts stalled across the last 3 check-ins ----
        val recent = data.checkIns.sortedBy { it.date }.takeLast(3)
        if (recent.size == 3) {
            p.liftNames.forEachIndexed { i, n ->
                val v = recent.map { it.lifts.getOrNull(i) }
                if (v.all { it != null } && v.distinct().size == 1) {
                    out += Insight("stall-$i-${recent.last().date}", InsightKind.WORKOUT, "$n has stalled",
                        "Same ${trim1(v.first()!!)} kg for 3 check-ins. With dumbbells: add 1–2 reps per set first, slow the lowering to 3 s, then move up a pair.", 70)
                }
            }
        }
        val w = data.workoutFor(today)
        if (w != null && !log.workoutDone) {
            val last = (1..14).map { today.minusDays(it.toLong()) }.firstOrNull { d -> data.workoutFor(d)?.id == w.id && data.log(d).workoutDone }
            if (last != null) {
                out += Insight("overload-$key", InsightKind.WORKOUT, "Beat last ${w.name}",
                    "You finished every set last ${last.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}. Today add one rep per set or step up the dumbbells on your first exercise.", 65)
            }
        }

        // ---- Check-in & photos ----
        val lastCi = data.checkIns.maxByOrNull { it.date }?.let { LocalDate.parse(it.date) }
        if (lastCi == null || ChronoUnit.DAYS.between(lastCi, today) >= 7) {
            out += Insight("checkin-$key", InsightKind.BODY, "Weekly check-in is due",
                "Weigh in after waking, before food. Add waist and your three lifts.", 80, InsightAction.OpenCheckIn, "Check in")
        }
        val lastPhoto = data.photos.maxByOrNull { it.date }?.let { LocalDate.parse(it.date) }
        if (lastPhoto == null || ChronoUnit.DAYS.between(lastPhoto, today) >= 14) {
            out += Insight("photo-$key", InsightKind.BODY, "Time for progress photos",
                "Same light, same spot, front + side. Photos show changes the scale can't.", 45, InsightAction.OpenPhotos, "Add photos")
        }

        // ---- Money ----
        val month = YearMonth.from(today)
        val pace = p.monthlySaving * today.dayOfMonth / month.lengthOfMonth()
        val saved = data.savedIn(month)
        if (today.dayOfMonth >= 10 && saved < pace * 0.6) {
            out += Insight("save-$key", InsightKind.MONEY, "Savings behind this month",
                "${rupees(saved)} of ${rupees(p.monthlySaving)}. Move ${rupees(p.monthlySaving - saved)} on salary day so the fund stays on schedule.", 50)
        }
        if (p.monthlySpendBudget > 0) {
            val spent = data.expensesIn(month).sumOf { it.amount }
            if (today.dayOfMonth >= 10 && spent > p.monthlySpendBudget * today.dayOfMonth / month.lengthOfMonth() * 1.2) {
                out += Insight("spend-$key", InsightKind.MONEY, "Spending is running hot",
                    "${rupees(spent)} spent; on pace for ${rupees(spent / today.dayOfMonth * month.lengthOfMonth())} vs ${rupees(p.monthlySpendBudget)} budget.", 55)
            }
        }

        return out.filterNot { it.id in data.appliedInsights }.sortedByDescending { it.priority }
    }

    val tips = listOf(
        Tip(InsightKind.WORKOUT, "Progressive overload at home", "Can't go heavier? Add reps, add a set, slow the lowering to 3 s, or pause at the bottom. All count as progress."),
        Tip(InsightKind.WORKOUT, "Leave 1–2 reps in the tank", "Most sets should end with 1–2 reps left. Go to failure only on the last set of isolation moves."),
        Tip(InsightKind.WORKOUT, "Warm up the first lift", "Two light sets of 8 before your first working set prevent tweaks and make the working sets stronger."),
        Tip(InsightKind.WORKOUT, "Walk on rest days", "8–10k steps on Sundays speeds recovery and keeps fat loss moving without hurting muscle gain."),
        Tip(InsightKind.FOOD, "Protein in every meal", "25–40 g per meal, 4 times a day, beats one huge protein dinner for muscle building."),
        Tip(InsightKind.FOOD, "Cheapest protein", "Soya chunks: ~26 g protein per 50 g for under ₹10. Rinse well and cook in a masala."),
        Tip(InsightKind.FOOD, "Watch the oil, not the roti", "One extra tablespoon of oil is 120 kcal. Measure it — it's the easiest 200 kcal to cut."),
        Tip(InsightKind.FOOD, "Creatine works", "3–5 g creatine monohydrate daily is the best-studied supplement for strength. Timing doesn't matter."),
        Tip(InsightKind.FOOD, "Curd before bed", "A bowl of hung curd is slow protein that helps overnight recovery."),
        Tip(InsightKind.SKIN, "Sunscreen is the anti-ageing", "Reapply SPF if you're outside after 2 pm. Two finger-lengths for face and neck."),
        Tip(InsightKind.SKIN, "Don't stack actives", "Retinoid and salicylic on alternate nights. Using both every night usually means irritation."),
        Tip(InsightKind.SKIN, "Pillowcase rule", "Change your pillowcase twice a week — it's one of the easiest acne fixes."),
        Tip(InsightKind.SKIN, "Moisturiser even if oily", "A light gel moisturiser reduces rebound oiliness and helps actives work better."),
        Tip(InsightKind.WATER, "Front-load water", "Two glasses on waking and one before every meal gets you halfway by lunch."),
        Tip(InsightKind.WATER, "Pale yellow = good", "Urine colour is a simple hydration check. Train days need 2–3 more glasses."),
        Tip(InsightKind.SLEEP, "Same wake time", "A fixed wake-up time (even Sunday) improves sleep more than an early bedtime."),
        Tip(InsightKind.SLEEP, "Caffeine cut-off", "No tea or coffee after 3 pm. Caffeine's half-life is ~5 hours."),
        Tip(InsightKind.SLEEP, "Cool, dark room", "Fan on, phone face-down, room dark. Deep sleep is where growth hormone peaks."),
        Tip(InsightKind.MONEY, "Pay yourself first", "Automate ₹15,000 to a separate savings account on salary day; spend what's left."),
        Tip(InsightKind.MONEY, "Where to park the fund", "Keep the emergency fund liquid: a high-interest savings account or liquid fund, not equity."),
        Tip(InsightKind.MONEY, "48-hour rule", "For any non-essential purchase over ₹2,000, wait 48 hours. Most urges pass."),
        Tip(InsightKind.MINDSET, "Never miss twice", "Missing one day is normal. Missing two starts a new habit. Just do the minimum version today."),
        Tip(InsightKind.MINDSET, "Photos beat the scale", "Water and food swing weight ±1 kg daily. Judge progress over 3–4 weeks of check-ins and photos."),
        Tip(InsightKind.MINDSET, "Make it easy", "Lay out dumbbells and clothes the night before. Lower friction, higher consistency."),
    )

    fun tipOfDay(date: LocalDate = LocalDate.now()): Tip = tips[(date.toEpochDay() % tips.size).toInt()]
}
