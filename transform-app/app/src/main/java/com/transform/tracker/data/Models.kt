package com.transform.tracker.data

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString().substring(0, 8)

const val REST = "rest"

@Serializable
data class Exercise(
    val id: String = newId(),
    val name: String,
    val sets: Int,
    val reps: String,
    val restSec: Int,
    val note: String = "",
)

@Serializable
data class Workout(
    val id: String = newId(),
    val name: String,
    val focus: String,
    val exercises: List<Exercise>,
)

@Serializable
data class CheckItem(val id: String = newId(), val text: String)

@Serializable
data class MealTemplate(val id: String = newId(), val name: String, val kcal: Int, val protein: Int)

@Serializable
data class Profile(
    val name: String = "",
    /** "recomp", "lean_bulk" or "cut" */
    val goal: String = "recomp",
    /** "veg", "egg" or "nonveg" */
    val diet: String = "nonveg",
    val age: Int = 25,
    val sex: String = "Male",
    val heightCm: Int = 169,
    val startWeightKg: Double = 63.0,
)

@Serializable
data class Plan(
    val profile: Profile = Profile(),
    val workouts: List<Workout> = emptyList(),
    /** Index 0 = Monday … 6 = Sunday. Workout id, or null for a rest day. */
    val schedule: List<String?> = List(7) { null },
    val kcalTarget: Int = 2150,
    val proteinTarget: Int = 125,
    val waterGlasses: Int = 12,
    val glassMl: Int = 250,
    val sleepTargetH: Double = 7.5,
    val morningSkin: List<CheckItem> = emptyList(),
    val nightSkin: List<CheckItem> = emptyList(),
    val mealTemplates: List<MealTemplate> = emptyList(),
    val liftNames: List<String> = listOf("DB Bench Press", "DB Row", "Goblet Squat"),
    val monthlySaving: Double = 15000.0,
    val emergencyGoal: Double = 450000.0,
    val startingBalance: Double = 0.0,
    val monthlySpendBudget: Double = 0.0,
    val expenseCategories: List<String> = emptyList(),
)

@Serializable
data class Meal(
    val id: String = newId(),
    val name: String,
    val kcal: Int,
    val protein: Int,
    val time: String = "",
)

@Serializable
data class DayLog(
    /** exercise id -> sets completed */
    val sets: Map<String, Int> = emptyMap(),
    /** null = follow schedule, REST = rest, otherwise a workout id */
    val workoutOverride: String? = null,
    val workoutDone: Boolean = false,
    val meals: List<Meal> = emptyList(),
    val skinAm: Set<String> = emptySet(),
    val skinPm: Set<String> = emptySet(),
    val water: Int = 0,
    val sleepH: Double? = null,
)

@Serializable
data class CheckIn(
    val id: String = newId(),
    val date: String,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val lifts: List<Double?> = listOf(null, null, null),
)

@Serializable
data class Saving(val id: String = newId(), val date: String, val amount: Double, val note: String = "")

@Serializable
data class Expense(
    val id: String = newId(),
    val date: String,
    val amount: Double,
    val category: String,
    val note: String = "",
)

@Serializable
data class PhotoEntry(
    val id: String = newId(),
    val date: String,
    /** "face" or "body" */
    val kind: String,
    val note: String = "",
)

/** A concrete, optionally one-tap-applicable change proposed by the coach (offline or AI). */
@Serializable
data class PlanSuggestion(
    val id: String = newId(),
    val area: String,
    val title: String,
    val detail: String,
    /** One of PlanFields, or null for advice only. */
    val field: String? = null,
    val value: String? = null,
    val applied: Boolean = false,
)

@Serializable
data class ChatMessage(
    val id: String = newId(),
    /** "user" or "assistant" */
    val role: String,
    val text: String,
    val ts: Long = System.currentTimeMillis(),
    val photoIds: List<String> = emptyList(),
    val suggestions: List<PlanSuggestion> = emptyList(),
    val error: Boolean = false,
)

@Serializable
data class AppData(
    val version: Int = 1,
    val plan: Plan = Plan(),
    val days: Map<String, DayLog> = emptyMap(),
    val checkIns: List<CheckIn> = emptyList(),
    val savings: List<Saving> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    /** "system", "light" or "dark" */
    val theme: String = "system",
    val photos: List<PhotoEntry> = emptyList(),
    val chat: List<ChatMessage> = emptyList(),
    val appliedInsights: Set<String> = emptySet(),
    val onboarded: Boolean = false,
    val aiModel: String = "claude-opus-5-5",
)
