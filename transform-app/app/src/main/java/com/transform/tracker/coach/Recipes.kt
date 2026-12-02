package com.transform.tracker.coach

import com.transform.tracker.data.*
import java.time.LocalTime
import kotlin.math.abs

enum class MealSlot(val label: String) { BREAKFAST("Breakfast"), LUNCH("Lunch"), DINNER("Dinner"), SNACK("Snack") }

data class Recipe(
    val id: String,
    val name: String,
    val slot: MealSlot,
    /** "veg", "egg" or "nonveg" */
    val diet: String,
    val kcal: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val minutes: Int,
    val ingredients: List<String>,
    val steps: List<String>,
    /** 0..360 hue used for the card's gradient */
    val hue: Float,
    val tagline: String,
)

/** High-protein, mostly Indian home recipes sized for a ~2,150 kcal / 125 g protein day. */
object Recipes {
    val all = listOf(
        Recipe("protein-oats", "Protein masala oats", MealSlot.BREAKFAST, "veg", 430, 36, 48, 10, 10,
            listOf("60 g rolled oats", "250 ml milk", "1 scoop whey (or 40 g soya granules)", "Onion, tomato, peas", "Cumin, turmeric, salt"),
            listOf("Temper cumin in 1 tsp oil, sauté onion, tomato and peas.", "Add oats and milk, simmer 4 min.", "Off the heat, stir in whey (or cook soya with the oats)."),
            165f, "36 g protein before 9 am"),
        Recipe("egg-bhurji-roti", "Egg bhurji + 2 rotis", MealSlot.BREAKFAST, "egg", 480, 30, 44, 18, 15,
            listOf("4 eggs (2 whole + 2 whites works too)", "2 whole-wheat rotis", "Onion, green chilli, tomato", "Coriander"),
            listOf("Sauté onion, chilli and tomato in 1 tsp oil.", "Scramble in the eggs on low heat.", "Finish with coriander; serve with rotis."),
            35f, "Classic, fast, 30 g protein"),
        Recipe("besan-chilla", "Paneer-stuffed besan chilla", MealSlot.BREAKFAST, "veg", 420, 28, 34, 16, 20,
            listOf("70 g besan", "60 g low-fat paneer", "Onion, capsicum, ajwain", "Mint chutney"),
            listOf("Whisk besan with water, ajwain and salt into a thin batter.", "Spread on a hot tawa, cook both sides.", "Fill with crumbled paneer and veggies; fold."),
            50f, "Veg breakfast that keeps you full"),
        Recipe("greek-curd-bowl", "Hung-curd berry bowl", MealSlot.SNACK, "veg", 280, 24, 30, 6, 5,
            listOf("250 g hung curd / Greek yogurt", "1/2 scoop whey (optional)", "Berries or banana", "10 g honey, 10 g seeds"),
            listOf("Whisk curd with whey.", "Top with fruit, honey and seeds."),
            330f, "Dessert-like, 24 g protein"),
        Recipe("soya-chunk-curry", "Soya chunk curry + rice", MealSlot.LUNCH, "veg", 560, 38, 70, 12, 25,
            listOf("50 g soya chunks", "120 g cooked rice", "Onion-tomato masala", "Curd for raita"),
            listOf("Boil soya chunks 5 min, squeeze dry.", "Cook in onion-tomato masala for 10 min.", "Serve with rice and a bowl of curd."),
            95f, "Cheapest protein in India"),
        Recipe("chicken-tikka-bowl", "Chicken tikka rice bowl", MealSlot.LUNCH, "nonveg", 620, 48, 62, 16, 30,
            listOf("180 g chicken breast", "Hung curd, tikka masala, lemon", "150 g cooked rice", "Cucumber, onion salad"),
            listOf("Marinate chicken in curd, masala and lemon (15 min+).", "Pan-sear or air-fry 12–14 min.", "Serve over rice with salad."),
            15f, "48 g protein, meal-prep friendly"),
        Recipe("rajma-chawal", "Rajma chawal + curd", MealSlot.LUNCH, "veg", 600, 26, 92, 10, 35,
            listOf("150 g cooked rajma", "150 g cooked rice", "150 g curd", "Onion-tomato gravy"),
            listOf("Simmer rajma in gravy 10 min.", "Serve with rice and curd on the side."),
            5f, "Comfort food, balanced macros"),
        Recipe("dal-paneer-thali", "Dal + paneer + roti thali", MealSlot.LUNCH, "veg", 640, 36, 66, 22, 30,
            listOf("1 bowl moong/masoor dal", "80 g paneer (tikka or bhurji)", "2 rotis", "Salad"),
            listOf("Cook dal with tadka.", "Grill paneer cubes with spices.", "Plate with rotis and salad."),
            40f, "Full thali, 36 g protein"),
        Recipe("fish-curry-rice", "Light fish curry + rice", MealSlot.DINNER, "nonveg", 540, 40, 55, 14, 30,
            listOf("180 g rohu/basa/seer fish", "Tomato-coconut-light gravy", "130 g cooked rice"),
            listOf("Rub fish with turmeric and salt.", "Simmer in the gravy 8–10 min.", "Serve with rice."),
            200f, "Lean protein + omega-3"),
        Recipe("egg-curry-roti", "Egg curry + 2 rotis", MealSlot.DINNER, "egg", 560, 30, 48, 24, 25,
            listOf("4 boiled eggs", "Onion-tomato gravy", "2 rotis"),
            listOf("Make gravy, add halved boiled eggs.", "Simmer 5 min; serve with rotis."),
            28f, "Budget dinner, 30 g protein"),
        Recipe("chicken-stir-fry", "Chicken & veg stir-fry", MealSlot.DINNER, "nonveg", 480, 45, 30, 18, 20,
            listOf("180 g chicken", "Capsicum, broccoli, onion", "Soy sauce, garlic, chilli", "1 roti or 80 g rice"),
            listOf("Stir-fry chicken on high heat 6 min.", "Add veg and sauces, 3 more minutes.", "Serve with roti or rice."),
            140f, "High protein, lighter on calories"),
        Recipe("paneer-bhurji-roti", "Paneer bhurji + 2 rotis", MealSlot.DINNER, "veg", 560, 30, 44, 26, 15,
            listOf("100 g low-fat paneer", "Onion, tomato, capsicum", "2 rotis"),
            listOf("Sauté veg, crumble in paneer and spices.", "Cook 4 min; serve with rotis."),
            55f, "15 minutes, 30 g protein"),
        Recipe("tofu-tikka", "Tofu tikka + salad", MealSlot.DINNER, "veg", 420, 32, 22, 20, 25,
            listOf("200 g firm tofu", "Hung curd + tikka masala", "Big salad, mint chutney"),
            listOf("Marinate tofu 15 min.", "Grill or air-fry 12 min.", "Serve with salad and chutney."),
            115f, "Light dinner, still 32 g protein"),
        Recipe("sprouts-chaat", "Moong sprouts chaat", MealSlot.SNACK, "veg", 220, 14, 32, 3, 10,
            listOf("150 g moong sprouts", "Onion, tomato, cucumber", "Lemon, chaat masala"),
            listOf("Steam sprouts 3 min.", "Toss with veg, lemon and chaat masala."),
            100f, "Crunchy, fibre-rich"),
        Recipe("boiled-eggs-fruit", "3 eggs + fruit", MealSlot.SNACK, "egg", 290, 19, 25, 15, 12,
            listOf("3 boiled eggs", "1 apple or banana", "Pepper, salt"),
            listOf("Boil eggs 9 min, cool, peel.", "Season and eat with the fruit."),
            45f, "Grab-and-go protein"),
        Recipe("whey-shake", "Banana whey shake", MealSlot.SNACK, "veg", 310, 30, 38, 4, 3,
            listOf("1 scoop whey", "250 ml toned milk or water", "1 banana", "Ice, cinnamon"),
            listOf("Blend everything 30 seconds."),
            280f, "Post-workout in 3 minutes"),
        Recipe("chana-salad", "Kala chana power salad", MealSlot.SNACK, "veg", 300, 16, 42, 7, 10,
            listOf("150 g boiled kala chana", "Onion, tomato, cucumber", "Lemon, chaat masala, coriander"),
            listOf("Toss everything together and season."),
            75f, "Fibre + plant protein"),
        Recipe("chicken-roll", "Whole-wheat chicken roll", MealSlot.LUNCH, "nonveg", 520, 42, 46, 16, 20,
            listOf("150 g chicken tikka", "1 large whole-wheat roti", "Onion, mint chutney, lettuce"),
            listOf("Cook or reheat chicken tikka.", "Wrap in roti with onion, chutney and lettuce."),
            20f, "Tiffin-friendly, 42 g protein"),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    fun allowed(diet: String) = all.filter {
        when (diet) {
            "veg" -> it.diet == "veg"
            "egg" -> it.diet != "nonveg"
            else -> true
        }
    }

    fun slotFor(time: LocalTime): MealSlot = when (time.hour) {
        in 4..10 -> MealSlot.BREAKFAST
        in 11..15 -> MealSlot.LUNCH
        in 16..18 -> MealSlot.SNACK
        else -> MealSlot.DINNER
    }

    /**
     * Ranks recipes for "what should I eat now": fits the calories left, closes the protein gap,
     * matches the time of day and respects the diet preference.
     */
    fun suggest(data: AppData, log: DayLog, time: LocalTime, limit: Int = 6): List<Recipe> {
        val p = data.plan
        val kcalLeft = (p.kcalTarget - log.kcal()).coerceAtLeast(0)
        val proteinLeft = (p.proteinTarget - log.protein()).coerceAtLeast(0)
        val slot = slotFor(time)
        val idealProtein = minOf(proteinLeft, 45).coerceAtLeast(15)
        return allowed(p.profile.diet).sortedByDescending { r ->
            var s = 0.0
            s += r.protein.toDouble() / r.kcal * 100 * 2           // protein density
            s -= abs(r.protein - idealProtein) * 0.25               // closes the gap without overshooting
            if (kcalLeft > 0 && r.kcal > kcalLeft + 120) s -= 12.0  // doesn't fit today's budget
            if (r.slot == slot) s += 6.0
            if (kcalLeft in 1..350 && r.slot == MealSlot.SNACK) s += 4.0
            s
        }.take(limit)
    }
}
