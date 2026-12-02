package com.transform.tracker.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.transform.tracker.AppViewModel
import com.transform.tracker.Nav
import com.transform.tracker.Tab
import com.transform.tracker.coach.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import com.transform.tracker.RestTimer
import com.transform.tracker.data.*
import com.transform.tracker.ui.components.*
import com.transform.tracker.ui.theme.LocalAccents
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

fun Habit.icon(): ImageVector = when (this) {
    Habit.WORKOUT -> Icons.Rounded.FitnessCenter
    Habit.FOOD -> Icons.Rounded.Restaurant
    Habit.SKIN -> Icons.Rounded.Spa
    Habit.WATER -> Icons.Rounded.WaterDrop
    Habit.SLEEP -> Icons.Rounded.Bedtime
}

@Composable
fun Habit.color(): Color {
    val a = LocalAccents.current
    return when (this) {
        Habit.WORKOUT -> a.workout
        Habit.FOOD -> a.food
        Habit.SKIN -> a.skin
        Habit.WATER -> a.water
        Habit.SLEEP -> a.sleep
    }
}

fun dayTitle(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    today.plusDays(1) -> "Tomorrow"
    else -> date.format(DateTimeFormatter.ofPattern("EEEE"))
}

@Composable
fun TodayScreen(vm: AppViewModel, nav: Nav) {
    val data by vm.data.collectAsStateWithLifecycle()
    val date by vm.date.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val log = data.log(date)
    val workout = data.workoutFor(date)
    var showMeal by remember { mutableStateOf(false) }
    val insights = remember(data, date) { if (date == today) CoachEngine.insights(data, today).take(4) else emptyList() }
    val ctx = androidx.compose.ui.platform.LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Header(data, date, today, nav.openPlan) }
        item { Box(Modifier.staggerIn(0)) { WeekStrip(data, date, today, vm::selectDate) } }
        item { Box(Modifier.staggerIn(1)) { HeroCard(data, date, today, insights.firstOrNull()) } }
        if (insights.isNotEmpty()) item {
            Box(Modifier.staggerIn(2)) {
                InsightCarousel(insights,
                    onAction = { i ->
                        when (val act = i.action) {
                            is InsightAction.Apply -> {
                                val ok = vm.applyInsight(i)
                                android.widget.Toast.makeText(ctx, if (ok) "Plan updated: ${act.suggestion.title}" else "Couldn't apply that", android.widget.Toast.LENGTH_SHORT).show()
                            }
                            InsightAction.OpenRecipes -> nav.go(Tab.FUEL)
                            InsightAction.OpenCheckIn -> nav.go(Tab.PROGRESS)
                            InsightAction.OpenPhotos -> nav.openCoachSection(2)
                            null -> {}
                        }
                    },
                    onSeeAll = { nav.openCoachSection(0) })
            }
        }
        item { Box(Modifier.staggerIn(3)) { WorkoutCard(vm, data, date, workout, log) } }
        item { Box(Modifier.staggerIn(4)) { NutritionCard(data, log, onLog = { showMeal = true }, onOpenMeals = { nav.go(Tab.FUEL) }) } }
        item { Box(Modifier.staggerIn(5)) { SkinCard(vm, data, date, log) } }
        item { Box(Modifier.staggerIn(6)) { WaterCard(vm, data, date, log) } }
        item { Box(Modifier.staggerIn(7)) { SleepCard(vm, data, date, log) } }
        item { TipCard(CoachEngine.tipOfDay(date)) }
    }
    if (showMeal) AddMealSheet(vm, date) { showMeal = false }
}

fun greeting(t: java.time.LocalTime = java.time.LocalTime.now()) = when (t.hour) {
    in 4..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
private fun Header(data: AppData, date: LocalDate, today: LocalDate, onProfile: () -> Unit) {
    val name = data.plan.profile.name.trim()
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(greeting() + if (name.isNotEmpty()) ", $name" else "", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedContent(date, label = "date", transitionSpec = { (slideInVertically { it / 2 } + fadeIn(tween(220))) togetherWith fadeOut(tween(150)) }) { d ->
                Text(if (d == today) "Today" else d.format(DateTimeFormatter.ofPattern("EEE, d MMM")), style = MaterialTheme.typography.displaySmall)
            }
        }
        val a = LocalAccents.current
        Box(
            Modifier.size(48.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(a.aurora[0], a.aurora[2])))
                .bounceClick(onProfile)
                .semantics { contentDescription = "Your plan and settings" },
            contentAlignment = Alignment.Center
        ) {
            if (name.isNotEmpty()) Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = Color.White)
            else Icon(Icons.Rounded.Person, null, tint = Color.White)
        }
    }
}

