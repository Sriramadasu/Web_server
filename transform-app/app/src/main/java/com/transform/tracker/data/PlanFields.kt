package com.transform.tracker.data

/** The plan fields a suggestion may change. Kept small and validated so nothing unexpected is ever written. */
object PlanFields {
    const val KCAL = "kcal_target"
    const val PROTEIN = "protein_target"
    const val WATER = "water_glasses"
    const val SLEEP = "sleep_hours"
    const val SAVING = "monthly_saving"
    const val GOAL = "goal"
    const val AM_STEP = "add_morning_skin_step"
    const val PM_STEP = "add_night_skin_step"

    val all = listOf(KCAL, PROTEIN, WATER, SLEEP, SAVING, GOAL, AM_STEP, PM_STEP)

    /** Returns the updated plan, or null if the field/value is not acceptable. */
    fun apply(plan: Plan, field: String?, value: String?): Plan? {
        if (field == null || value == null) return null
        val v = value.trim()
        return when (field) {
            KCAL -> v.toDoubleOrNull()?.toInt()?.takeIf { it in 1200..4500 }?.let { plan.copy(kcalTarget = it) }
            PROTEIN -> v.toDoubleOrNull()?.toInt()?.takeIf { it in 40..300 }?.let { plan.copy(proteinTarget = it) }
            WATER -> v.toDoubleOrNull()?.toInt()?.takeIf { it in 4..24 }?.let { plan.copy(waterGlasses = it) }
            SLEEP -> v.toDoubleOrNull()?.takeIf { it in 5.0..10.0 }?.let { plan.copy(sleepTargetH = it) }
            SAVING -> v.toDoubleOrNull()?.takeIf { it in 0.0..10_000_000.0 }?.let { plan.copy(monthlySaving = it) }
            GOAL -> v.takeIf { it in listOf("recomp", "lean_bulk", "cut") }?.let { plan.copy(profile = plan.profile.copy(goal = it)) }
            AM_STEP -> v.takeIf { it.isNotBlank() && it.length <= 80 }?.let { plan.copy(morningSkin = plan.morningSkin + CheckItem(text = it)) }
            PM_STEP -> v.takeIf { it.isNotBlank() && it.length <= 80 }?.let { plan.copy(nightSkin = plan.nightSkin + CheckItem(text = it)) }
            else -> null
        }
    }

    fun describe(field: String?, value: String?): String? = when (field) {
        KCAL -> "Calories → $value kcal"
        PROTEIN -> "Protein → $value g"
        WATER -> "Water → $value glasses"
        SLEEP -> "Sleep → $value h"
        SAVING -> "Saving → ${value?.toDoubleOrNull()?.let { rupees(it) } ?: value}/mo"
        GOAL -> "Goal → ${goalLabel(value ?: "")}"
        AM_STEP -> "Add AM step: $value"
        PM_STEP -> "Add PM step: $value"
        else -> null
    }
}

fun goalLabel(g: String) = when (g) {
    "lean_bulk" -> "Lean bulk"
    "cut" -> "Cut"
    else -> "Recomposition"
}
