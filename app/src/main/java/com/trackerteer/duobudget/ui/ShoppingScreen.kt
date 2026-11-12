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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackerteer.duobudget.data.ShoppingItem
import com.trackerteer.duobudget.data.centsToInput
import com.trackerteer.duobudget.data.formatMoney
import com.trackerteer.duobudget.data.parseAmountToCents
import com.trackerteer.duobudget.ui.theme.Amber
import com.trackerteer.duobudget.ui.theme.CardWhite
import com.trackerteer.duobudget.ui.theme.Hairline
import com.trackerteer.duobudget.ui.theme.Ink
import com.trackerteer.duobudget.ui.theme.InkMuted
import com.trackerteer.duobudget.ui.theme.Rose
import com.trackerteer.duobudget.ui.theme.Teal
import com.trackerteer.duobudget.ui.theme.TealInk

/**
 * The grocery run screen.
 *
 * You type a name + price, tap Add, and it lands in "To buy". Ticking an item
 * creates a real expense (category Groceries) with the item name, so the budget
 * screen's totals drop by itself — that is the "auto deduction".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(viewModel: BudgetViewModel, onNavigate: (AppScreen) -> Unit) {

    val data by viewModel.data.collectAsState()
    val items = data.shopping.items
    val toBuy = items.filterNot { it.checked }
    val bought = items.filter { it.checked }

    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var editing by remember { mutableStateOf<ShoppingItem?>(null) }
    var askFinishTrip by remember { mutableStateOf(false) }

    val nameFocus = remember { FocusRequester() }
    val qtyFocus = remember { FocusRequester() }
    val priceFocus = remember { FocusRequester() }

    // System back returns to the budget screen instead of closing the app.
    BackHandler { onNavigate(AppScreen.BUDGET) }

    val parsedPrice = parseAmountToCents(price)
    val parsedQty = qtyText.toIntOrNull()?.coerceIn(1, 999) ?: 1
    val canAdd = name.isNotBlank() && parsedPrice != null && parsedPrice > 0L

    fun submit() {
        val cents = parsedPrice ?: return
        if (name.isBlank() || cents <= 0L) return
        viewModel.addShoppingItem(name, cents, parsedQty)
        name = ""
        price = ""
        qtyText = "1"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column {
                AddItemBar(
                    name = name,
                    qty = qtyText,
                    price = price,
                    canAdd = canAdd,
                    nameFocus = nameFocus,
                    qtyFocus = qtyFocus,
                    priceFocus = priceFocus,
                    onNameChange = { name = it },
                    onQtyChange = { input ->
                        if (input.length <= 3 && input.all { ch -> ch.isDigit() }) qtyText = input
                    },
                    onPriceChange = { input ->
                        if (input.length <= 12 && Regex("^\\d*(\\.\\d{0,2})?$").matches(input)) price = input
                    },
                    onAdd = { submit() }
                )
                DuoBottomNav(current = AppScreen.SHOPPING, onSelect = onNavigate)
            }
        }
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shopping list",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "Add items one by one · tick them as you buy",
                            fontSize = 12.5.sp,
                            color = InkMuted
                        )
                    }
                    if (items.isNotEmpty()) {
                        TextButton(onClick = { askFinishTrip = true }, enabled = bought.isNotEmpty()) {
                            Text(
                                text = "Finish trip",
                                fontSize = 12.5.sp,
                                color = if (bought.isNotEmpty()) Teal else InkMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                TripSummary(
                    toBuyCents = toBuy.sumOf { it.lineTotalCents },
                    boughtCents = bought.sumOf { it.lineTotalCents },
                    totalCents = items.sumOf { it.lineTotalCents },
                    checkedCount = bought.size,
                    itemCount = items.size
                )
            }

            if (items.isEmpty()) {
                item { EmptyListCard() }
            }

            if (toBuy.isNotEmpty()) {
                item { SectionHeader("To buy", "${toBuy.size} item${if (toBuy.size == 1) "" else "s"}") }
                items(items = toBuy, key = { "todo-${it.id}" }) { item ->
                    ShoppingRow(
                        item = item,
                        onClick = { editing = item },
                        onToggle = { viewModel.toggleShoppingItem(item.id) },
                        onDelete = { viewModel.deleteShoppingItem(item.id) }
                    )
                }
            }

            if (bought.isNotEmpty()) {
                item { SectionHeader("Bought", "${formatMoney(bought.sumOf { it.lineTotalCents })} deducted") }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Teal.copy(alpha = 0.07f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Tick marks are real expenses — they already reduced your budget.",
                            fontSize = 11.5.sp,
                            color = Teal
                        )
                    }
                }
                items(items = bought, key = { "got-${it.id}" }) { item ->
                    ShoppingRow(
                        item = item,
                        onClick = { editing = item },
                        onToggle = { viewModel.toggleShoppingItem(item.id) },
                        onDelete = { viewModel.deleteShoppingItem(item.id) }
                    )
                }
            }
        }
    }

    editing?.let { target ->
        ShoppingItemSheet(
            item = target,
            onDismiss = { editing = null },
            onSave = { updated ->
                viewModel.updateShoppingItem(updated)
                editing = null
            },
            onDelete = {
                viewModel.deleteShoppingItem(target.id)
                editing = null
            }
        )
    }

    if (askFinishTrip) {
        AlertDialog(
            onDismissRequest = { askFinishTrip = false },
            title = { Text("Finish this trip?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "The ${bought.size} ticked item${if (bought.size == 1) "" else "s"} " +
                        "(${formatMoney(bought.sumOf { it.lineTotalCents })}) become a receipt in History. " +
                        "They stay in your expenses too, and any unticked items stay on the list.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.finishTrip()
                    askFinishTrip = false
                }) { Text("Save receipt", color = Teal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { askFinishTrip = false }) { Text("Cancel", color = InkMuted) }
            }
        )
    }
}

@Composable
private fun AddItemBar(
    name: String,
    qty: String,
    price: String,
    canAdd: Boolean,
    nameFocus: FocusRequester,
    qtyFocus: FocusRequester,
    priceFocus: FocusRequester,
    onNameChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Surface(color = CardWhite, shadowElevation = 10.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                modifier = Modifier
                    .weight(1.55f)
                    .focusRequester(nameFocus),
                placeholder = { Text("Item e.g. Rice 5kg", fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { qtyFocus.requestFocus() })
            )
            OutlinedTextField(
                value = qty,
                onValueChange = onQtyChange,
                modifier = Modifier
                    .weight(0.55f)
                    .focusRequester(qtyFocus),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { priceFocus.requestFocus() })
            )
            OutlinedTextField(
                value = price,
                onValueChange = onPriceChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(priceFocus),
                placeholder = { Text("0.00", fontSize = 12.5.sp) },
                prefix = { Text("₱", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Teal) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onAdd() })
            )
            Button(
                onClick = onAdd,
                enabled = canAdd,
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFCBD8D4),
                    disabledContentColor = Color.White
                )
            ) {
                Text("Add", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TripSummary(
    toBuyCents: Long,
    boughtCents: Long,
    totalCents: Long,
    checkedCount: Int,
    itemCount: Int
) {
    val progress = if (totalCents > 0L) boughtCents.toFloat() / totalCents.toFloat() else 0f
    val allBought = itemCount > 0 && checkedCount == itemCount

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(colors = listOf(TealInk, Color(0xFF12503F))))
            .padding(20.dp)
    ) {
        Column {
            Text(
                text = if (allBought) "TRIP COMPLETE" else "STILL TO BUY",
                fontSize = 10.5.sp,
                letterSpacing = 1.3.sp,
                color = Color.White.copy(alpha = 0.62f),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatMoney(toBuyCents),
                fontSize = 33.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.8).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (itemCount == 0) {
                    "Nothing on the list yet"
                } else {
                    "${formatMoney(totalCents)} list · $checkedCount of $itemCount bought"
                },
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.72f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (allBought) Color(0xFF6BE3B4) else Amber)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.13f))
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row {
                MiniBoughtStat(label = "Bought", value = formatMoney(boughtCents), modifier = Modifier.weight(1f))
                MiniBoughtStat(label = "Items", value = "$checkedCount / $itemCount", modifier = Modifier.weight(1f))
                MiniBoughtStat(label = "To buy", value = "${itemCount - checkedCount}", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniBoughtStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text = label, fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
private fun SectionHeader(title: String, caption: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        Text(text = caption, fontSize = 11.5.sp, color = InkMuted)
    }
}

@Composable
private fun ShoppingRow(
    item: ShoppingItem,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = if (item.checked) Color(0xFFF7FAF8) else CardWhite,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Hairline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Teal,
                    uncheckedColor = InkMuted
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.checked) InkMuted else Ink,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.quantity} × ${formatMoney(item.priceCents)}" +
                        if (item.checked) " · in expenses" else "",
                    fontSize = 11.5.sp,
                    color = if (item.checked) Teal else InkMuted
                )
            }
            Text(
                text = formatMoney(item.lineTotalCents),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (item.checked) InkMuted else Ink,
                modifier = Modifier.padding(start = 6.dp)
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete item",
                    tint = InkMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyListCard() {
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
            Text(text = "\uD83D\uDED2", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your list is empty",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Type the item and its price below, then tap Add — one by one.",
                fontSize = 12.5.sp,
                color = InkMuted
            )
        }
    }
}

/** Edit one item: rename, change the price, or delete it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingItemSheet(
    item: ShoppingItem,
    onDismiss: () -> Unit,
    onSave: (ShoppingItem) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(item.name) }
    var price by remember { mutableStateOf(centsToInput(item.priceCents)) }
    var qty by remember { mutableStateOf(item.quantity) }
    val cents = parseAmountToCents(price)
    val valid = name.isNotBlank() && cents != null && cents > 0L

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "Edit item",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Item") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quantity",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMuted
                    )
                    Text(
                        text = "Line total ${formatMoney(item.priceCents * qty)}",
                        fontSize = 11.5.sp,
                        color = InkMuted
                    )
                }
                StepButton(label = "−") { if (qty > 1) qty -= 1 }
                Text(
                    text = qty.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(52.dp)
                )
                StepButton(label = "+") { if (qty < 999) qty += 1 }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { input ->
                    if (input.length <= 12 && Regex("^\\d*(\\.\\d{0,2})?$").matches(input)) price = input
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Price") },
                prefix = { Text("₱", fontWeight = FontWeight.Bold, color = Teal) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    val value = cents ?: return@Button
                    onSave(item.copy(name = name.trim(), priceCents = value, quantity = qty))
                },
                enabled = valid,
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
                Text("Save item", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Text("Delete item", color = Rose, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Small round −/+ button used by the quantity picker. */
@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFFF2F7F5))
            .border(1.dp, Hairline, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}