/** Segmented ring: one arc per habit, lit in that habit's colour when done. */
@Composable
private fun HabitRing(data: AppData, date: LocalDate, size: androidx.compose.ui.unit.Dp) {
    val habits = Habit.entries
    val colors = habits.map { it.color() }
    val track = com.transform.tracker.ui.theme.LocalGlass.current.tile.copy(alpha = 0.14f)
    val done = habits.map { data.habitDone(it, date) }
    val anims = done.map { animateFloatAsState(if (it) 1f else 0f, tween(700, easing = FastOutSlowInEasing), label = "seg").value }
    Canvas(Modifier.size(size)) {
        val sw = 13.dp.toPx()
        val gap = 9f
        val sweep = 360f / habits.size
        val tl = androidx.compose.ui.geometry.Offset(sw, sw)
        val sz = androidx.compose.ui.geometry.Size(this.size.width - sw * 2, this.size.height - sw * 2)
        habits.indices.forEach { i ->
            val start = -90f + i * sweep + gap / 2
            drawArc(track, start, sweep - gap, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            if (anims[i] > 0f) {
                drawArc(colors[i].copy(alpha = 0.25f * anims[i]), start, (sweep - gap) * anims[i], false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw * 2f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawArc(colors[i], start, (sweep - gap) * anims[i], false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun HeroCard(data: AppData, date: LocalDate, today: LocalDate, top: Insight?) {
    val score = Habit.entries.count { data.habitDone(it, date) }
    val streak = data.currentStreak(today) { data.perfect(it) }
    GlassPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    HabitRing(data, date, 132.dp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedNumberText("$score/5", MaterialTheme.typography.headlineMedium)
                        Text("habits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    StreakBadge(streak)
                    Spacer(Modifier.height(10.dp))
                    Text(nextAction(data, date),                         style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            HabitRow(data, date)
        }
    }
}

/** The single most useful next step for the day. */
private fun nextAction(data: AppData, date: LocalDate): String {
    val l = data.log(date)
    val p = data.plan
    val w = data.workoutFor(date)
    if (Habit.entries.all { data.habitDone(it, date) }) return "Perfect day. This is how transformations are built."
    if (w != null && !l.workoutDone) {
        val left = w.exercises.sumOf { maxOf(0, it.sets - (l.sets[it.id] ?: 0)) }
        return "Next: ${w.name} — $left sets to go"
    }
    val proteinLeft = p.proteinTarget - l.protein()
    if (proteinLeft > 0) return "Next: $proteinLeft g protein to go"
    if (l.water < p.waterGlasses) return "Next: ${p.waterGlasses - l.water} more glasses of water"
    if (!data.habitDone(Habit.SKIN, date)) return "Next: skin care routine"
    return "Next: get ${trim1(p.sleepTargetH)} h of sleep tonight"
}

@Composable
private fun InsightCarousel(items: List<Insight>, onAction: (Insight) -> Unit, onSeeAll: () -> Unit) {
    Column {
        SectionTitle("Coach for today") { TextButton(onClick = onSeeAll) { Text("See all") } }
        val state = androidx.compose.foundation.lazy.rememberLazyListState()
        androidx.compose.foundation.lazy.LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(state),
        ) {
            items(items.size) { i -> InsightCard(items[i], Modifier.width(290.dp), onAction) }
        }
    }
}

@Composable
fun InsightCard(i: Insight, modifier: Modifier = Modifier, onAction: (Insight) -> Unit, onDismiss: (() -> Unit)? = null) {
    val c = i.kind.color()
    GlassPanel(modifier, tint = c) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(c.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(i.kind.icon(), null, tint = c, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(i.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 2)
                if (onDismiss != null) IconButton(onClick = onDismiss, Modifier.size(28.dp)) { Icon(Icons.Rounded.Close, "Dismiss", Modifier.size(16.dp)) }
            }
            Spacer(Modifier.height(8.dp))
            Text(i.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4)
            if (i.actionLabel != null) {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.clip(CircleShape).background(c.copy(alpha = 0.18f)).bounceClick { onAction(i) }.padding(horizontal = 14.dp, vertical = 8.dp)
                ) { Text(i.actionLabel, style = MaterialTheme.typography.labelLarge, color = c) }
            }
        }
    }
}

@Composable
fun TipCard(t: Tip) {
    val c = t.kind.color()
    GlassPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Icon(Icons.Rounded.Lightbulb, null, tint = c)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("TIP OF THE DAY", style = MaterialTheme.typography.labelSmall, color = c)
                Text(t.title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(t.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

fun InsightKind.icon(): ImageVector = when (this) {
    InsightKind.WORKOUT -> Icons.Rounded.FitnessCenter
    InsightKind.FOOD -> Icons.Rounded.Restaurant
    InsightKind.SKIN -> Icons.Rounded.Spa
    InsightKind.WATER -> Icons.Rounded.WaterDrop
    InsightKind.SLEEP -> Icons.Rounded.Bedtime
    InsightKind.BODY -> Icons.Rounded.AccessibilityNew
    InsightKind.MONEY -> Icons.Rounded.Savings
    InsightKind.MINDSET -> Icons.Rounded.Psychology
}

@Composable
fun InsightKind.color(): Color {
    val a = LocalAccents.current
    return when (this) {
        InsightKind.WORKOUT -> a.workout
        InsightKind.FOOD -> a.food
        InsightKind.SKIN -> a.skin
        InsightKind.WATER -> a.water
        InsightKind.SLEEP -> a.sleep
        InsightKind.BODY -> a.protein
        InsightKind.MONEY -> a.money
        InsightKind.MINDSET -> a.aurora[2]
    }
}

@Composable
fun StreakBadge(streak: Int) {
    val color = LocalAccents.current.streak
    val inf = rememberInfiniteTransition(label = "flame")
    val pulse by inf.animateFloat(1f, if (streak > 0) 1.15f else 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.15f)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.LocalFireDepartment, "Streak", tint = color, modifier = Modifier.size(22.dp).scale(pulse))
        Spacer(Modifier.width(4.dp))
        AnimatedNumberText("$streak", MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color)
    }
}

@Composable
private fun WeekStrip(data: AppData, selected: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val monday = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSelect(selected.minusWeeks(1)) }, Modifier.size(32.dp)) { Icon(Icons.Rounded.ChevronLeft, "Previous week") }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0..6) {
                val d = monday.plusDays(i.toLong())
                val isSel = d == selected
                val bg by animateColorAsState(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent, label = "wk")
                val fg by animateColorAsState(if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, label = "wkf")
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.medium).background(bg)
                        .then(if (d == today && !isSel) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium) else Modifier)
                        .bounceClick { onSelect(d) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(d.dayOfWeek.name.take(1), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
                    Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = fg)
                    Spacer(Modifier.height(4.dp))
                    val s = if (d.isAfter(today)) 0 else data.score(d)
                    RingProgress(s / 5f, if (isSel) fg else MaterialTheme.colorScheme.primary, size = 14.dp, stroke = 3.dp,
                        track = fg.copy(alpha = 0.15f))
                }
            }
        }
        IconButton(onClick = { onSelect(selected.plusWeeks(1)) }, Modifier.size(32.dp)) { Icon(Icons.Rounded.ChevronRight, "Next week") }
    }
}

