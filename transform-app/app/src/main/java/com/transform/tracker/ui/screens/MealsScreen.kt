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

@Composable
fun MealsScreen(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val date by vm.date.collectAsStateWithLifecycle()
    val log = data.log(date)
    val a = LocalAccents.current
    val p = data.plan
    val kcal = log.kcal()
    val protein = log.protein()
    var showSheet by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ScreenTitle("Meals") { DateNav(date, vm::selectDate) } }
            item {
                AppCard {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        RingProgress(kcal / p.kcalTarget.toFloat(), a.food, size = 190.dp, stroke = 16.dp)
                        RingProgress(protein / p.proteinTarget.toFloat(), a.protein, size = 146.dp, stroke = 16.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedNumberText("$kcal", MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                            Text("of ${p.kcalTarget} kcal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val left = p.kcalTarget - kcal
                        StatTile(if (left >= 0) "kcal left" else "kcal over", "${kotlin.math.abs(left)}", Modifier.weight(1f), color = a.food)
                        StatTile("Protein", "${protein}g", Modifier.weight(1f), sub = "of ${p.proteinTarget} g", color = a.protein)
                        StatTile("Protein left", "${maxOf(0, p.proteinTarget - protein)}g", Modifier.weight(1f))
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
                AppCard(title = "Protein tip", icon = Icons.Rounded.Bolt, accent = a.protein) {
                    Text("Split ${p.proteinTarget} g across 4 meals — about ${p.proteinTarget / 4} g each. Eggs, chicken, paneer, soya chunks, curd and a whey scoop make it easy.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { showSheet = true },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Log meal") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    if (showSheet) AddMealSheet(vm, date) { showSheet = false }
}

@Composable
private fun MealRow(m: Meal, onDelete: () -> Unit) {
    val a = LocalAccents.current
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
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
