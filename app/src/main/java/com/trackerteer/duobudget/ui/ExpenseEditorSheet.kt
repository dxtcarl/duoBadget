package com.trackerteer.duobudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackerteer.duobudget.data.Category
import com.trackerteer.duobudget.data.Expense
import com.trackerteer.duobudget.data.Settings
import com.trackerteer.duobudget.data.centsToInput
import com.trackerteer.duobudget.data.formatMoney
import com.trackerteer.duobudget.data.parseAmountToCents
import com.trackerteer.duobudget.ui.theme.Hairline
import com.trackerteer.duobudget.ui.theme.Ink
import com.trackerteer.duobudget.ui.theme.InkMuted
import com.trackerteer.duobudget.ui.theme.Rose
import com.trackerteer.duobudget.ui.theme.Teal
import com.trackerteer.duobudget.ui.theme.User1Color
import com.trackerteer.duobudget.ui.theme.User2Color
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MILLIS_PER_DAY = 86_400_000L
private fun LocalDate.toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY
private fun Long.utcMillisToDate(): LocalDate = LocalDate.ofEpochDay(Math.floorDiv(this, MILLIS_PER_DAY))

/**
 * Bottom sheet used both for "Add expense" and for editing an existing one.
 * Pass [initial] = null to add.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditorSheet(
    initial: Expense?,
    defaultUserId: Int,
    settings: Settings,
    onDismiss: () -> Unit,
    onSave: (amountCents: Long, category: Category, note: String, date: LocalDate, userId: Int) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initial != null

    var amountText by remember { mutableStateOf(initial?.let { centsToInput(it.amountCents) } ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: Category.GROCERIES) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: LocalDate.now()) }
    var userId by remember { mutableStateOf(initial?.userId ?: defaultUserId) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedCents = parseAmountToCents(amountText)
    val amountValid = parsedCents != null && parsedCents > 0L
    val amountError = amountText.isNotBlank() && !amountValid
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!isEditing) focusRequester.requestFocus()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = if (isEditing) "Edit expense" else "Add expense",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Text(
                text = if (isEditing) "Change anything, then save." else "Log what was bought in this period.",
                fontSize = 12.5.sp,
                color = InkMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    // Keep only digits and one dot, max 2 decimals.
                    if (input.length <= 12 && Regex("^\\d*(\\.\\d{0,2})?$").matches(input)) {
                        amountText = input
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text("Amount") },
                prefix = { Text("₱", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal) },
                placeholder = { Text("0.00") },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Ink
                ),
                singleLine = true,
                isError = amountError,
                supportingText = if (amountError) {
                    { Text("Enter a valid amount, e.g. 250.50") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            SectionLabel("Who paid?")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (id in 1..2) {
                    PayerChip(
                        userId = id,
                        name = settings.nameOf(id),
                        selected = userId == id,
                        modifier = Modifier.weight(1f),
                        onClick = { userId = id }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectionLabel("Category")
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Category.entries.forEach { option ->
                    FilterChip(
                        selected = category == option,
                        onClick = { category = option },
                        label = {
                            Text(
                                text = "${option.emoji}  ${option.label}",
                                fontSize = 12.5.sp
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(option.colorHex).copy(alpha = 0.18f),
                            selectedLabelColor = Ink,
                            labelColor = InkMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = category == option,
                            borderColor = Hairline,
                            selectedBorderColor = Color(option.colorHex)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectionLabel("Note (optional)")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 80) note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("e.g. Market — rice, eggs, ulam") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            SectionLabel("Date")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateQuickChip(
                    label = "Today",
                    selected = date == LocalDate.now(),
                    onClick = { date = LocalDate.now() }
                )
                DateQuickChip(
                    label = "Yesterday",
                    selected = date == LocalDate.now().minusDays(1),
                    onClick = { date = LocalDate.now().minusDays(1) }
                )
                DateQuickChip(
                    label = date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)),
                    selected = date != LocalDate.now() && date != LocalDate.now().minusDays(1),
                    onClick = { showDatePicker = true }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    val cents = parsedCents ?: return@Button
                    onSave(cents, category, note, date, userId)
                },
                enabled = amountValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFCBD8D4),
                    disabledContentColor = Color.White
                )
            ) {
                Text(
                    text = if (isEditing) "Save changes" else "Save expense",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isEditing) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete expense", color = Rose, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date.toUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { date = it.utcMillisToDate() }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = InkMuted,
        letterSpacing = 0.3.sp
    )
}

@Composable
private fun PayerChip(
    userId: Int,
    name: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = if (userId == 1) User1Color else User2Color
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.12f) else Color(0xFFF6F8F7))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Hairline,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim().take(1).uppercase().ifEmpty { "?" },
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = name.trim().ifEmpty { "User $userId" },
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = Ink
        )
    }
}

@Composable
private fun DateQuickChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Teal.copy(alpha = 0.12f) else Color(0xFFF6F8F7))
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) Teal else Hairline,
                shape = RoundedCornerShape(50)
            )
            .clip(RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = if (selected) Teal else InkMuted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
