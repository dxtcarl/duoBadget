package com.trackerteer.duobudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackerteer.duobudget.data.BudgetPeriod
import com.trackerteer.duobudget.data.Category
import com.trackerteer.duobudget.data.Expense
import com.trackerteer.duobudget.data.Settings
import com.trackerteer.duobudget.data.budgetFor
import com.trackerteer.duobudget.data.dayLabel
import com.trackerteer.duobudget.data.formatMoney
import com.trackerteer.duobudget.data.periodFor
import com.trackerteer.duobudget.ui.theme.Amber
import com.trackerteer.duobudget.ui.theme.CardWhite
import com.trackerteer.duobudget.ui.theme.Hairline
import com.trackerteer.duobudget.ui.theme.Ink
import com.trackerteer.duobudget.ui.theme.InkMuted
import com.trackerteer.duobudget.ui.theme.Teal
import com.trackerteer.duobudget.ui.theme.TealInk
import com.trackerteer.duobudget.ui.theme.User1Color
import com.trackerteer.duobudget.ui.theme.User2Color
import java.time.LocalDate

/**
 * The one screen of the app:
 *   header -> who is spending -> which half-month -> money summary
 *   -> where it went -> the expense list
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(viewModel: BudgetViewModel, onNavigate: (AppScreen) -> Unit) {

    val data by viewModel.data.collectAsState()
    val activeUser by viewModel.activeUser.collectAsState()
    val anchor by viewModel.anchor.collectAsState()

    val settings = data.settings
    val mode = settings.mode
    val period = remember(anchor, mode) { periodFor(anchor, mode) }

    val periodExpenses = remember(data.expenses, period) {
        data.expenses.filter { it.date in period }.sortedByDescending { it.date }
    }
    val spent = periodExpenses.sumOf { it.amountCents }
    val budget = settings.budgetFor(mode)

    var editorOpen by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            DuoBottomNav(current = AppScreen.BUDGET, onSelect = onNavigate)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingExpense = null
                    editorOpen = true
                },
                containerColor = Teal,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add expense", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = 92.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { HeaderBar(onSettings = { settingsOpen = true }) }

            item {
                UserSwitcher(
                    settings = settings,
                    activeUser = activeUser,
                    expenses = periodExpenses,
                    onSelect = viewModel::setActiveUser
                )
            }

            item {
                PeriodNav(
                    period = period,
                    mode = mode,
                    onPrevious = { viewModel.jumpPeriod(-1, mode) },
                    onNext = { viewModel.jumpPeriod(1, mode) },
                    onTapLabel = { settingsOpen = true }
                )
            }

            item {
                SummaryCard(
                    spent = spent,
                    budget = budget,
                    period = period,
                    expenses = periodExpenses,
                    budgetUnset = settings.monthlyBudgetCents == 0L,
                    onSetBudget = { settingsOpen = true }
                )
            }

            item { CategoryBreakdown(expenses = periodExpenses, spent = spent) }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Expenses",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (periodExpenses.isEmpty()) "none yet" else "${periodExpenses.size} logged",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }
            }

            if (periodExpenses.isEmpty()) {
                item { EmptyState() }
            } else {
                val grouped = periodExpenses
                    .groupBy { it.date }
                    .toSortedMap(compareByDescending { it })

                grouped.forEach { (date, dayExpenses) ->
                    item(key = "header-$date") { DayHeader(date = date, total = dayExpenses.sumOf { it.amountCents }) }
                    items(items = dayExpenses, key = { it.id }) { expense ->
                        ExpenseRow(
                            expense = expense,
                            settings = settings,
                            onClick = {
                                editingExpense = expense
                                editorOpen = true
                            },
                            onDelete = { viewModel.deleteExpense(expense.id) }
                        )
                    }
                }
            }
        }
    }

    if (editorOpen) {
        ExpenseEditorSheet(
            initial = editingExpense,
            defaultUserId = activeUser,
            settings = settings,
            onDismiss = {
                editorOpen = false
                editingExpense = null
            },
            onSave = { amount, category, note, date, userId ->
                val existing = editingExpense
                if (existing == null) {
                    viewModel.addExpense(amount, category, note, date, userId)
                } else {
                    viewModel.updateExpense(
                        existing.copy(
                            amountCents = amount,
                            category = category,
                            note = note,
                            date = date,
                            userId = userId
                        )
                    )
                }
                editorOpen = false
                editingExpense = null
            },
            onDelete = {
                editingExpense?.let { viewModel.deleteExpense(it.id) }
                editorOpen = false
                editingExpense = null
            }
        )
    }

    if (settingsOpen) {
        SettingsSheet(
            settings = settings,
            onDismiss = { settingsOpen = false },
            onSave = {
                viewModel.saveSettings(it)
                settingsOpen = false
            }
        )
    }
}

@Composable
private fun HeaderBar(onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "DuoBudget",
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Two people, one shared budget",
                fontSize = 12.5.sp,
                color = InkMuted
            )
        }
        IconButton(
            onClick = onSettings,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(CardWhite)
                .border(1.dp, Hairline, CircleShape)
        ) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Ink)
        }
    }
}

/**
 * Two users, never more: tapping a card chooses who is paying by default.
 */
@Composable
private fun UserSwitcher(
    settings: Settings,
    activeUser: Int,
    expenses: List<Expense>,
    onSelect: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (userId in 1..2) {
            UserPill(
                userId = userId,
                settings = settings,
                selected = activeUser == userId,
                spent = expenses.filter { it.userId == userId }.sumOf { it.amountCents },
                modifier = Modifier.weight(1f),
                onClick = { onSelect(userId) }
            )
        }
    }
}

