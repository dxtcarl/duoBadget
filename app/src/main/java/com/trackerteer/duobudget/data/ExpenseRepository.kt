package com.trackerteer.duobudget.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/**
 * Single source of truth for expenses + settings.
 *
 * The UI only ever reads [data]. Every change goes through [mutate], which
 * updates the in-memory state immediately (so the screen reacts at once) and
 * saves the new state to disk on a background thread.
 */
class ExpenseRepository(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _data = MutableStateFlow(Store.load(context))
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun mutate(transform: (AppData) -> AppData) {
        val next = transform(_data.value)
        _data.value = next
        scope.launch { Store.save(context, next) }
    }

    fun addExpense(
        amountCents: Long,
        category: Category,
        note: String,
        date: LocalDate,
        userId: Int
    ) {
        val expense = Expense(
            id = UUID.randomUUID().toString(),
            amountCents = amountCents,
            category = category,
            note = note.trim(),
            date = date,
            userId = if (userId == 2) 2 else 1
        )
        mutate { it.copy(expenses = it.expenses + expense) }
    }

    fun updateExpense(updated: Expense) {
        mutate { app ->
            app.copy(expenses = app.expenses.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteExpense(id: String) {
        mutate { app -> app.copy(expenses = app.expenses.filterNot { it.id == id }) }
    }

    fun updateSettings(settings: Settings) {
        mutate { it.copy(settings = settings) }
    }

    // ---------- Shopping list ----------
    // Checking an item off writes a real Expense with a deterministic id
    // ("shop-<itemId>"), so the budget totals move with no double counting.

    private fun linkedExpenseId(itemId: String) = "shop-$itemId"

    fun addShoppingItem(name: String, priceCents: Long, quantity: Int) {
        if (name.isBlank() || priceCents <= 0L) return
        val item = ShoppingItem(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            priceCents = priceCents,
            quantity = quantity.coerceIn(1, 999),
            checked = false
        )
        mutate { it.copy(shopping = it.shopping.copy(items = it.shopping.items + item)) }
    }

    fun toggleShoppingItem(itemId: String, userId: Int) {
        mutate { app ->
            val items = app.shopping.items.map {
                if (it.id == itemId) {
                    if (it.checked) it.copy(checked = false, paidByUserId = null)
                    else it.copy(checked = true, paidByUserId = if (userId == 2) 2 else 1)
                } else it
            }
            val item = items.firstOrNull { it.id == itemId } ?: return@mutate app
            val expenseId = linkedExpenseId(item.id)
            val expenses = if (item.checked) {
                val existing = app.expenses.firstOrNull { it.id == expenseId }
                val entry = existing?.copy(
                    amountCents = item.lineTotalCents,
                    note = item.expenseNote(),
                    userId = item.paidByUserId ?: userId
                ) ?: Expense(
                    id = expenseId,
                    amountCents = item.lineTotalCents,
                    category = Category.GROCERIES,
                    note = item.expenseNote(),
                    date = LocalDate.now(),
                    userId = item.paidByUserId ?: if (userId == 2) 2 else 1
                )
                app.expenses.filterNot { it.id == expenseId } + entry
            } else {
                app.expenses.filterNot { it.id == expenseId }
            }
            app.copy(shopping = app.shopping.copy(items = items), expenses = expenses)
        }
    }

    fun updateShoppingItem(updated: ShoppingItem) {
        mutate { app ->
            val items = app.shopping.items.map { if (it.id == updated.id) updated else it }
            val expenseId = linkedExpenseId(updated.id)
            val expenses = if (updated.checked) {
                app.expenses.map {
                    if (it.id == expenseId) {
                        it.copy(amountCents = updated.lineTotalCents, note = updated.expenseNote())
                    } else it
                }
            } else {
                app.expenses.filterNot { it.id == expenseId }
            }
            app.copy(shopping = app.shopping.copy(items = items), expenses = expenses)
        }
    }

    fun deleteShoppingItem(itemId: String) {
        mutate { app ->
            app.copy(
                shopping = app.shopping.copy(items = app.shopping.items.filterNot { it.id == itemId }),
                expenses = app.expenses.filterNot { it.id == linkedExpenseId(itemId) }
            )
        }
    }

    /**
     * Turns everything ticked into a receipt in History, removes those items from
     * the live list (un-ticked ones carry over), and leaves the expenses alone —
     * the money was already spent.
     */
    fun finishTrip() {
        mutate { app ->
            val bought = app.shopping.items.filter { it.checked }
            if (bought.isEmpty()) return@mutate app
            val receipt = Receipt(
                id = UUID.randomUUID().toString(),
                finishedOn = LocalDate.now(),
                items = bought.map { item ->
                    ReceiptItem(
                        name = item.name,
                        quantity = item.quantity,
                        unitPriceCents = item.priceCents,
                        userId = item.paidByUserId ?: 1
                    )
                }
            )
            app.copy(
                shopping = app.shopping.copy(items = app.shopping.items.filterNot { it.checked }),
                receipts = listOf(receipt) + app.receipts
            )
        }
    }

    fun deleteReceipt(receiptId: String) {
        mutate { app -> app.copy(receipts = app.receipts.filterNot { it.id == receiptId }) }
    }
}

/** "Rice 5kg ×2" when there is more than one unit. */
private fun ShoppingItem.expenseNote(): String =
    if (quantity > 1) "$name ×$quantity" else name