@Composable
private fun HabitRow(data: AppData, date: LocalDate) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Habit.entries.forEach { h ->
            val done = data.habitDone(h, date)
            val c = h.color()
            val bg by animateColorAsState(if (done) c else com.transform.tracker.ui.theme.LocalGlass.current.tile.copy(alpha = 0.12f), tween(300), label = "hb")
            val fg by animateColorAsState(if (done) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, tween(300), label = "hf")
            val s by animateFloatAsState(if (done) 1f else 0.92f, spring(dampingRatio = 0.4f, stiffness = 400f), label = "hs")
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(Modifier.size(46.dp).scale(s).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                    Icon(h.icon(), h.label, tint = fg, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(h.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WorkoutCard(vm: AppViewModel, data: AppData, date: LocalDate, workout: Workout?, log: DayLog) {
    val a = LocalAccents.current
    var menu by remember { mutableStateOf(false) }
    AppCard(
        title = workout?.name ?: "Rest day",
        icon = if (workout == null) Icons.Rounded.SelfImprovement else Icons.Rounded.FitnessCenter,
        accent = a.workout,
        trailing = {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.SwapHoriz, "Swap workout") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Follow schedule") }, onClick = { vm.overrideWorkout(date, null); menu = false },
                        leadingIcon = { if (log.workoutOverride == null) Icon(Icons.Rounded.Check, null) })
                    data.plan.workouts.forEach { w ->
                        DropdownMenuItem(text = { Text(w.name) }, onClick = { vm.overrideWorkout(date, w.id); menu = false },
                            leadingIcon = { if (log.workoutOverride == w.id) Icon(Icons.Rounded.Check, null) })
                    }
                    DropdownMenuItem(text = { Text("Rest day") }, onClick = { vm.overrideWorkout(date, REST); menu = false },
                        leadingIcon = { if (log.workoutOverride == REST) Icon(Icons.Rounded.Check, null) })
                }
            }
        }
    ) {
        if (workout == null) {
            Text("Recovery day. Go for a 30–45 min walk, stretch for 10 minutes, and get to bed on time.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@AppCard
        }
        val total = workout.exercises.sumOf { it.sets }
        val done = workout.exercises.sumOf { minOf(log.sets[it.id] ?: 0, it.sets) }
        Text(workout.focus, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearBar(if (total == 0) 0f else done / total.toFloat(), a.workout, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Text("$done/$total sets", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        workout.exercises.forEachIndexed { i, ex ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ExerciseRow(ex, log.sets[ex.id] ?: 0,
                onSet = { idx -> vm.toggleSet(date, workout, ex, idx) },
                onRest = { vm.startTimer(ex.restSec, ex.name) })
        }
        Spacer(Modifier.height(8.dp))
        AnimatedContent(log.workoutDone, label = "wdone") { finished ->
            if (finished) {
                FilledTonalButton(onClick = { vm.setWorkoutDone(date, false) }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text("Workout complete")
                }
            } else {
                OutlinedButton(onClick = { vm.setWorkoutDone(date, true) }, Modifier.fillMaxWidth()) { Text("Mark workout as done") }
            }
        }
    }
}

@Composable
private fun ExerciseRow(ex: Exercise, doneSets: Int, onSet: (Int) -> Unit, onRest: () -> Unit) {
    val a = LocalAccents.current
    val haptic = LocalHapticFeedback.current
    val finished = doneSets >= ex.sets
    Column(Modifier.padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val alpha by animateFloatAsState(if (finished) 0.6f else 1f, label = "exa")
            Text(ex.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).graphicsLayer { this.alpha = alpha })
            Text("${ex.sets} × ${ex.reps}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (ex.note.isNotBlank()) {
            Text(ex.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until ex.sets) {
                    SetBubble(i + 1, i < doneSets, a.workout, "${ex.name} set ${i + 1}") {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress); onSet(i)
                    }
                }
            }
            AssistChip(onClick = onRest, label = { Text("${ex.restSec}s") },
                leadingIcon = { Icon(Icons.Rounded.Timer, null, Modifier.size(16.dp)) })
        }
    }
}

@Composable
private fun SetBubble(n: Int, done: Boolean, color: Color, description: String, onClick: () -> Unit) {
    val bg by animateColorAsState(if (done) color else Color.Transparent, tween(200), label = "sb")
    val bd by animateColorAsState(if (done) color else MaterialTheme.colorScheme.outline, tween(200), label = "sbd")
    val s by animateFloatAsState(if (done) 1f else 0.9f, spring(dampingRatio = 0.35f, stiffness = 500f), label = "sbs")
    Box(
        Modifier.size(36.dp).scale(s).clip(CircleShape).background(bg).border(2.dp, bd, CircleShape).bounceClick(onClick)
            .semantics(mergeDescendants = true) { contentDescription = description + if (done) ", done" else "" },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(done, label = "sbc", transitionSpec = { scaleIn() + fadeIn() togetherWith scaleOut() + fadeOut() }) { d ->
            if (d) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            else Text("$n", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NutritionCard(data: AppData, log: DayLog, onLog: () -> Unit, onOpenMeals: () -> Unit) {
    val a = LocalAccents.current
    val kcal = log.kcal()
    val protein = log.protein()
    val p = data.plan
    AppCard(title = "Nutrition", icon = Icons.Rounded.Restaurant, accent = a.food,
        trailing = { TextButton(onClick = onOpenMeals) { Text("Meals") } }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                RingProgress(kcal / p.kcalTarget.toFloat(), a.food, size = 112.dp, stroke = 11.dp)
                RingProgress(protein / p.proteinTarget.toFloat(), a.protein, size = 80.dp, stroke = 11.dp)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                MacroLine("Calories", "$kcal / ${p.kcalTarget} kcal", kcal / p.kcalTarget.toFloat(), a.food)
                Spacer(Modifier.height(10.dp))
                MacroLine("Protein", "$protein / ${p.proteinTarget} g", protein / p.proteinTarget.toFloat(), a.protein)
            }
        }
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = onLog, Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Log a meal")
        }
    }
}

@Composable
fun MacroLine(label: String, value: String, progress: Float, color: Color) {
    Column {
        Row {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        LinearBar(progress, if (progress > 1.1f) LocalAccents.current.danger else color)
    }
}

@Composable
private fun SkinCard(vm: AppViewModel, data: AppData, date: LocalDate, log: DayLog) {
    val a = LocalAccents.current
    val p = data.plan
    val doneCount = p.morningSkin.count { it.id in log.skinAm } + p.nightSkin.count { it.id in log.skinPm }
    val total = p.morningSkin.size + p.nightSkin.size
    AppCard(title = "Skin care", icon = Icons.Rounded.Spa, accent = a.skin,
        trailing = { Text("$doneCount/$total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }) {
        SubHeader(Icons.Rounded.WbSunny, "Morning")
        p.morningSkin.forEach { item ->
            CheckRow(item.text, item.id in log.skinAm, a.skin) { vm.toggleSkin(date, true, item.id) }
        }
        Spacer(Modifier.height(8.dp))
        SubHeader(Icons.Rounded.NightsStay, "Night")
        p.nightSkin.forEach { item ->
            CheckRow(item.text, item.id in log.skinPm, a.skin) { vm.toggleSkin(date, false, item.id) }
        }
    }
}

@Composable
private fun SubHeader(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaterCard(vm: AppViewModel, data: AppData, date: LocalDate, log: DayLog) {
    val a = LocalAccents.current
    val p = data.plan
    val haptic = LocalHapticFeedback.current
    AppCard(title = "Water", icon = Icons.Rounded.WaterDrop, accent = a.water,
        trailing = {
            Text("${trim1(log.water * p.glassMl / 1000.0)} / ${trim1(p.waterGlasses * p.glassMl / 1000.0)} L",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val count = maxOf(p.waterGlasses, log.water)
            for (i in 0 until count) {
                val filled = i < log.water
                val c by animateColorAsState(if (filled) a.water else MaterialTheme.colorScheme.surfaceContainerHighest, tween(250), label = "wc")
                val s by animateFloatAsState(if (filled) 1f else 0.85f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "ws")
                Icon(Icons.Rounded.WaterDrop, "Glass ${i + 1}", tint = c,
                    modifier = Modifier.size(30.dp).scale(s).bounceClick {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.setWater(date, if (i + 1 == log.water) i else i + 1)
                    })
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${log.water} of ${p.waterGlasses} glasses · ${p.glassMl} ml each",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Stepper(onMinus = { vm.setWater(date, log.water - 1) }, onPlus = { vm.setWater(date, log.water + 1) }) {
                AnimatedNumberText("${log.water}", MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun SleepCard(vm: AppViewModel, data: AppData, date: LocalDate, log: DayLog) {
    val a = LocalAccents.current
    val target = data.plan.sleepTargetH
    val h = log.sleepH
    AppCard(title = "Sleep", icon = Icons.Rounded.Bedtime, accent = a.sleep,
        trailing = { AnimatedVisibility(h != null && h >= target, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) { Pill("On target", a.sleep, Icons.Rounded.Check) } }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Last night", style = MaterialTheme.typography.labelLarge)
                Text("Target ${trim1(target)} h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Stepper(
                onMinus = { vm.setSleep(date, if (h == null) target - 0.5 else h - 0.5) },
                onPlus = { vm.setSleep(date, if (h == null) target else h + 0.5) },
            ) {
                AnimatedNumberText(if (h == null) "—" else "${trim1(h)}h", MaterialTheme.typography.titleLarge, a.sleep)
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearBar(((h ?: 0.0) / target).toFloat(), a.sleep)
    }
}

@Composable
fun RestTimerPanel(t: RestTimer, onAdd: (Int) -> Unit, onSkip: () -> Unit) {
    val a = LocalAccents.current
    val secs = ((t.remainingMs + 999) / 1000).toInt()
    GlassPanel(Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = MaterialTheme.shapes.extraLarge, tint = a.workout, dense = true) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RingProgress(t.remainingMs / t.totalMs.toFloat(), a.workout, size = 56.dp, stroke = 6.dp, animated = false) {
                Icon(Icons.Rounded.Timer, null, tint = a.workout)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Rest", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("%d:%02d".format(secs / 60, secs % 60), style = MaterialTheme.typography.headlineSmall)
                Text(t.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { onAdd(-15) }) { Text("−15") }
            TextButton(onClick = { onAdd(15) }) { Text("+15") }
            IconButton(onClick = onSkip) { Icon(Icons.Rounded.SkipNext, "Skip rest") }
        }
    }
}
