package com.transform.tracker

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.transform.tracker.data.*
import com.transform.tracker.ui.theme.TransformTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Renders the real UI on the JVM, drives it, and saves screenshots to /screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File(System.getProperty("user.dir")!!, "../screenshots").apply { mkdirs() }

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun seeded(vm: AppViewModel) {
        val today = LocalDate.now()
        vm.update { d0 ->
            val p = d0.plan
            val days = mutableMapOf<String, DayLog>()
            for (i in 1..40) {
                val d = today.minusDays(i.toLong())
                val good = i % 9 != 0
                days[d.toString()] = DayLog(
                    workoutDone = good,
                    meals = listOf(Meal(name = "Day", kcal = if (good) 2100 else 2500, protein = if (i % 4 == 0) 110 else 128)),
                    skinAm = p.morningSkin.map { it.id }.toSet(),
                    skinPm = if (i % 5 == 0) emptySet() else p.nightSkin.map { it.id }.toSet(),
                    water = if (i % 3 == 0) 9 else 12,
                    sleepH = if (i % 6 == 0) 6.5 else 7.5,
                )
            }
            val w = d0.workoutFor(today)
            val first = w?.exercises?.firstOrNull()
            days[today.toString()] = DayLog(
                sets = if (first != null) mapOf(first.id to 2) else emptyMap(),
                meals = listOf(
                    Meal(name = "Oats + milk + whey", kcal = 430, protein = 36, time = "08:10"),
                    Meal(name = "Chicken curry + rice", kcal = 650, protein = 42, time = "13:30"),
                ),
                skinAm = p.morningSkin.map { it.id }.toSet(),
                water = 7, sleepH = 7.5,
            )
            val weights = listOf(63.0, 63.2, 63.5, 63.4, 63.8, 64.1)
            val waists = listOf(78.0, 77.8, 77.9, 77.4, 77.1, 76.8)
            d0.copy(
                days = days,
                checkIns = weights.indices.map { i ->
                    CheckIn(date = today.minusWeeks((weights.size - i).toLong()).toString(), weightKg = weights[i], waistCm = waists[i],
                        lifts = listOf(18.0 + i, 16.0 + i * 1.5, 20.0 + i * 2))
                },
                savings = (1..3).map { Saving(date = today.minusMonths(it.toLong()).withDayOfMonth(2).toString(), amount = 15000.0, note = "Monthly SIP") } +
                    Saving(date = today.withDayOfMonth(1).toString(), amount = 9000.0, note = "Salary day"),
                expenses = listOf(
                    Expense(date = today.toString(), amount = 420.0, category = "Groceries", note = "Eggs, paneer"),
                    Expense(date = today.withDayOfMonth(1).toString(), amount = 12000.0, category = "Rent & bills"),
                    Expense(date = today.withDayOfMonth(1).toString(), amount = 850.0, category = "Eating out", note = "Biryani"),
                    Expense(date = today.withDayOfMonth(1).toString(), amount = 1299.0, category = "Health & fitness", note = "Whey"),
                ),
                plan = p.copy(monthlySpendBudget = 25000.0),
            )
        }
    }

    private fun launch(dark: Boolean): AppViewModel {
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        seeded(vm)
        rule.setContent { TransformTheme(dark) { AppRoot(vm) } }
        return vm
    }

    private fun tab(name: String) { rule.onNode(isSelectable() and hasText(name)).performClick(); rule.waitForIdle() }
    private fun scrollTo(m: SemanticsMatcher) { rule.onNode(hasScrollToIndexAction()).performScrollToNode(m); rule.waitForIdle() }

    private fun tour(prefix: String) {
        shot("${prefix}_1_today")
        tab("Meals")
        shot("${prefix}_3_meals")
        tab("Progress")
        shot("${prefix}_4_progress")
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(4)
        shot("${prefix}_5_progress_charts")
        tab("Money")
        shot("${prefix}_6_money")
        rule.onNodeWithText("Spending").performClick()
        shot("${prefix}_7_spending")
        tab("Plan")
        shot("${prefix}_8_plan")
    }

    @Test fun lightTour() { launch(false); tour("light") }

    @Test fun darkTour() { launch(true); tour("dark") }

    @Test fun tickingASetStartsRestTimer() {
        val vm = launch(true)
        val w = vm.data.value.workoutFor(LocalDate.now())
        if (w == null) return // Sunday: rest day
        val ex = w.exercises.first()
        rule.onNodeWithContentDescription("${ex.name} set 3").performClick()
        rule.mainClock.advanceTimeBy(600)
        assertNotNull(vm.timer.value)
        assertEquals(3, vm.data.value.log(LocalDate.now()).sets[ex.id])
        rule.onNodeWithText("Rest").assertExists()
        shot("dark_2_rest_timer")
        rule.onNodeWithContentDescription("Skip rest").performClick()
        assertNull(vm.timer.value)
    }

    @Test fun waterAndSkinAndMealLogging() {
        val vm = launch(false)
        val today = LocalDate.now()
        scrollTo(hasContentDescription("Glass 10")); rule.onNodeWithContentDescription("Glass 10").performClick()
        assertEquals(10, vm.data.value.log(today).water)
        val step = vm.data.value.plan.nightSkin.first()
        scrollTo(hasText(step.text)); rule.onNodeWithText(step.text).performClick()
        assertTrue(step.id in vm.data.value.log(today).skinPm)

        tab("Meals")
        rule.onNodeWithText("Log meal", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Soya chunks 50 g", substring = true).performClick()
        assertEquals(3, vm.data.value.log(today).meals.size)
        shot("light_9_add_meal_sheet")
    }

    @Test fun editingPlanPersists() {
        val vm = launch(false)
        tab("Plan")
        rule.onNodeWithText("Dark").performClick()
        assertEquals("dark", vm.data.value.theme)
        val row = hasText("Push A") and hasText("strength", substring = true)
        scrollTo(row); rule.onNode(row).performClick()
        rule.waitForIdle()
        scrollTo(hasText("Add exercise")); rule.onNodeWithText("Add exercise").performClick()
        assertEquals(7, vm.data.value.plan.workouts.first { it.id == "pushA" }.exercises.size)
        shot("light_10_workout_editor")
        vm.flush()
        val reloaded = Repository(ApplicationProvider.getApplicationContext()).load()
        assertEquals(7, reloaded.plan.workouts.first { it.id == "pushA" }.exercises.size)
        assertEquals("dark", reloaded.theme)
    }
}