@Composable
private fun UserPill(
    userId: Int,
    settings: Settings,
    selected: Boolean,
    spent: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = if (userId == 1) User1Color else User2Color
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) accent else Hairline,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick),
        color = if (selected) accent.copy(alpha = 0.08f) else CardWhite,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = settings.initialOf(userId),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column {
                Text(
                    text = settings.nameOf(userId).trim().ifEmpty { "User $userId" },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatMoney(spent),
                    fontSize = 12.sp,
                    color = if (selected) accent else InkMuted,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun PeriodNav(
    period: BudgetPeriod,
    mode: com.trackerteer.duobudget.data.PeriodMode,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTapLabel: () -> Unit
) {
    Surface(
        color = CardWhite,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Hairline, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous period", tint = Ink)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onTapLabel)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = period.label(mode),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Text(
                    text = "${mode.shortLabel} · ${period.dayCount} days",
                    fontSize = 11.5.sp,
                    color = InkMuted
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next period", tint = Ink)
            }
        }
    }
}

@Composable
private fun SummaryCard(
    spent: Long,
    budget: Long,
    period: BudgetPeriod,
    expenses: List<Expense>,
    budgetUnset: Boolean,
    onSetBudget: () -> Unit
) {
    val essentials = expenses.filter { it.category.essential }.sumOf { it.amountCents }
    val extras = spent - essentials
    val consumed = if (budget > 0L) (spent.toFloat() / budget.toFloat()).coerceIn(0f, 1f) else 0f
    val over = budget > 0L && spent > budget
    val remaining = budget - spent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(TealInk, Color(0xFF12503F))
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "SPENT THIS PERIOD",
                    fontSize = 10.5.sp,
                    letterSpacing = 1.3.sp,
                    color = Color.White.copy(alpha = 0.62f),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (budgetUnset) {
                    Surface(
                        color = Amber,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable(onClick = onSetBudget)
                    ) {
                        Text(
                            text = "Set budget",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3A2A05),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Text(
                        text = "cap ${formatMoney(budget)}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = formatMoney(spent),
                fontSize = 33.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.8).sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Progress bar: how much of the period budget is used.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(consumed)
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (over) Color(0xFFFF7A8F) else Amber)
                )
            }

            Spacer(modifier = Modifier.height(9.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (budgetUnset) {
                        "No budget saved yet"
                    } else if (remaining >= 0) {
                        "${formatMoney(remaining)} left"
                    } else {
                        "${formatMoney(-remaining)} over budget"
                    },
                    fontSize = 12.5.sp,
                    color = if (over) Color(0xFFFFB3BE) else Color.White.copy(alpha = 0.82f),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (!budgetUnset) {
                    Text(
                        text = "${(consumed * 100).toInt()}% used",
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.13f))
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row {
                MiniStat(
                    label = "Essentials",
                    value = formatMoney(essentials),
                    modifier = Modifier.weight(1f)
                )
                MiniStat(
                    label = "Extras",
                    value = formatMoney(extras),
                    modifier = Modifier.weight(1f)
                )
                MiniStat(
                    label = "Days left",
                    value = daysLeftLabel(period),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun daysLeftLabel(period: BudgetPeriod): String {
    val today = LocalDate.now()
    if (today.isBefore(period.start)) return "${period.dayCount}d"
    if (today.isAfter(period.end)) return "0d"
    return "${(period.end.toEpochDay() - today.toEpochDay()).toInt() + 1}d"
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun CategoryBreakdown(expenses: List<Expense>, spent: Long) {
    val perCategory = Category.entries
        .map { category -> category to expenses.filter { it.category == category }.sumOf { it.amountCents } }
        .filter { it.second > 0L }
        .sortedByDescending { it.second }

    Surface(
        color = CardWhite,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Hairline, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Where it went",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (perCategory.isEmpty()) {
                Text(
                    text = "No expenses in this period yet.",
                    fontSize = 13.sp,
                    color = InkMuted
                )
            } else {
                perCategory.forEachIndexed { index, (category, amount) ->
                    if (index > 0) Spacer(modifier = Modifier.height(12.dp))
                    CategoryRow(
                        category = category,
                        amount = amount,
                        fraction = if (spent > 0L) amount.toFloat() / spent.toFloat() else 0f
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(category: Category, amount: Long, fraction: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(category.colorHex).copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = category.emoji, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = category.label,
                    fontSize = 13.sp,
                    color = Ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatMoney(amount),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFEFF3F1))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(category.colorHex))
                )
            }
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, total: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dayLabel(date),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatMoney(total),
            fontSize = 12.sp,
            color = InkMuted
        )
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    settings: Settings,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (expense.userId == 1) User1Color else User2Color
    Surface(
        color = CardWhite,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Hairline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(expense.category.colorHex).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = expense.category.emoji, fontSize = 17.sp)
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.note.ifBlank { expense.category.label },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${expense.category.label} · ${settings.nameOf(expense.userId)}",
                        fontSize = 11.5.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = formatMoney(expense.amountCents),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete expense",
                    tint = InkMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Surface(
        color = CardWhite,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Hairline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "\uD83E\uDDFE", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Nothing logged in this period",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap “Add expense” to log the first one.",
                fontSize = 12.5.sp,
                color = InkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
