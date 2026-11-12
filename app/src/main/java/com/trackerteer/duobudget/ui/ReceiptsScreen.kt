package com.trackerteer.duobudget.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackerteer.duobudget.data.Receipt
import com.trackerteer.duobudget.data.Settings
import com.trackerteer.duobudget.data.formatMoney
import com.trackerteer.duobudget.ui.theme.CardWhite
import com.trackerteer.duobudget.ui.theme.Hairline
import com.trackerteer.duobudget.ui.theme.Ink
import com.trackerteer.duobudget.ui.theme.InkMuted
import com.trackerteer.duobudget.ui.theme.Rose
import com.trackerteer.duobudget.ui.theme.Teal
import com.trackerteer.duobudget.ui.theme.TealInk
import com.trackerteer.duobudget.ui.theme.User1Color
import com.trackerteer.duobudget.ui.theme.User2Color
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * History: every trip you finished, kept as a receipt.
 *
 * A receipt is a snapshot — editing or deleting it never touches the expenses
 * that were written when the items were ticked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptsScreen(viewModel: BudgetViewModel, onNavigate: (AppScreen) -> Unit) {

    val data by viewModel.data.collectAsState()
    val settings = data.settings
    val receipts = data.receipts

    var opened by remember { mutableStateOf<Receipt?>(null) }
    var pendingDelete by remember { mutableStateOf<Receipt?>(null) }

    BackHandler { onNavigate(AppScreen.BUDGET) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = { DuoBottomNav(current = AppScreen.HISTORY, onSelect = onNavigate) }
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Receipts",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Finished grocery trips · tap one to open it",
                        fontSize = 12.5.sp,
                        color = InkMuted
                    )
                }
            }

            item {
                HistorySummary(
                    tripCount = receipts.size,
                    totalCents = receipts.sumOf { it.totalCents },
                    lastDate = receipts.firstOrNull()?.finishedOn
                        ?.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
                )
            }

            if (receipts.isEmpty()) {
                item { EmptyHistoryCard() }
            } else {
                items(items = receipts, key = { it.id }) { receipt ->
                    ReceiptCard(receipt = receipt, onClick = { opened = receipt })
                }
            }
        }
    }

    opened?.let { receipt ->
        ReceiptSheet(
            receipt = receipt,
            settings = settings,
            onDismiss = { opened = null },
            onDelete = {
                opened = null
                pendingDelete = receipt
            }
        )
    }

    pendingDelete?.let { receipt ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this receipt?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Only the receipt record goes away. The ${formatMoney(receipt.totalCents)} " +
                        "is still counted in your expenses.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteReceipt(receipt.id)
                    pendingDelete = null
                }) { Text("Delete", color = Rose, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = InkMuted) }
            }
        )
    }
}

@Composable
private fun HistorySummary(tripCount: Int, totalCents: Long, lastDate: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(colors = listOf(TealInk, Color(0xFF12503F))))
            .padding(20.dp)
    ) {
        Column {
            Text(
                text = "ALL RECEIPTS",
                fontSize = 10.5.sp,
                letterSpacing = 1.3.sp,
                color = Color.White.copy(alpha = 0.62f),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatMoney(totalCents),
                fontSize = 33.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.8).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    tripCount == 0 -> "No trips finished yet"
                    lastDate != null -> "$tripCount trip${if (tripCount == 1) "" else "s"} · last on $lastDate"
                    else -> "$tripCount trips"
                },
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun ReceiptCard(receipt: Receipt, onClick: () -> Unit) {
    Surface(
        color = CardWhite,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Hairline, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Teal.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "\uD83E\uDDFE", fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = receipt.finishedOn.format(
                        DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US)
                    ),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${receipt.itemCount} item${if (receipt.itemCount == 1) "" else "s"} · " +
                        "${receipt.unitCount} unit${if (receipt.unitCount == 1) "" else "s"}",
                    fontSize = 11.5.sp,
                    color = InkMuted
                )
            }
            Text(
                text = formatMoney(receipt.totalCents),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "›", fontSize = 20.sp, color = InkMuted)
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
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
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "\uD83D\uDCC4", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No receipts yet",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tick items on the Shopping tab, then tap “Finish trip”.",
                fontSize = 12.5.sp,
                color = InkMuted
            )
        }
    }
}

/** Full receipt: every line with quantity, unit price, and who paid. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptSheet(
    receipt: Receipt,
    settings: Settings,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "Grocery receipt",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Text(
                text = receipt.finishedOn.format(
                    DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US)
                ),
                fontSize = 12.5.sp,
                color = InkMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            receipt.items.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (line.userId == 1) User1Color else User2Color)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = line.name,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${line.quantity} × ${formatMoney(line.unitPriceCents)} · " +
                                settings.nameOf(line.userId),
                            fontSize = 11.5.sp,
                            color = InkMuted
                        )
                    }
                    Text(
                        text = formatMoney(line.lineTotalCents),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Hairline)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row {
                Text(
                    text = "Total",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatMoney(receipt.totalCents),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row {
                PerUserTotal(1, settings, receipt, Modifier.weight(1f))
                PerUserTotal(2, settings, receipt, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Color.White
                )
            ) {
                Text("Close", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    tint = Rose,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete receipt", color = Rose, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PerUserTotal(userId: Int, settings: Settings, receipt: Receipt, modifier: Modifier = Modifier) {
    val accent = if (userId == 1) User1Color else User2Color
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = settings.nameOf(userId),
                fontSize = 11.sp,
                color = InkMuted
            )
        }
        Text(
            text = formatMoney(receipt.totalFor(userId)),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink
        )
    }
}
