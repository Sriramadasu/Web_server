package com.transform.tracker.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.AppViewModel
import com.transform.tracker.data.*
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.theme.LocalAccents
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PlanScreen(vm: AppViewModel, onClose: () -> Unit = {}) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val epoch by vm.epoch.collectAsStateWithLifecycle()
    BackHandler(enabled = editing != null) { editing = null }
    AnimatedContent(
        editing,
        transitionSpec = {
            if (targetState != null) (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
            else (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
        },
        label = "plan"
    ) { id ->
        key(epoch) {
            if (id == null) PlanList(vm, onEdit = { editing = it }, onClose = onClose)
            else WorkoutEditor(vm, id, onBack = { editing = null })
        }
    }
}

private fun num(v: Double) = trim1(v)

/** A numeric field that keeps its own text while typing and commits valid numbers. */
@Composable
private fun PlanNumber(label: String, initial: Double, modifier: Modifier = Modifier, suffix: String? = null, decimal: Boolean = false, onCommit: (Double) -> Unit) {
    var text by remember { mutableStateOf(num(initial)) }
    NumberField(text, { text = it; it.toDoubleOrNull()?.let(onCommit) }, label, modifier, suffix, decimal)
}

@Composable
private fun PlanText(label: String, initial: String, modifier: Modifier = Modifier, onCommit: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    TextFieldBox(text, { text = it; onCommit(it) }, label, modifier)
}

@Composable
private fun PlanList(vm: AppViewModel, onEdit: (String) -> Unit, onClose: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val p = data.plan
    val a = LocalAccents.current
    val ctx = LocalContext.current
    var pendingImport by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportJson().toByteArray()) } }.isSuccess
            Toast.makeText(ctx, if (ok) "Backup saved" else "Couldn't save backup", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenTitle("You & your plan") { GlassIconButton(Icons.Rounded.Close, "Close", onClose) }
            Text("Everything here is yours to edit. Changes save instantly.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            AppCard(title = "Appearance", icon = Icons.Rounded.Palette, accent = a.protein) {
                val opts = listOf("system", "light", "dark")
                Segmented(listOf("System", "Light", "Dark"), opts.indexOf(data.theme).coerceAtLeast(0), { vm.setTheme(opts[it]) })
            }
        }
        item {
            AppCard(title = "Profile", icon = Icons.Rounded.Person, accent = MaterialTheme.colorScheme.primary) {
                PlanText("Name", p.profile.name, Modifier.fillMaxWidth()) { v -> vm.updatePlan { it.copy(profile = it.profile.copy(name = v)) } }
                Spacer(Modifier.height(10.dp))
                Text("Goal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                val goals = listOf("recomp", "lean_bulk", "cut")
                Segmented(listOf("Recomp", "Lean bulk", "Cut"), goals.indexOf(p.profile.goal).coerceAtLeast(0), { i -> vm.updatePlan { it.copy(profile = it.profile.copy(goal = goals[i])) } })
                Spacer(Modifier.height(10.dp))
                Text("Diet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                val diets = listOf("veg", "egg", "nonveg")
                Segmented(listOf("Veg", "Egg", "Non-veg"), diets.indexOf(p.profile.diet).coerceAtLeast(0), { i -> vm.updatePlan { it.copy(profile = it.profile.copy(diet = diets[i])) } })
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanNumber("Age", p.profile.age.toDouble(), Modifier.weight(1f)) { v -> vm.updatePlan { it.copy(profile = it.profile.copy(age = v.toInt())) } }
                    PlanNumber("Height", p.profile.heightCm.toDouble(), Modifier.weight(1f), "cm") { v -> vm.updatePlan { it.copy(profile = it.profile.copy(heightCm = v.toInt())) } }
                    PlanNumber("Start", p.profile.startWeightKg, Modifier.weight(1f), "kg", true) { v -> vm.updatePlan { it.copy(profile = it.profile.copy(startWeightKg = v)) } }
                }
                val latest = data.checkIns.maxByOrNull { it.date }?.weightKg ?: p.profile.startWeightKg
                val h = p.profile.heightCm / 100.0
                Spacer(Modifier.height(8.dp))
                Text("${p.profile.sex} · current ${trim1(latest)} kg · BMI ${trim1(latest / (h * h))}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            AppCard(title = "Daily targets", icon = Icons.Rounded.Flag, accent = a.food) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanNumber("Calories", p.kcalTarget.toDouble(), Modifier.weight(1f), "kcal") { v -> if (v > 0) vm.updatePlan { it.copy(kcalTarget = v.toInt()) } }
                    PlanNumber("Protein", p.proteinTarget.toDouble(), Modifier.weight(1f), "g") { v -> if (v > 0) vm.updatePlan { it.copy(proteinTarget = v.toInt()) } }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanNumber("Glasses", p.waterGlasses.toDouble(), Modifier.weight(1f)) { v -> if (v > 0) vm.updatePlan { it.copy(waterGlasses = v.toInt()) } }
                    PlanNumber("Glass", p.glassMl.toDouble(), Modifier.weight(1f), "ml") { v -> if (v > 0) vm.updatePlan { it.copy(glassMl = v.toInt()) } }
                    PlanNumber("Sleep", p.sleepTargetH, Modifier.weight(1f), "h", true) { v -> if (v > 0) vm.updatePlan { it.copy(sleepTargetH = v) } }
                }
            }
        }
        item {
            AppCard(title = "Weekly schedule", icon = Icons.Rounded.CalendarMonth, accent = a.workout) {
                DayOfWeek.entries.forEachIndexed { i, dow ->
                    ScheduleRow(dow.getDisplayName(TextStyle.FULL, Locale.getDefault()), p.schedule.getOrNull(i), p.workouts) { id ->
                        vm.updatePlan { pl -> pl.copy(schedule = List(7) { j -> if (j == i) id else pl.schedule.getOrNull(j) }) }
                    }
                }
            }
        }
        item {
            AppCard(title = "Workouts", icon = Icons.Rounded.FitnessCenter, accent = a.workout) {
                p.workouts.forEach { w ->
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onEdit(w.id) }.padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(w.name, style = MaterialTheme.typography.titleSmall)
                            Text("${w.exercises.size} exercises · ${w.exercises.sumOf { it.sets }} sets · ${w.focus}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Icon(Icons.Rounded.ChevronRight, "Edit")
                    }
                }
                OutlinedButton(onClick = {
                    val w = Workout(name = "New workout", focus = "", exercises = emptyList())
                    vm.updatePlan { it.copy(workouts = it.workouts + w) }
                    onEdit(w.id)
                }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("New workout") }
            }
        }
        item {
            AppCard(title = "Skin care", icon = Icons.Rounded.Spa, accent = a.skin) {
                ChecklistEditor("Morning", Icons.Rounded.WbSunny, p.morningSkin) { l -> vm.updatePlan { it.copy(morningSkin = l) } }
                Spacer(Modifier.height(12.dp))
                ChecklistEditor("Night", Icons.Rounded.NightsStay, p.nightSkin) { l -> vm.updatePlan { it.copy(nightSkin = l) } }
            }
        }
        item {
            AppCard(title = "Quick-add meals", icon = Icons.Rounded.Restaurant, accent = a.food) {
                p.mealTemplates.forEach { t ->
                    key(t.id) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                            PlanText("Meal", t.name, Modifier.weight(1f)) { s -> vm.updatePlan { it.copy(mealTemplates = it.mealTemplates.map { m -> if (m.id == t.id) m.copy(name = s) else m }) } }
                            Spacer(Modifier.width(6.dp))
                            PlanNumber("kcal", t.kcal.toDouble(), Modifier.width(76.dp)) { v -> vm.updatePlan { it.copy(mealTemplates = it.mealTemplates.map { m -> if (m.id == t.id) m.copy(kcal = v.toInt()) else m }) } }
                            Spacer(Modifier.width(6.dp))
                            PlanNumber("g", t.protein.toDouble(), Modifier.width(60.dp)) { v -> vm.updatePlan { it.copy(mealTemplates = it.mealTemplates.map { m -> if (m.id == t.id) m.copy(protein = v.toInt()) else m }) } }
                            IconButton(onClick = { vm.updatePlan { it.copy(mealTemplates = it.mealTemplates.filterNot { m -> m.id == t.id }) } }) {
                                Icon(Icons.Rounded.Close, "Remove")
                            }
                        }
                    }
                }
                TextButton(onClick = { vm.updatePlan { it.copy(mealTemplates = it.mealTemplates + MealTemplate(name = "New meal", kcal = 300, protein = 20)) } }) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add quick meal")
                }
            }
        }
        item {
            AppCard(title = "Check-in lifts", icon = Icons.Rounded.ShowChart, accent = a.protein) {
                p.liftNames.forEachIndexed { i, n ->
                    PlanText("Lift ${i + 1}", n, Modifier.fillMaxWidth().padding(bottom = 6.dp)) { s ->
                        vm.updatePlan { it.copy(liftNames = it.liftNames.mapIndexed { j, x -> if (j == i) s else x }) }
                    }
                }
            }
        }
        item {
            AppCard(title = "Money", icon = Icons.Rounded.Savings, accent = a.money) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanNumber("Save / month", p.monthlySaving, Modifier.weight(1f), "₹") { v -> vm.updatePlan { it.copy(monthlySaving = v) } }
                    PlanNumber("Fund goal", p.emergencyGoal, Modifier.weight(1f), "₹") { v -> vm.updatePlan { it.copy(emergencyGoal = v) } }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanNumber("Already saved", p.startingBalance, Modifier.weight(1f), "₹") { v -> vm.updatePlan { it.copy(startingBalance = v) } }
                    PlanNumber("Spend budget", p.monthlySpendBudget, Modifier.weight(1f), "₹") { v -> vm.updatePlan { it.copy(monthlySpendBudget = v) } }
                }
                Text("Spend budget 0 = no budget bar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(12.dp))
                CategoryEditor(p.expenseCategories) { l -> vm.updatePlan { it.copy(expenseCategories = l) } }
            }
        }
        item {
            val key by vm.apiKey.collectAsStateWithLifecycle()
            var confirmClear by remember { mutableStateOf(false) }
            AppCard(title = "AI coach", icon = Icons.Rounded.AutoAwesome, accent = a.aurora[2]) {
                Text(if (key.isBlank()) "Off. Add your Anthropic API key in Coach → Ask AI." else "On · key ending …${key.takeLast(4)}",
                    style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text("Model", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                val models = listOf("claude-opus-5-5", "claude-sonnet-5-5")
                Segmented(listOf("Opus 5.5 · best", "Sonnet 5.5 · cheaper"), models.indexOf(data.aiModel).coerceAtLeast(0), { vm.setAiModel(models[it]) })
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmClear = true }, Modifier.weight(1f), enabled = data.chat.isNotEmpty()) { Text("Clear chat") }
                    OutlinedButton(onClick = { vm.setApiKey("") }, Modifier.weight(1f), enabled = key.isNotBlank()) { Text("Remove key") }
                }
            }
            if (confirmClear) ConfirmDialog("Clear the coach conversation?", confirm = "Clear", onConfirm = { vm.clearChat(); confirmClear = false }, onDismiss = { confirmClear = false })
        }
        item {
            AppCard(title = "Your data", icon = Icons.Rounded.Lock, accent = MaterialTheme.colorScheme.onSurfaceVariant) {
                Text("Everything is stored only on this phone and excluded from cloud backup. The app only goes online when you message the AI coach. Export a backup file before you switch phones (your API key and photos are not included).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { exportLauncher.launch("transform-backup-${LocalDate.now()}.json") }, Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Upload, null); Spacer(Modifier.width(6.dp)); Text("Export")
                    }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(6.dp)); Text("Import")
                    }
                }
            }
        }
    }

    pendingImport?.let { text ->
        ConfirmDialog(
            "Replace all data?",
            text = "Importing this backup replaces everything currently in the app.",
            confirm = "Import",
            onConfirm = {
                val ok = vm.importJson(text)
                Toast.makeText(ctx, if (ok) "Backup restored" else "That file isn't a valid backup", Toast.LENGTH_SHORT).show()
                pendingImport = null
            },
            onDismiss = { pendingImport = null },
        )
    }
}

