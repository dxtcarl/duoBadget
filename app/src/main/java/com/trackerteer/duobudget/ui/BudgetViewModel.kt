package com.trackerteer.duobudget.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.trackerteer.duobudget.data.AppData
import com.trackerteer.duobudget.data.Expense
import com.trackerteer.duobudget.data.ExpenseRepository
import com.trackerteer.duobudget.data.PeriodMode
import com.trackerteer.duobudget.data.Settings
import com.trackerteer.duobudget.data.ShoppingItem
import com.trackerteer.duobudget.data.shiftAnchor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/** Which screen is showing. */
enum class AppScreen { BUDGET, SHOPPING, HISTORY }

/**
 * Holds the state that is not stored on disk: which screen is open, which
 * period you are looking at, and which of the two users is "active" (the
 * default payer on new expenses and on checked shopping items).
 */
class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ExpenseRepository(application)

    val data: StateFlow<AppData> = repository.data

    private val _screen = MutableStateFlow(AppScreen.BUDGET)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _activeUser = MutableStateFlow(1)
    val activeUser: StateFlow<Int> = _activeUser.asStateFlow()

    private val _anchor = MutableStateFlow(LocalDate.now())
    val anchor: StateFlow<LocalDate> = _anchor.asStateFlow()

    fun navigateTo(screen: AppScreen) {
        _screen.value = screen
    }

    fun setActiveUser(userId: Int) {
        _activeUser.value = if (userId == 2) 2 else 1
    }

    fun jumpPeriod(steps: Int, mode: PeriodMode) {
        _anchor.value = shiftAnchor(_anchor.value, mode, steps)
    }

    fun goToToday() {
        _anchor.value = LocalDate.now()
    }

    fun addExpense(
        amountCents: Long,
        category: com.trackerteer.duobudget.data.Category,
        note: String,
        date: LocalDate,
        userId: Int
    ) = repository.addExpense(amountCents, category, note, date, userId)

    fun updateExpense(expense: Expense) = repository.updateExpense(expense)

    fun deleteExpense(id: String) = repository.deleteExpense(id)

    fun saveSettings(settings: Settings) = repository.updateSettings(settings)

    // ---------- Shopping list ----------

    fun addShoppingItem(name: String, priceCents: Long, quantity: Int) =
        repository.addShoppingItem(name, priceCents, quantity)

    /** Check/uncheck: a checked item becomes a real expense paid by the active user. */
    fun toggleShoppingItem(itemId: String) =
        repository.toggleShoppingItem(itemId, _activeUser.value)

    fun updateShoppingItem(item: ShoppingItem) = repository.updateShoppingItem(item)

    fun deleteShoppingItem(itemId: String) = repository.deleteShoppingItem(itemId)

    /** Finish the trip: ticked items become a receipt in History. */
    fun finishTrip() = repository.finishTrip()

    fun deleteReceipt(receiptId: String) = repository.deleteReceipt(receiptId)
}
