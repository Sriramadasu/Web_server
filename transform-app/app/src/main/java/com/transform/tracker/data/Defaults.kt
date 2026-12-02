package com.transform.tracker.data

/** The starting plan: home dumbbell Push / Pull / Legs, twice a week, Sunday off. Everything is editable. */
object Defaults {

    private fun ex(name: String, sets: Int, reps: String, rest: Int, note: String = "") =
        Exercise(name = name, sets = sets, reps = reps, restSec = rest, note = note)

    private val pushA = Workout(
        id = "pushA", name = "Push A", focus = "Chest · Shoulders · Triceps — strength",
        exercises = listOf(
            ex("DB Floor / Bench Press", 4, "6–8", 120, "Heaviest pair. 2 reps in reserve."),
            ex("Seated DB Shoulder Press", 3, "8–10", 90),
            ex("Incline DB Press", 3, "8–12", 90, "Use a bench or cushions to incline."),
            ex("DB Lateral Raise", 3, "12–15", 60, "Slow negatives."),
            ex("Overhead DB Triceps Extension", 3, "10–12", 60),
            ex("Push-ups", 2, "AMRAP", 60, "Stop 1 rep before failure."),
        ),
    )
    private val pullA = Workout(
        id = "pullA", name = "Pull A", focus = "Back · Rear delts · Biceps — strength",
        exercises = listOf(
            ex("One-arm DB Row", 4, "8–10 / arm", 90, "Brace on a bench or chair."),
            ex("DB Bent-over Row", 3, "8–10", 90),
            ex("DB Pullover", 3, "10–12", 75),
            ex("Rear Delt Fly", 3, "12–15", 60),
            ex("DB Biceps Curl", 3, "8–10", 60),
            ex("Hammer Curl", 2, "10–12", 60),
        ),
    )
    private val legsA = Workout(
        id = "legsA", name = "Legs A", focus = "Quads · Hamstrings · Glutes — strength",
        exercises = listOf(
            ex("Goblet Squat", 4, "8–10", 120, "Pause 1 s at the bottom."),
            ex("DB Romanian Deadlift", 4, "8–10", 120),
            ex("Bulgarian Split Squat", 3, "8–10 / leg", 90),
            ex("Standing Calf Raise", 4, "12–15", 60, "Hold a DB, full stretch."),
            ex("Plank", 3, "45 s", 45),
        ),
    )
    private val pushB = Workout(
        id = "pushB", name = "Push B", focus = "Chest · Shoulders · Triceps — volume",
        exercises = listOf(
            ex("Incline DB Press", 4, "10–12", 90),
            ex("Arnold Press", 3, "10–12", 75),
            ex("DB Fly", 3, "12–15", 60),
            ex("DB Lateral Raise", 4, "15–20", 45),
            ex("Close-grip DB Press", 3, "10–12", 75),
            ex("DB Triceps Kickback", 3, "12–15", 45),
        ),
    )
    private val pullB = Workout(
        id = "pullB", name = "Pull B", focus = "Back · Rear delts · Biceps — volume",
        exercises = listOf(
            ex("DB Bent-over Row", 4, "10–12", 75),
            ex("Chest-supported DB Row", 3, "12–15", 60),
            ex("Reverse Fly", 3, "15", 45),
            ex("DB Shrug", 3, "12–15", 60),
            ex("Incline DB Curl", 3, "10–12", 60),
            ex("Concentration Curl", 2, "12 / arm", 45),
        ),
    )
    private val legsB = Workout(
        id = "legsB", name = "Legs B", focus = "Legs · Glutes · Core — volume",
        exercises = listOf(
            ex("DB Reverse Lunge", 3, "10 / leg", 90),
            ex("Sumo DB Squat", 3, "12–15", 75),
            ex("Single-leg RDL", 3, "10 / leg", 75),
            ex("DB Step-up", 3, "10 / leg", 75),
            ex("DB Glute Bridge", 3, "12–15", 60),
            ex("Seated Calf Raise", 4, "15–20", 45),
            ex("Lying Leg Raise", 3, "12–15", 45),
        ),
    )

    fun plan() = Plan(
        workouts = listOf(pushA, pullA, legsA, pushB, pullB, legsB),
        schedule = listOf("pushA", "pullA", "legsA", "pushB", "pullB", "legsB", null),
        morningSkin = listOf(
            CheckItem(text = "Gentle face wash"),
            CheckItem(text = "Niacinamide / Vitamin C serum"),
            CheckItem(text = "Moisturiser"),
            CheckItem(text = "Sunscreen SPF 50"),
        ),
        nightSkin = listOf(
            CheckItem(text = "Cleanse (double if sunscreen)"),
            CheckItem(text = "Treatment (salicylic / retinoid)"),
            CheckItem(text = "Moisturiser"),
            CheckItem(text = "Lip balm"),
        ),
        mealTemplates = listOf(
            MealTemplate(name = "Oats + milk + whey", kcal = 430, protein = 36),
            MealTemplate(name = "4-egg omelette + 2 roti", kcal = 480, protein = 30),
            MealTemplate(name = "Chicken curry + rice", kcal = 650, protein = 42),
            MealTemplate(name = "Paneer bhurji + 2 roti", kcal = 560, protein = 28),
            MealTemplate(name = "Dal + rice + curd", kcal = 550, protein = 22),
            MealTemplate(name = "Soya chunks 50 g", kcal = 175, protein = 26),
            MealTemplate(name = "Whey scoop (water)", kcal = 120, protein = 24),
            MealTemplate(name = "Curd bowl 200 g", kcal = 130, protein = 8),
            MealTemplate(name = "Banana + peanut butter", kcal = 280, protein = 8),
            MealTemplate(name = "3 boiled eggs", kcal = 210, protein = 18),
        ),
        expenseCategories = listOf(
            "Groceries", "Eating out", "Transport", "Rent & bills", "Shopping",
            "Health & fitness", "Skincare", "Entertainment", "Other",
        ),
    )

    fun data() = AppData(plan = plan())
}
