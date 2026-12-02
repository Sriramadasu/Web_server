package com.transform.tracker

import com.transform.tracker.coach.*
import com.transform.tracker.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class CoachTest {
    private val today = LocalDate.of(2026, 12, 2)

    private fun withWeights(vararg w: Double): AppData = Defaults.data().copy(
        checkIns = w.mapIndexed { i, kg -> CheckIn(date = today.minusWeeks((w.size - 1 - i).toLong()).toString(), weightKg = kg) },
    )

    @Test fun fastGainOnRecompSuggestsFewerCalories() {
        val d = withWeights(63.0, 63.6, 64.2)
        val i = CoachEngine.insights(d, today, LocalTime.NOON).first { it.kind == InsightKind.BODY && it.action is InsightAction.Apply }
        val s = (i.action as InsightAction.Apply).suggestion
        assertEquals(PlanFields.KCAL, s.field)
        assertEquals("2000", s.value)
    }

    @Test fun steadyWeightOnRecompIsOnTrack() {
        val d = withWeights(63.0, 63.1, 63.0)
        assertTrue(CoachEngine.insights(d, today, LocalTime.NOON).any { it.title == "Weight trend is on track" })
    }

    @Test fun eveningProteinGapPointsToRecipes() {
        val d = Defaults.data().copy(days = mapOf(today.toString() to DayLog(meals = listOf(Meal(name = "x", kcal = 900, protein = 40)))))
        val i = CoachEngine.insights(d, today, LocalTime.of(19, 0)).first { it.id.startsWith("protein-gap") }
        assertEquals(InsightAction.OpenRecipes, i.action)
    }

    @Test fun appliedInsightsDisappear() {
        val d = withWeights(63.0, 63.6, 64.2)
        val i = CoachEngine.insights(d, today, LocalTime.NOON).first()
        assertFalse(CoachEngine.insights(d.copy(appliedInsights = setOf(i.id)), today, LocalTime.NOON).any { it.id == i.id })
    }

    @Test fun planFieldsAreValidated() {
        val p = Defaults.plan()
        assertEquals(2000, PlanFields.apply(p, PlanFields.KCAL, "2000")!!.kcalTarget)
        assertNull(PlanFields.apply(p, PlanFields.KCAL, "800"))        // unsafe
        assertNull(PlanFields.apply(p, "delete_everything", "1"))       // unknown field
        assertEquals("lean_bulk", PlanFields.apply(p, PlanFields.GOAL, "lean_bulk")!!.profile.goal)
        assertEquals("Vitamin C", PlanFields.apply(p, PlanFields.AM_STEP, "Vitamin C")!!.morningSkin.last().text)
    }

    @Test fun recipeSuggestionsRespectDietAndBudget() {
        val veg = Defaults.data().let { it.copy(plan = it.plan.copy(profile = it.plan.profile.copy(diet = "veg"))) }
        val s = Recipes.suggest(veg, DayLog(meals = listOf(Meal(name = "x", kcal = 1800, protein = 90))), LocalTime.of(20, 0))
        assertTrue(s.all { it.diet == "veg" })
        assertTrue("first pick should fit ~350 kcal left", s.first().kcal <= 470)
    }
}
