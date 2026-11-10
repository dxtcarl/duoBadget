package com.trackerteer.duobudget.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.trackerteer.duobudget.data.AppData
import com.trackerteer.duobudget.data.Expense
import com.trackerteer.duobudget.data.ExpenseRepository
import com.trackerteer.duobudget.data.PeriodMode
import com.trackerteer.duobudget.data.Settings
import com.trackerteer.duobudget.data.shiftAnchor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Holds the state that is not stored on disk: which period you are looking at
 * and which of the two users is "active" (the default payer on new expenses).
 */
class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ExpenseRepository(application)

    val data: StateFlow<AppData> = repository.data

    private val _activeUser = MutableStateFlow(1)
    val activeUser: StateFlow<Int> = _activeUser.asStateFlow()

    private val _anchor = MutableStateFlow(LocalDate.now())
    val anchor: StateFlow<LocalDate> = _anchor.asStateFlow()

    fun setActiveUser(userId: Int) {
        _activeUser.value = if (userId == 2) 2 else 1
    }

    fun jumpPeriod(steps: Int, mode: PeriodMode) {
        _anchor.value = shiftAnchor(_anchor.value, mode, steps)
    }

    fun goToToday() {
        _anchor.value = LocalDate.now()
    }

    fun addExpense(amountCents: Long, category: com.trackerteer.duobudget.data.Category, note: String, date: LocalDate, userId: Int) =
        repository.addExpense(amountCents, category, note, date, userId)

    fun updateExpense(expense: Expense) = repository.updateExpense(expense)

    fun deleteExpense(id: String) = repository.deleteExpense(id)

    fun saveSettings(settings: Settings) = repository.updateSettings(settings)
}
