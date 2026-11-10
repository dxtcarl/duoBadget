package com.trackerteer.duobudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackerteer.duobudget.data.PeriodMode
import com.trackerteer.duobudget.data.Settings
import com.trackerteer.duobudget.data.budgetFor
import com.trackerteer.duobudget.data.centsToInput
import com.trackerteer.duobudget.data.formatMoney
import com.trackerteer.duobudget.data.parseAmountToCents
import com.trackerteer.duobudget.ui.theme.Hairline
import com.trackerteer.duobudget.ui.theme.Ink
import com.trackerteer.duobudget.ui.theme.InkMuted
import com.trackerteer.duobudget.ui.theme.Teal

/**
 * Budget + naming setup. This is also where the "only two people" rule lives:
 * the app ships with exactly two user slots, so there is nothing to add or remove.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: Settings,
    onDismiss: () -> Unit,
    onSave: (Settings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember { mutableStateOf(settings.mode) }
    var budgetText by remember {
        mutableStateOf(if (settings.monthlyBudgetCents > 0L) centsToInput(settings.monthlyBudgetCents) else "")
    }
    var user1 by remember { mutableStateOf(settings.user1Name) }
    var user2 by remember { mutableStateOf(settings.user2Name) }

    val budgetCents = parseAmountToCents(budgetText) ?: 0L
    val budgetError = budgetText.isNotBlank() && parseAmountToCents(budgetText) == null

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
                text = "Budget setup",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Text(
                text = "Pick how you split the month, set the cap, and name the two users.",
                fontSize = 12.5.sp,
                color = InkMuted
            )

            Spacer(modifier = Modifier.height(18.dp))

            Label("How do you budget?")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeOption(
                    title = "Whole month",
                    subtitle = "1st – end of month",
                    selected = mode == PeriodMode.MONTHLY,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = PeriodMode.MONTHLY }
                )
                ModeOption(
                    title = "Twice a month",
                    subtitle = "1–15 and 16–end",
                    selected = mode == PeriodMode.SEMI_MONTHLY,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = PeriodMode.SEMI_MONTHLY }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Label(if (mode == PeriodMode.MONTHLY) "Monthly budget" else "Monthly budget (split in half)")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = budgetText,
                onValueChange = { input ->
                    if (input.length <= 12 && Regex("^\\d*(\\.\\d{0,2})?$").matches(input)) {
                        budgetText = input
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                prefix = { Text("₱", fontWeight = FontWeight.Bold, color = Teal) },
                placeholder = { Text("16000") },
                singleLine = true,
                isError = budgetError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (budgetCents > 0L) {
                    if (mode == PeriodMode.MONTHLY) {
                        "Your cap per month: ${formatMoney(budgetCents)}"
                    } else {
                        "Cap per half-month: ${formatMoney(budgetCents / 2)} (from ${formatMoney(budgetCents)} a month)"
                    }
                } else {
                    "Leave empty if you only want to track spending without a cap."
                },
                fontSize = 11.5.sp,
                color = InkMuted
            )

            Spacer(modifier = Modifier.height(18.dp))

            Label("The two users")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = user1,
                    onValueChange = { if (it.length <= 16) user1 = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("User 1") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = user2,
                    onValueChange = { if (it.length <= 16) user2 = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("User 2") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF2F7F5))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "DuoBudget is built for exactly two people — there is no third slot to add.",
                    fontSize = 11.5.sp,
                    color = InkMuted
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            mode = mode,
                            monthlyBudgetCents = budgetCents,
                            user1Name = user1.trim().ifEmpty { "User 1" },
                            user2Name = user2.trim().ifEmpty { "User 2" }
                        )
                    )
                },
                enabled = !budgetError,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Color.White
                )
            ) {
                Text("Save setup", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = InkMuted,
        letterSpacing = 0.3.sp
    )
}

@Composable
private fun ModeOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Teal.copy(alpha = 0.10f) else Color(0xFFF6F8F7))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Teal else Hairline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Teal else Ink
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, fontSize = 11.sp, color = InkMuted)
    }
}
