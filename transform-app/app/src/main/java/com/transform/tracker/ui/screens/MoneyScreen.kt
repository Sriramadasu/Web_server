package com.transform.tracker.ui.screens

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
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy")

@Composable
fun MoneyScreen(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    var section by rememberSaveableInt(0)
    var month by remember { mutableStateOf(YearMonth.now()) }
    var showSaving by remember { mutableStateOf(false) }
    var showExpense by remember { mutableStateOf(false) }
    var deleteSaving by remember { mutableStateOf<Saving?>(null) }
    var deleteExpense by remember { mutableStateOf<Expense?>(null) }
    val a = LocalAccents.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("Money") }
        item { Segmented(listOf("Emergency fund", "Spending"), section, { section = it }) }
        if (section == 0) {
            item { FundHero(data) }
            item {
                val now = YearMonth.now()
                val saved = data.savedIn(now)
                val target = data.plan.monthlySaving
                AppCard(title = "This month", icon = Icons.Rounded.CalendarMonth, accent = a.money,
                    trailing = { Text(now.format(monthFmt), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        AnimatedNumberText(rupees(saved), MaterialTheme.typography.headlineSmall, a.money)
                        Text("  of ${rupees(target)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearBar((saved / target).toFloat(), a.money, height = 10.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (saved >= target) "Monthly target hit. Anything extra speeds up the fund."
                        else "${rupees(target - saved)} more to hit this month's target.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { showSaving = true }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add to savings")
                    }
                }
            }
            if (data.savings.isNotEmpty()) item { SectionTitle("Deposits") }
            items(data.savings.sortedByDescending { it.date }, key = { it.id }) { s ->
                Box(Modifier.animateItem()) {
                    LedgerRow(rupees(s.amount), s.note.ifBlank { "Saving" }, s.date, a.money) { deleteSaving = s }
                }
            }
        } else {
            val list = data.expensesIn(month).sortedByDescending { it.date }
            val total = list.sumOf { it.amount }
            val budget = data.plan.monthlySpendBudget
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Rounded.ChevronLeft, "Previous month") }
                        Text(month.format(monthFmt), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.now()) { Icon(Icons.Rounded.ChevronRight, "Next month") }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Spent", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedNumberText(rupees(total), MaterialTheme.typography.displaySmall)
                    if (budget > 0) {
                        Spacer(Modifier.height(8.dp))
                        LinearBar((total / budget).toFloat(), if (total > budget) a.danger else a.food, height = 10.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (total > budget) "${rupees(total - budget)} over the ${rupees(budget)} budget"
                            else "${rupees(budget - total)} left of ${rupees(budget)} budget",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { showExpense = true }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Log spending")
                    }
                }
            }
            if (list.isNotEmpty()) item {
                val byCat = list.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }.toList().sortedByDescending { it.second }
                val max = byCat.first().second
                AppCard(title = "By category", icon = Icons.Rounded.DonutSmall, accent = a.food) {
                    byCat.forEach { (cat, amt) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(cat, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(120.dp), maxLines = 1)
                            LinearBar((amt / max).toFloat(), a.food, Modifier.weight(1f))
                            Text(rupeesShort(amt), style = MaterialTheme.typography.labelLarge, modifier = Modifier.widthIn(min = 64.dp).padding(start = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                    }
                }
            }
            if (list.isNotEmpty()) item { SectionTitle("Entries") }
            if (list.isEmpty()) item { EmptyNote("No spending logged for ${month.format(monthFmt)}.") }
            items(list, key = { it.id }) { e ->
                Box(Modifier.animateItem()) {
                    LedgerRow(rupees(e.amount), e.category + if (e.note.isNotBlank()) " · ${e.note}" else "", e.date, a.food) { deleteExpense = e }
                }
            }
        }
    }

    if (showSaving) AmountSheet(
        title = "Add to emergency fund",
        initial = maxOf(0.0, data.plan.monthlySaving - data.savedIn(YearMonth.now())).let { if (it == 0.0) data.plan.monthlySaving else it },
        onDismiss = { showSaving = false },
        onSave = { amt, note -> vm.addSaving(amt, note); showSaving = false },
    )
    if (showExpense) ExpenseSheet(data.plan.expenseCategories, onDismiss = { showExpense = false }, onSave = { vm.addExpense(it); showExpense = false })
    deleteSaving?.let { s -> ConfirmDialog("Delete ${rupees(s.amount)} deposit?", onConfirm = { vm.deleteSaving(s.id); deleteSaving = null }, onDismiss = { deleteSaving = null }) }
    deleteExpense?.let { e -> ConfirmDialog("Delete ${rupees(e.amount)} entry?", onConfirm = { vm.deleteExpense(e.id); deleteExpense = null }, onDismiss = { deleteExpense = null }) }
}

