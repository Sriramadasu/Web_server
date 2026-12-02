package com.transform.tracker.data

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

enum class Habit(val label: String) {
    WORKOUT("Workout"), FOOD("Food"), SKIN("Skin"), WATER("Water"), SLEEP("Sleep")
}

fun AppData.log(date: LocalDate): DayLog = days[date.toString()] ?: DayLog()

/** The workout planned for a date (after any per-day swap), or null for rest. */
fun AppData.workoutFor(date: LocalDate): Workout? {
    val id = log(date).workoutOverride ?: plan.schedule.getOrNull(date.dayOfWeek.value - 1)
    if (id == null || id == REST) return null
    return plan.workouts.firstOrNull { it.id == id }
}

fun DayLog.kcal() = meals.sumOf { it.kcal }
fun DayLog.protein() = meals.sumOf { it.protein }

fun AppData.habitDone(h: Habit, date: LocalDate): Boolean {
    val l = log(date)
    return when (h) {
        Habit.WORKOUT -> workoutFor(date) == null || l.workoutDone
        Habit.FOOD -> l.meals.isNotEmpty() &&
            l.protein() >= plan.proteinTarget * 0.95 &&
            l.kcal() in (plan.kcalTarget * 0.85).toInt()..(plan.kcalTarget * 1.10).toInt()
        Habit.SKIN -> {
            val am = plan.morningSkin.map { it.id }
            val pm = plan.nightSkin.map { it.id }
            (am.isNotEmpty() || pm.isNotEmpty()) && l.skinAm.containsAll(am) && l.skinPm.containsAll(pm)
        }
        Habit.WATER -> l.water >= plan.waterGlasses
        Habit.SLEEP -> (l.sleepH ?: 0.0) >= plan.sleepTargetH
    }
}

/** Habits done on a date; 0 for days with nothing logged (keeps empty history blank). */
fun AppData.score(date: LocalDate) = if (days[date.toString()] == null) 0 else Habit.entries.count { habitDone(it, date) }
fun AppData.perfect(date: LocalDate) = Habit.entries.all { habitDone(it, date) }

private fun AppData.firstDay(today: LocalDate): LocalDate =
    days.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.minOrNull() ?: today

/** Days in a row ending today (or yesterday, if today isn't done yet). */
fun AppData.currentStreak(today: LocalDate, done: (LocalDate) -> Boolean): Int {
    if (days.isEmpty()) return 0
    val first = firstDay(today)
    var d = if (done(today)) today else today.minusDays(1)
    var n = 0
    while (!d.isBefore(first) && done(d)) { n++; d = d.minusDays(1) }
    return n
}

fun AppData.bestStreak(today: LocalDate, done: (LocalDate) -> Boolean): Int {
    if (days.isEmpty()) return 0
    var d = firstDay(today)
    var best = 0
    var run = 0
    while (!d.isAfter(today)) {
        if (done(d)) { run++; best = max(best, run) } else run = 0
        d = d.plusDays(1)
    }
    return best
}

// ---------- Money ----------

fun AppData.totalSaved() = plan.startingBalance + savings.sumOf { it.amount }

fun AppData.savedIn(month: YearMonth) =
    savings.filter { runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() == month }.sumOf { it.amount }

fun AppData.expensesIn(month: YearMonth) =
    expenses.filter { runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() == month }

/** Month in which the emergency fund goal is reached at the planned monthly saving. */
fun AppData.fundEta(now: YearMonth): YearMonth? {
    val remaining = plan.emergencyGoal - totalSaved()
    if (remaining <= 0) return null
    if (plan.monthlySaving <= 0) return null
    val thisMonthLeft = max(0.0, plan.monthlySaving - savedIn(now))
    val afterThisMonth = remaining - thisMonthLeft
    if (afterThisMonth <= 0) return now
    return now.plusMonths(ceil(afterThisMonth / plan.monthlySaving).toLong())
}

// ---------- Formatting ----------

/** ₹4,50,000 style grouping. */
fun rupees(v: Double): String {
    val n = v.roundToLong()
    val s = abs(n).toString()
    val grouped = if (s.length <= 3) s else {
        var rest = s.dropLast(3)
        val parts = ArrayList<String>()
        while (rest.length > 2) { parts.add(0, rest.takeLast(2)); rest = rest.dropLast(2) }
        if (rest.isNotEmpty()) parts.add(0, rest)
        parts.joinToString(",") + "," + s.takeLast(3)
    }
    return (if (n < 0) "-" else "") + "₹" + grouped
}

fun rupeesShort(v: Double): String = when {
    abs(v) >= 100000 -> "₹" + trim1(v / 100000) + "L"
    abs(v) >= 1000 -> "₹" + trim1(v / 1000) + "k"
    else -> rupees(v)
}

fun trim1(v: Double): String {
    val r = Math.round(v * 10) / 10.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}
