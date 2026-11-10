package com.trackerteer.duobudget.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A budget window: an inclusive range of days that money is counted against.
 *
 * MONTHLY      -> the 1st to the last day of one month
 * SEMI_MONTHLY -> the 1st-15th, then the 16th to the last day
 */
data class BudgetPeriod(val start: LocalDate, val end: LocalDate) {

    operator fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(end)

    val dayCount: Int get() = (end.toEpochDay() - start.toEpochDay()).toInt() + 1

    /** e.g. "Nov 1 – 15" or "Nov 1 – 30" or "November 2026" */
    fun label(mode: PeriodMode): String =
        if (mode == PeriodMode.MONTHLY) {
            start.format(MONTH_YEAR_FORMAT)
        } else {
            val sameMonth = start.month == end.month
            if (sameMonth) {
                "${start.format(MONTH_FORMAT)} ${start.dayOfMonth} – ${end.dayOfMonth}"
            } else {
                "${start.format(MONTH_DAY_FORMAT)} – ${end.format(MONTH_DAY_FORMAT)}"
            }
        }

    fun rangeLabel(): String = "$start – $end"

    companion object {
        val MONTH_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)
        val MONTH_YEAR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
        val MONTH_DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    }
}

/** Which window does [date] fall into? */
fun periodFor(date: LocalDate, mode: PeriodMode): BudgetPeriod {
    val month = YearMonth.from(date)
    return when (mode) {
        PeriodMode.MONTHLY -> BudgetPeriod(month.atDay(1), month.atEndOfMonth())
        PeriodMode.SEMI_MONTHLY -> if (date.dayOfMonth <= 15) {
            BudgetPeriod(month.atDay(1), month.atDay(15))
        } else {
            BudgetPeriod(month.atDay(16), month.atEndOfMonth())
        }
    }
}

/**
 * Move the anchor date by [steps] whole periods, then the caller recomputes
 * the window with [periodFor]. 15 days is exactly one half-month step.
 */
fun shiftAnchor(anchor: LocalDate, mode: PeriodMode, steps: Int): LocalDate =
    when (mode) {
        PeriodMode.MONTHLY -> anchor.plusMonths(steps.toLong())
        PeriodMode.SEMI_MONTHLY -> anchor.plusDays(15L * steps)
    }

/** Budget for one window: the full monthly budget, or half of it per half-month. */
fun Settings.budgetFor(mode: PeriodMode): Long =
    if (mode == PeriodMode.MONTHLY) monthlyBudgetCents else monthlyBudgetCents / 2

/** "Today", "Yesterday", or "Mon, Nov 10" for the day headers. */
fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }
}
