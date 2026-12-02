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
        var result = -1
        android.view.PixelCopy.request(rule.activity.window, bmp, { result = it }, android.os.Handler(android.os.Looper.getMainLooper()))
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        check(result == android.view.PixelCopy.SUCCESS) { "PixelCopy failed: $result" }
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
                plan = p.copy(monthlySpendBudget = 25000.0, profile = p.profile.copy(name = "Prasanth")),
                onboarded = true,
            )
        }
    }

    private fun launch(dark: Boolean): AppViewModel {
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        seeded(vm)
        rule.setContent { TransformTheme(dark) { AppRoot(vm, showIntro = false, animateBackground = false) } }
        return vm
    }

    private fun tab(name: String) { rule.onNode(isSelectable() and hasText(name)).performClick(); rule.waitForIdle() }
    private val vertical = SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange) and hasScrollToIndexAction()
    private fun scrollTo(m: SemanticsMatcher) { rule.onAllNodes(vertical).onLast().performScrollToNode(m); rule.waitForIdle() }

    private fun tour(prefix: String) {
        shot("${prefix}_1_today")
        tab("Fuel")
        shot("${prefix}_3_fuel")
        tab("Coach")
        shot("${prefix}_3b_coach")
        tab("Progress")
        shot("${prefix}_4_progress")
        rule.onAllNodes(vertical).onLast().performScrollToIndex(4)
        shot("${prefix}_5_progress_charts")
        tab("Wallet")
        shot("${prefix}_6_wallet")
        rule.onNodeWithText("Spending").performClick()
        shot("${prefix}_7_spending")
        tab("Today")
        rule.onNodeWithContentDescription("Your plan and settings").performClick()
        shot("${prefix}_8_plan")
    }

    @Test fun lightTour() { launch(false); tour("light") }

    @Test fun darkTour() { launch(true); tour("dark") }

    @Test fun tickingASetStartsRestTimer() {
        val vm = launch(true)
        val w = vm.data.value.workoutFor(LocalDate.now())
        if (w == null) return // Sunday: rest day
        val ex = w.exercises.first()
        scrollTo(hasContentDescription("${ex.name} set 3"))
        rule.onNodeWithContentDescription("${ex.name} set 3").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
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

        tab("Fuel")
        rule.onNodeWithText("Log a meal").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Soya chunks 50 g", substring = true).performClick()
        assertEquals(3, vm.data.value.log(today).meals.size)
        shot("light_9_add_meal_sheet")
    }

    @Test fun introAndOnboarding() {
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        rule.setContent { TransformTheme(true) { AppRoot(vm, showIntro = true, animateBackground = false) } }
        rule.mainClock.advanceTimeBy(700)
        shot("dark_0_intro")
        rule.mainClock.advanceTimeBy(4000)
        rule.waitForIdle()
        rule.onNodeWithText("What should your coach call you?").performTextInput("Prasanth")
        shot("dark_0b_onboarding")
        rule.onNodeWithText("Continue").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Lean bulk").performClick()
        rule.onNodeWithText("Continue").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Eggetarian").performClick()
        rule.onNodeWithText("Start ascending").performClick()
        rule.waitForIdle()
        val p = vm.data.value.plan.profile
        assertEquals("Prasanth", p.name); assertEquals("lean_bulk", p.goal); assertEquals("egg", p.diet)
        assertTrue(vm.data.value.onboarded)
    }

    @Test fun recipeOpensAndLogs() {
        val vm = launch(false)
        tab("Fuel")
        val r = com.transform.tracker.coach.Recipes.all.first { it.name == "Soya chunk curry + rice" }
        scrollTo(hasText(r.name))
        rule.onAllNodesWithText(r.name)[0].performClick()
        rule.waitForIdle()
        shot("light_11_recipe_detail")
        scrollTo(hasText("Log this meal"))
        rule.onNodeWithText("Log this meal").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertTrue(vm.data.value.log(LocalDate.now()).meals.any { it.name == r.name })
    }

    @Test fun coachChatWithoutKeyShowsSetup() {
        launch(true)
        tab("Coach")
        shot("dark_12_coach_insights")
        rule.onNodeWithText("Ask AI").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Turn on your AI coach").assertExists()
        shot("dark_13_ai_setup")
    }

    @Test fun editingPlanPersists() {
        val vm = launch(false)
        rule.onNodeWithContentDescription("Your plan and settings").performClick()
        rule.waitForIdle()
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
