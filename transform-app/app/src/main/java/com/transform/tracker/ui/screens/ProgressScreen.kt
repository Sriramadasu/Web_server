package com.transform.tracker.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.AppViewModel
import com.transform.tracker.data.*
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.theme.LocalAccents
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

@Composable
fun ProgressScreen(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var sheetFor by remember { mutableStateOf<CheckIn?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var chart by rememberSaveableInt(0)
    var confirmDelete by remember { mutableStateOf<CheckIn?>(null) }
    val a = LocalAccents.current
    val checkIns = data.checkIns.sortedBy { it.date }
    val last = checkIns.lastOrNull()
    val prev = checkIns.getOrNull(checkIns.size - 2)
    val daysSince = last?.let { ChronoUnit.DAYS.between(LocalDate.parse(it.date), today) }
    val due = daysSince == null || daysSince >= 7

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("Progress") }
        item { StreakCard(data, today) }
        item { HeatmapCard(data, today) }
        item {
            AppCard(title = "Weekly check-in", icon = Icons.Rounded.EventAvailable, accent = MaterialTheme.colorScheme.primary,
                trailing = {
                    if (due) Pill("Due", a.streak) else Pill("in ${7 - (daysSince ?: 0)} d", MaterialTheme.colorScheme.primary)
                }) {
                if (last == null) {
                    EmptyNote("Log your first check-in to start tracking weight, waist and lifts.")
                } else {
                    Text("Last: " + LocalDate.parse(last.date).format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Weight", last.weightKg?.let { "${trim1(it)} kg" } ?: "—", Modifier.weight(1f),
                            sub = delta(last.weightKg, prev?.weightKg, "kg"))
                        StatTile("Waist", last.waistCm?.let { "${trim1(it)} cm" } ?: "—", Modifier.weight(1f),
                            sub = delta(last.waistCm, prev?.waistCm, "cm"))
                        val h = data.plan.profile.heightCm / 100.0
                        StatTile("BMI", last.weightKg?.let { trim1(it / (h * h)) } ?: "—", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        data.plan.liftNames.forEachIndexed { i, n ->
                            val v = last.lifts.getOrNull(i)
                            StatTile(n, v?.let { "${trim1(it)} kg" } ?: "—", Modifier.weight(1f),
                                sub = delta(v, prev?.lifts?.getOrNull(i), "kg"), color = a.workout)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { sheetFor = null; showSheet = true }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("New check-in")
                }
            }
        }
        item {
            AppCard(title = "Trends", icon = Icons.Rounded.ShowChart, accent = a.protein) {
                Segmented(listOf("Weight", "Waist", "Lifts"), chart, { chart = it })
                Spacer(Modifier.height(16.dp))
                AnimatedContent(chart, label = "chart", transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }) { c ->
                    fun pts(f: (CheckIn) -> Double?) = checkIns.mapNotNull { ci -> f(ci)?.let { LocalDate.parse(ci.date) to it } }
                    when (c) {
                        0 -> LineChart(listOf(Series("Weight (kg)", a.workout, pts { it.weightKg })))
                        1 -> LineChart(listOf(Series("Waist (cm)", a.skin, pts { it.waistCm })))
                        else -> {
                            val colors = listOf(a.food, a.protein, a.water)
                            LineChart(data.plan.liftNames.mapIndexed { i, n -> Series(n, colors[i % 3], pts { it.lifts.getOrNull(i) }) })
                        }
                    }
                }
            }
        }
        if (checkIns.isNotEmpty()) item { SectionTitle("History") }
        items(checkIns.reversed(), key = { it.id }) { ci ->
            Surface(
                shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.animateItem().fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { sheetFor = ci; showSheet = true }
            ) {
                Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(LocalDate.parse(ci.date).format(DateTimeFormatter.ofPattern("d MMM yyyy")), style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOfNotNull(
                                ci.weightKg?.let { "${trim1(it)} kg" }, ci.waistCm?.let { "${trim1(it)} cm waist" },
                            ).joinToString(" · ") + "\n" +
                                data.plan.liftNames.mapIndexedNotNull { i, n -> ci.lifts.getOrNull(i)?.let { "$n ${trim1(it)}" } }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { confirmDelete = ci }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }

    if (showSheet) CheckInSheet(data, sheetFor, last, onSave = { vm.saveCheckIn(it); showSheet = false }, onDismiss = { showSheet = false })
    confirmDelete?.let { ci ->
        ConfirmDialog("Delete this check-in?", onConfirm = { vm.deleteCheckIn(ci.id); confirmDelete = null }, onDismiss = { confirmDelete = null })
    }
}

@Composable
fun rememberSaveableInt(initial: Int) = androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(initial) }

private fun delta(now: Double?, before: Double?, unit: String): String? {
    if (now == null || before == null) return null
    val d = now - before
    if (kotlin.math.abs(d) < 0.05) return "no change"
    return (if (d > 0) "▲ " else "▼ ") + trim1(kotlin.math.abs(d)) + " $unit"
}

@Composable
fun ConfirmDialog(title: String, text: String? = null, confirm: String = "Delete", onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun StreakCard(data: AppData, today: LocalDate) {
    val a = LocalAccents.current
    val current = data.currentStreak(today) { data.perfect(it) }
    val best = data.bestStreak(today) { data.perfect(it) }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Perfect-day streak", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.Bottom) {
                    AnimatedNumberText("$current", MaterialTheme.typography.displaySmall, a.streak)
                    Spacer(Modifier.width(6.dp))
                    Text(if (current == 1) "day" else "days", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
                }
                Text("Best: $best days · all 5 habits done", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StreakBadge(current)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Habit.entries.forEach { h ->
                val cur = data.currentStreak(today) { data.habitDone(h, it) }
                val b = data.bestStreak(today) { data.habitDone(h, it) }
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.medium).background(h.color().copy(alpha = 0.12f)).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(h.icon(), h.label, tint = h.color(), modifier = Modifier.size(20.dp))
                    AnimatedNumberText("$cur", MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), h.color())
                    Text("best $b", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun HeatmapCard(data: AppData, today: LocalDate) {
    val weeks = 17
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((weeks - 1).toLong())
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AppCard(title = "Consistency", icon = Icons.Rounded.GridView, accent = primary) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 3.dp
            val cell = (maxWidth - gap * (weeks - 1)) / weeks
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (w in 0 until weeks) {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (d in 0..6) {
                            val day = start.plusDays((w * 7 + d).toLong())
                            val target = when {
                                day.isAfter(today) -> Color.Transparent
                                else -> { val s = data.score(day); if (s == 0) empty else primary.copy(alpha = 0.2f + 0.8f * s / 5f) }
                            }
                            val c by animateColorAsState(if (visible) target else Color.Transparent,
                                tween(500, delayMillis = w * 25), label = "hm")
                            Box(Modifier.size(cell).clip(RoundedCornerShape(3.dp)).background(c)
                                .then(if (day == today) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(3.dp)) else Modifier))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Last $weeks weeks · habits done per day", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            for (s in 0..5) {
                Spacer(Modifier.width(3.dp))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(if (s == 0) empty else primary.copy(alpha = 0.2f + 0.8f * s / 5f)))
            }
            Spacer(Modifier.width(3.dp))
            Text("5", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckInSheet(data: AppData, existing: CheckIn?, last: CheckIn?, onSave: (CheckIn) -> Unit, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val base = existing ?: last
    fun s(v: Double?) = v?.let { trim1(it) } ?: ""
    var date by remember { mutableStateOf(existing?.date?.let { LocalDate.parse(it) } ?: LocalDate.now()) }
    var weight by remember { mutableStateOf(s(base?.weightKg ?: if (existing == null && last == null) data.plan.profile.startWeightKg else null)) }
    var waist by remember { mutableStateOf(s(base?.waistCm)) }
    val lifts = remember { mutableStateListOf(*Array(3) { s(base?.lifts?.getOrNull(it)) }) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()).imePadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "New check-in" else "Edit check-in", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                DateNav(date) { if (!it.isAfter(LocalDate.now())) date = it }
            }
            if (existing == null && last != null)
                Text("Pre-filled from your last check-in — update what changed.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            SectionTitle("Body")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(weight, { weight = it }, "Weight", Modifier.weight(1f), suffix = "kg", decimal = true)
                NumberField(waist, { waist = it }, "Waist", Modifier.weight(1f), suffix = "cm", decimal = true)
            }
            SectionTitle("Lifts · top set weight")
            data.plan.liftNames.forEachIndexed { i, n ->
                NumberField(lifts[i], { lifts[i] = it }, n, Modifier.fillMaxWidth().padding(bottom = 8.dp), suffix = "kg", decimal = true)
            }
            Button(
                onClick = {
                    onSave(CheckIn(
                        id = existing?.id ?: newId(),
                        date = date.toString(),
                        weightKg = weight.toDoubleOrNull(),
                        waistCm = waist.toDoubleOrNull(),
                        lifts = lifts.map { it.toDoubleOrNull() },
                    ))
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save check-in") }
        }
    }
}