@Composable
private fun FundHero(data: AppData) {
    val a = LocalAccents.current
    val saved = data.totalSaved()
    val goal = data.plan.emergencyGoal
    val pct = if (goal > 0) saved / goal else 0.0
    val eta = data.fundEta(YearMonth.now())
    AppCard(title = "Emergency fund", icon = Icons.Rounded.Shield, accent = a.money) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            RingProgress(pct.toFloat(), a.money, size = 190.dp, stroke = 18.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedNumberText("${(pct * 100).toInt().coerceAtMost(100)}%", MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), a.money)
                    Text(rupeesShort(saved) + " of " + rupeesShort(goal), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Saved", rupees(saved), Modifier.weight(1f), color = a.money)
            StatTile("To go", rupees(maxOf(0.0, goal - saved)), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Per month", rupees(data.plan.monthlySaving), Modifier.weight(1f))
            StatTile("Goal reached", if (saved >= goal) "Done!" else eta?.format(DateTimeFormatter.ofPattern("MMM yyyy")) ?: "—",
                Modifier.weight(1f), sub = if (saved < goal) "at current pace" else null)
        }
    }
}

@Composable
private fun LedgerRow(amount: String, label: String, date: String, color: androidx.compose.ui.graphics.Color, onDelete: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                Text(runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE, d MMM")) }.getOrDefault(date),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(amount, style = MaterialTheme.typography.titleSmall, color = color)
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AmountSheet(title: String, initial: Double, onDismiss: () -> Unit, onSave: (Double, String) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf(trim1(initial)) }
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding()) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            NumberField(amount, { amount = it }, "Amount", Modifier.fillMaxWidth(), suffix = "₹", decimal = true)
            Spacer(Modifier.height(8.dp))
            TextFieldBox(note, { note = it }, "Note (optional)", Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Button(onClick = { onSave(amount.toDoubleOrZero(), note.trim()) }, enabled = amount.toDoubleOrZero() > 0,
                modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Save") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpenseSheet(categories: List<String>, onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(categories.firstOrNull() ?: "Other") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()).imePadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Log spending", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                DateNav(date) { if (!it.isAfter(LocalDate.now())) date = it }
            }
            Spacer(Modifier.height(8.dp))
            NumberField(amount, { amount = it }, "Amount", Modifier.fillMaxWidth(), suffix = "₹", decimal = true)
            SectionTitle("Category")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (categories.ifEmpty { listOf("Other") }).forEach { c ->
                    FilterChip(selected = c == cat, onClick = { cat = c }, label = { Text(c) },
                        leadingIcon = if (c == cat) { { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) } } else null)
                }
            }
            Spacer(Modifier.height(8.dp))
            TextFieldBox(note, { note = it }, "Note (optional)", Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onSave(Expense(date = date.toString(), amount = amount.toDoubleOrZero(), category = cat, note = note.trim())) },
                enabled = amount.toDoubleOrZero() > 0,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save") }
        }
    }
}
