package com.transform.tracker

import com.transform.tracker.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LogicTest {
    private val today = LocalDate.of(2026, 12, 2) // Wednesday

    private fun fullDay(d: AppData, date: LocalDate): DayLog {
        val p = d.plan
        return DayLog(
            workoutDone = true,
            meals = listOf(Meal(name = "x", kcal = 2100, protein = 126)),
            skinAm = p.morningSkin.map { it.id }.toSet(),
            skinPm = p.nightSkin.map { it.id }.toSet(),
            water = p.waterGlasses,
            sleepH = 8.0,
        )
    }

    @Test fun rupeesUsesIndianGrouping() {
        assertEquals("₹4,50,000", rupees(450000.0))
        assertEquals("₹15,000", rupees(15000.0))
        assertEquals("₹999", rupees(999.0))
        assertEquals("₹1,23,45,678", rupees(12345678.0))
        assertEquals("₹4.5L", rupeesShort(450000.0))
    }

    @Test fun scheduleIsPplTwiceWithSundayOff() {
        val d = Defaults.data()
        assertEquals("Push A", d.workoutFor(LocalDate.of(2026, 11, 30))?.name) // Monday
        assertEquals("Legs B", d.workoutFor(LocalDate.of(2026, 12, 5))?.name) // Saturday
        assertNull(d.workoutFor(LocalDate.of(2026, 12, 6))) // Sunday
        assertEquals(2150, d.plan.kcalTarget)
        assertEquals(125, d.plan.proteinTarget)
    }

    @Test fun streakCountsBackAndToleratesUnfinishedToday() {
        var d = Defaults.data()
        val days = (1..5).associate { today.minusDays(it.toLong()).toString() to fullDay(d, today.minusDays(it.toLong())) }
        d = d.copy(days = days + (today.toString() to DayLog(water = 3)))
        assertEquals(5, d.currentStreak(today) { d.perfect(it) })
        assertEquals(5, d.bestStreak(today) { d.perfect(it) })
        // finishing today extends it
        d = d.copy(days = d.days + (today.toString() to fullDay(d, today)))
        assertEquals(6, d.currentStreak(today) { d.perfect(it) })
    }

    @Test fun restDayCountsAsWorkoutDone() {
        val d = Defaults.data().copy(days = mapOf("2026-12-06" to DayLog()))
        assertTrue(d.habitDone(Habit.WORKOUT, LocalDate.of(2026, 12, 6)))
        assertFalse(d.habitDone(Habit.WORKOUT, LocalDate.of(2026, 12, 5)))
    }

    @Test fun foodNeedsProteinAndCaloriesInRange() {
        val base = Defaults.data()
        fun food(k: Int, p: Int) = base.copy(days = mapOf(today.toString() to DayLog(meals = listOf(Meal(name = "m", kcal = k, protein = p)))))
            .habitDone(Habit.FOOD, today)
        assertTrue(food(2150, 125))
        assertFalse(food(2150, 100))
        assertFalse(food(2600, 130))
        assertFalse(food(1500, 130))
    }

    @Test fun emergencyFundEta() {
        val now = YearMonth.of(2026, 12)
        var d = Defaults.data()
        // nothing saved: 4.5L at 15k = 30 months; this month counts as the first
        assertEquals(now.plusMonths(29), d.fundEta(now))
        d = d.copy(savings = listOf(Saving(date = "2026-12-01", amount = 15000.0)))
        assertEquals(now.plusMonths(29), d.fundEta(now))
        assertEquals(15000.0, d.savedIn(now), 0.0)
        d = d.copy(plan = d.plan.copy(startingBalance = 435000.0))
        assertNull(d.fundEta(now))
    }

    @Test fun jsonRoundTrip() {
        val d = Defaults.data().copy(checkIns = listOf(CheckIn(date = "2026-12-01", weightKg = 63.0, lifts = listOf(20.0, null, 16.0))))
        val back = AppJson.decodeFromString(AppData.serializer(), AppJson.encodeToString(AppData.serializer(), d))
        assertEquals(d, back)
    }
}
