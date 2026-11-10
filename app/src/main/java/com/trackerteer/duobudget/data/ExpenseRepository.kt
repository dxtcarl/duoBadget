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
}