@Composable
private fun ScheduleRow(day: String, current: String?, workouts: List<Workout>, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val name = workouts.firstOrNull { it.id == current }?.name ?: "Rest"
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(day, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box {
            FilterChip(selected = current != null, onClick = { open = true }, label = { Text(name) },
                trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) })
            DropdownMenu(open, { open = false }) {
                workouts.forEach { w -> DropdownMenuItem(text = { Text(w.name) }, onClick = { onPick(w.id); open = false }) }
                DropdownMenuItem(text = { Text("Rest") }, onClick = { onPick(null); open = false })
            }
        }
    }
}

@Composable
private fun ChecklistEditor(title: String, icon: ImageVector, items: List<CheckItem>, onChange: (List<CheckItem>) -> Unit) {
    var newText by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(6.dp))
    items.forEachIndexed { i, item ->
        key(item.id) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                PlanText("Step ${i + 1}", item.text, Modifier.weight(1f)) { s -> onChange(items.map { if (it.id == item.id) it.copy(text = s) else it }) }
                IconButton(onClick = { onChange(items.move(i, -1)) }, enabled = i > 0) { Icon(Icons.Rounded.KeyboardArrowUp, "Move up") }
                IconButton(onClick = { onChange(items.filterNot { it.id == item.id }) }) { Icon(Icons.Rounded.Close, "Remove") }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextFieldBox(newText, { newText = it }, "Add a step", Modifier.weight(1f))
        IconButton(onClick = { if (newText.isNotBlank()) { onChange(items + CheckItem(text = newText.trim())); newText = "" } }) {
            Icon(Icons.Rounded.AddCircle, "Add", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditor(cats: List<String>, onChange: (List<String>) -> Unit) {
    var newCat by remember { mutableStateOf("") }
    Text("Spending categories", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        cats.forEach { c ->
            InputChip(selected = false, onClick = { onChange(cats - c) }, label = { Text(c) },
                trailingIcon = { Icon(Icons.Rounded.Close, "Remove $c", Modifier.size(16.dp)) })
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextFieldBox(newCat, { newCat = it }, "New category", Modifier.weight(1f))
        IconButton(onClick = { if (newCat.isNotBlank() && newCat.trim() !in cats) { onChange(cats + newCat.trim()); newCat = "" } }) {
            Icon(Icons.Rounded.AddCircle, "Add", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun <T> List<T>.move(i: Int, by: Int): List<T> {
    val j = i + by
    if (j !in indices) return this
    return toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }
}

@Composable
private fun WorkoutEditor(vm: AppViewModel, id: String, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val w = data.plan.workouts.firstOrNull { it.id == id }
    var confirmDelete by remember { mutableStateOf(false) }
    val a = LocalAccents.current
    if (w == null) { LaunchedEffect(Unit) { onBack() }; return }

    fun edit(f: (Workout) -> Workout) = vm.updatePlan { p -> p.copy(workouts = p.workouts.map { if (it.id == id) f(it) else it }) }
    fun editEx(exId: String, f: (Exercise) -> Exercise) = edit { wk -> wk.copy(exercises = wk.exercises.map { if (it.id == exId) f(it) else it }) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") }
                Text("Edit workout", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.DeleteOutline, "Delete workout") }
            }
        }
        item {
            AppCard {
                PlanText("Name", w.name, Modifier.fillMaxWidth()) { s -> edit { it.copy(name = s) } }
                Spacer(Modifier.height(8.dp))
                PlanText("Focus", w.focus, Modifier.fillMaxWidth()) { s -> edit { it.copy(focus = s) } }
            }
        }
        item { SectionTitle("${w.exercises.size} exercises · ${w.exercises.sumOf { it.sets }} sets") }
        items(w.exercises, key = { it.id }) { ex ->
            val i = w.exercises.indexOf(ex)
            Box(Modifier.animateItem()) {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlanText("Exercise", ex.name, Modifier.weight(1f)) { s -> editEx(ex.id) { it.copy(name = s) } }
                        Column {
                            IconButton(onClick = { edit { it.copy(exercises = it.exercises.move(i, -1)) } }, enabled = i > 0, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.KeyboardArrowUp, "Move up")
                            }
                            IconButton(onClick = { edit { it.copy(exercises = it.exercises.move(i, 1)) } }, enabled = i < w.exercises.size - 1, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.KeyboardArrowDown, "Move down")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sets", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Stepper(onMinus = { editEx(ex.id) { it.copy(sets = (it.sets - 1).coerceAtLeast(1)) } },
                            onPlus = { editEx(ex.id) { it.copy(sets = (it.sets + 1).coerceAtMost(10)) } }) {
                            AnimatedNumberText("${ex.sets}", MaterialTheme.typography.titleLarge, a.workout)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Rest", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Stepper(onMinus = { editEx(ex.id) { it.copy(restSec = (it.restSec - 15).coerceAtLeast(0)) } },
                            onPlus = { editEx(ex.id) { it.copy(restSec = (it.restSec + 15).coerceAtMost(600)) } }) {
                            AnimatedNumberText("${ex.restSec}s", MaterialTheme.typography.titleLarge, a.workout)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanText("Reps", ex.reps, Modifier.weight(1f)) { s -> editEx(ex.id) { it.copy(reps = s) } }
                        PlanText("Note", ex.note, Modifier.weight(2f)) { s -> editEx(ex.id) { it.copy(note = s) } }
                    }
                    TextButton(onClick = { edit { it.copy(exercises = it.exercises.filterNot { e -> e.id == ex.id }) } },
                        colors = ButtonDefaults.textButtonColors(contentColor = a.danger)) {
                        Icon(Icons.Rounded.DeleteOutline, null); Spacer(Modifier.width(4.dp)); Text("Remove exercise")
                    }
                }
            }
        }
        item {
            Button(onClick = { edit { it.copy(exercises = it.exercises + Exercise(name = "New exercise", sets = 3, reps = "10–12", restSec = 60)) } },
                Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add exercise")
            }
        }
    }

    if (confirmDelete) ConfirmDialog(
        "Delete ${w.name}?", text = "Days scheduled for it become rest days.",
        onConfirm = {
            confirmDelete = false
            vm.updatePlan { p -> p.copy(workouts = p.workouts.filterNot { it.id == id }, schedule = p.schedule.map { if (it == id) null else it }) }
            onBack()
        },
        onDismiss = { confirmDelete = false },
    )
}
