package com.transform.tracker.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.AppViewModel
import com.transform.tracker.coach.MealSlot
import com.transform.tracker.coach.Recipe
import com.transform.tracker.coach.Recipes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.transform.tracker.data.*
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.theme.LocalAccents
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DateNav(date: LocalDate, onChange: (LocalDate) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(date.minusDays(1)) }) { Icon(Icons.Rounded.ChevronLeft, "Previous day") }
        AnimatedContent(date, label = "dn", transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }) { d ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 96.dp)) {
                Text(dayTitle(d), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(d.format(DateTimeFormatter.ofPattern("d MMM")), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = { onChange(date.plusDays(1)) }) { Icon(Icons.Rounded.ChevronRight, "Next day") }
    }
}

@Composable
fun ScreenTitle(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FuelScreen(vm: AppViewModel) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = open != null) { open = null }
    SharedTransitionLayout {
        AnimatedContent(open, label = "recipe", transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) }) { id ->
            val r = id?.let { Recipes.byId(it) }
            if (r == null) FuelList(vm, this@SharedTransitionLayout, this@AnimatedContent) { open = it.id }
            else RecipeDetail(vm, r, this@SharedTransitionLayout, this@AnimatedContent) { open = null }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)
@Composable
private fun FuelList(vm: AppViewModel, sts: SharedTransitionScope, avs: AnimatedVisibilityScope, onOpen: (Recipe) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val date by vm.date.collectAsStateWithLifecycle()
    val log = data.log(date)
    val a = LocalAccents.current
    val p = data.plan
    val kcal = log.kcal()
    val protein = log.protein()
    var showSheet by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val suggestions = remember(data, date) { Recipes.suggest(data, log, java.time.LocalTime.now()) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenTitle("Fuel") { DateNav(date, vm::selectDate) } }
        item {
            AppCard(Modifier.staggerIn(0)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        RingProgress(kcal / p.kcalTarget.toFloat(), a.food, size = 150.dp, stroke = 14.dp)
                        RingProgress(protein / p.proteinTarget.toFloat(), a.protein, size = 108.dp, stroke = 14.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedNumberText("$kcal", MaterialTheme.typography.titleLarge)
                            Text("kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        val left = p.kcalTarget - kcal
                        MacroLine("Calories", "$kcal / ${p.kcalTarget}", kcal / p.kcalTarget.toFloat(), a.food)
                        Spacer(Modifier.height(10.dp))
                        MacroLine("Protein", "$protein / ${p.proteinTarget} g", protein / p.proteinTarget.toFloat(), a.protein)
                        Spacer(Modifier.height(10.dp))
                        Text(if (left >= 0) "$left kcal · ${maxOf(0, p.proteinTarget - protein)} g protein left" else "${-left} kcal over today",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(14.dp))
                GradientButton("Log a meal", { showSheet = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
            }
        }
        item {
            Column(Modifier.staggerIn(1)) {
                SectionTitle("Suggested for you now")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(suggestions, key = { "s" + it.id }) { r ->
                        with(sts) {
                            RecipeCard(r, Modifier.width(220.dp).height(250.dp)
                                .sharedBounds(rememberSharedContentState("card-${r.id}"), avs, resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds),
                                onClick = { onOpen(r) })
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("Logged · ${log.meals.size} meal${if (log.meals.size == 1) "" else "s"}")
        }
        if (log.meals.isEmpty()) item { EmptyNote("Nothing logged for this day yet.") }
        items(log.meals, key = { it.id }) { m ->
            Box(Modifier.animateItem()) { MealRow(m, onDelete = { vm.removeMeal(date, m.id) }) }
        }
        item {
            SectionTitle("Recipe library")
            val slots = listOf("All") + MealSlot.entries.map { it.label }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(slots.size) { i ->
                    FilterChip(selected = filter == i, onClick = { filter = i }, label = { Text(slots[i]) })
                }
            }
        }
        val lib = Recipes.allowed(p.profile.diet).filter { filter == 0 || it.slot == MealSlot.entries[filter - 1] }
        items(lib.chunked(2), key = { row -> "lib-" + filter + row.joinToString { it.id } }) { row ->
            Row(Modifier.animateItem(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { r ->
                    with(sts) {
                        RecipeCard(r, Modifier.weight(1f).height(210.dp)
                            .sharedBounds(rememberSharedContentState("card-${r.id}"), avs, resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds),
                            compact = true, onClick = { onOpen(r) })
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (showSheet) AddMealSheet(vm, date) { showSheet = false }
}

fun recipeBrush(r: Recipe, alpha: Float = 1f) = Brush.linearGradient(listOf(
    Color.hsv(r.hue % 360f, 0.62f, 0.92f, alpha),
    Color.hsv((r.hue + 38f) % 360f, 0.70f, 0.55f, alpha),
))

fun slotIcon(s: MealSlot) = when (s) {
    MealSlot.BREAKFAST -> Icons.Rounded.FreeBreakfast
    MealSlot.LUNCH -> Icons.Rounded.LunchDining
    MealSlot.DINNER -> Icons.Rounded.DinnerDining
    MealSlot.SNACK -> Icons.Rounded.Cookie
}

@Composable
private fun RecipeCard(r: Recipe, modifier: Modifier, compact: Boolean = false, onClick: () -> Unit) {
    Box(modifier.clip(MaterialTheme.shapes.large).background(recipeBrush(r)).bounceClick(onClick)) {
        Icon(slotIcon(r.slot), null, tint = Color.White.copy(alpha = 0.22f),
            modifier = Modifier.size(if (compact) 96.dp else 130.dp).align(Alignment.TopEnd).offset(x = 18.dp, y = (-10).dp))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(r.slot.label.uppercase() + " · ${r.minutes} MIN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Text(r.name, style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 2)
            if (!compact) Text(r.tagline, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MacroPill("${r.protein} g")
                MacroPill("${r.kcal} kcal")
            }
        }
    }
}

@Composable
private fun MacroPill(t: String) {
    Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 9.dp, vertical = 4.dp)) {
        Text(t, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RecipeDetail(vm: AppViewModel, r: Recipe, sts: SharedTransitionScope, avs: AnimatedVisibilityScope, onBack: () -> Unit) {
    val date by vm.date.collectAsStateWithLifecycle()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val a = LocalAccents.current
    val done = remember { mutableStateListOf<Int>() }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            with(sts) {
                Box(Modifier.fillMaxWidth().height(260.dp)
                    .sharedBounds(rememberSharedContentState("card-${r.id}"), avs, resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds)
                    .clip(MaterialTheme.shapes.extraLarge).background(recipeBrush(r))) {
                    Icon(slotIcon(r.slot), null, tint = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(190.dp).align(Alignment.TopEnd).offset(x = 30.dp, y = (-20).dp))
                    Box(Modifier.padding(12.dp).size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.25f)).bounceClick(onBack)
                        .semantics { contentDescription = "Back" }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowBack, null, tint = Color.White)
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                        Text(r.slot.label.uppercase() + " · ${r.minutes} MIN · " + when (r.diet) { "veg" -> "VEG"; "egg" -> "EGG"; else -> "NON-VEG" },
                            style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                        Text(r.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(r.tagline, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.staggerIn(1)) {
                StatTile("Protein", "${r.protein} g", Modifier.weight(1f), color = a.protein)
                StatTile("Calories", "${r.kcal}", Modifier.weight(1f), color = a.food)
                StatTile("Carbs", "${r.carbs} g", Modifier.weight(1f))
                StatTile("Fat", "${r.fat} g", Modifier.weight(1f))
            }
        }
        item {
            AppCard(Modifier.staggerIn(2), title = "Ingredients", icon = Icons.Rounded.ShoppingBasket, accent = a.food) {
                r.ingredients.forEachIndexed { i, ing -> CheckRow(ing, i in done, a.food) { if (i in done) done.remove(i) else done.add(i) } }
            }
        }
        item {
            AppCard(Modifier.staggerIn(3), title = "Method", icon = Icons.Rounded.SoupKitchen, accent = a.workout) {
                r.steps.forEachIndexed { i, st ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(a.workout.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = a.workout)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(st, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            GradientButton("Log this meal", {
                vm.addMeal(date, r.name, r.kcal, r.protein)
                android.widget.Toast.makeText(ctx, "Logged ${r.name}", android.widget.Toast.LENGTH_SHORT).show()
                onBack()
            }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
        }
    }
}

@Composable
private fun MealRow(m: Meal, onDelete: () -> Unit) {
    val a = LocalAccents.current
    GlassPanel(shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.name, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${m.kcal} kcal", style = MaterialTheme.typography.labelMedium, color = a.food)
                    Text("${m.protein} g protein", style = MaterialTheme.typography.labelMedium, color = a.protein)
                    if (m.time.isNotBlank()) Text(m.time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Delete meal", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMealSheet(vm: AppViewModel, date: LocalDate, onDismiss: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var saveTemplate by remember { mutableStateOf(false) }
    var added by remember { mutableStateOf<String?>(null) }
    val a = LocalAccents.current

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()).imePadding()
        ) {
            Text("Log a meal", style = MaterialTheme.typography.titleLarge)
            Text("${dayTitle(date)} · ${date.format(DateTimeFormatter.ofPattern("d MMM"))}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedVisibility(added != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Pill("Added ${added ?: ""}", a.workout, Icons.Rounded.Check)
            }
            SectionTitle("Quick add")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                data.plan.mealTemplates.forEach { t ->
                    AssistChip(
                        onClick = { vm.addMeal(date, t.name, t.kcal, t.protein); added = t.name },
                        label = { Text("${t.name} · ${t.kcal} kcal · ${t.protein} g") },
                    )
                }
            }
            SectionTitle("Custom meal")
            TextFieldBox(name, { name = it }, "What did you eat?", Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(kcal, { kcal = it }, "Calories", Modifier.weight(1f), suffix = "kcal")
                NumberField(protein, { protein = it }, "Protein", Modifier.weight(1f), suffix = "g")
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { saveTemplate = !saveTemplate }) {
                Checkbox(saveTemplate, { saveTemplate = it })
                Text("Save to quick add", style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                    val k = kcal.toIntOrZero(); val pr = protein.toIntOrZero()
                    vm.addMeal(date, name.trim(), k, pr)
                    if (saveTemplate) vm.updatePlan { it.copy(mealTemplates = it.mealTemplates + MealTemplate(name = name.trim(), kcal = k, protein = pr)) }
                    onDismiss()
                },
                enabled = name.isNotBlank() && (kcal.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Add meal") }
        }
    }
}
