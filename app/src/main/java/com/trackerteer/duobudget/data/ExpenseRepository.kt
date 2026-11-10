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

    fun addShoppingItem(name: String, priceCents: Long) {
        if (name.isBlank() || priceCents <= 0L) return
        val item = ShoppingItem(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            priceCents = priceCents,
            checked = false
        )
        mutate { it.copy(shopping = it.shopping.copy(items = it.shopping.items + item)) }
    }

    fun toggleShoppingItem(itemId: String, userId: Int) {
        mutate { app ->
            val items = app.shopping.items.map { if (it.id == itemId) it.copy(checked = !it.checked) else it }
            val item = items.firstOrNull { it.id == itemId } ?: return@mutate app
            val expenseId = linkedExpenseId(item.id)
            val expenses = if (item.checked) {
                val existing = app.expenses.firstOrNull { it.id == expenseId }
                val entry = existing?.copy(amountCents = item.priceCents, note = item.name)
                    ?: Expense(
                        id = expenseId,
                        amountCents = item.priceCents,
                        category = Category.GROCERIES,
                        note = item.name,
                        date = LocalDate.now(),
                        userId = if (userId == 2) 2 else 1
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
                    if (it.id == expenseId) it.copy(amountCents = updated.priceCents, note = updated.name) else it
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

    /** Fresh list. Items already bought stay in the expense ledger. */
    fun startNewTrip() {
        // Only the list is cleared: every expense (including ones created by
        // ticking items) is real money spent, so it stays in the budget.
        mutate { app -> app.copy(shopping = ShoppingList()) }
    }
}
