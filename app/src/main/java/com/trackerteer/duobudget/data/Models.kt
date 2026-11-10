package com.trackerteer.duobudget.data

import java.time.LocalDate

/**
 * The spending categories this app understands.
 *
 * `essential = true` means "needed to live" (food, bills, transport, health).
 * The summary card uses this flag to show how much of the budget went to
 * essentials versus extras.
 */
enum class Category(
    val label: String,
    val emoji: String,
    val essential: Boolean,
    val colorHex: Long
) {
    GROCERIES("Groceries", "\uD83D\uDED2", true, 0xFF2E9E6B),
    FOOD("Food & drinks", "\uD83C\uDF5A", true, 0xFFE8892B),
    BILLS("Bills & utilities", "\uD83D\uDCA1", true, 0xFF4C6FDE),
    TRANSPORT("Transport", "\uD83D\uDE8C", true, 0xFF5AA8C9),
    HOUSEHOLD("Household", "\uD83E\uDDF4", true, 0xFFB07CD6),
    HEALTH("Health", "\uD83D\uDC8A", true, 0xFFE05C7B),
    SCHOOL("School / work", "\uD83D\uDCDA", false, 0xFF8D7B54),
    OTHER("Other", "\uD83D\uDCE6", false, 0xFF8A9A95)
}

/**
 * One spending record. Amounts are stored in CENTAVOS (Long), never as Double,
 * so money math never drifts (₱250.50 is stored as 25050).
 */
data class Expense(
    val id: String,
    val amountCents: Long,
    val category: Category,
    val note: String,
    val date: LocalDate,
    val userId: Int
)

enum class PeriodMode(val label: String, val shortLabel: String) {
    MONTHLY("Whole month", "Monthly"),
    SEMI_MONTHLY("Twice a month", "Half-month")
}

/**
 * App-wide settings. Exactly two users exist by design (this is a two-person
 * budget), so the names live here instead of in a users table.
 */
data class Settings(
    val mode: PeriodMode = PeriodMode.SEMI_MONTHLY,
    val monthlyBudgetCents: Long = 0L,
    val user1Name: String = "User 1",
    val user2Name: String = "User 2"
) {
    fun nameOf(userId: Int): String = if (userId == 1) user1Name else user2Name
    fun initialOf(userId: Int): String = nameOf(userId).trim().take(1).uppercase().ifEmpty { "?" }
}

/**
 * One grocery run. Items go in one by one; checking an item off records it as a
 * real expense (so the budget total drops automatically).
 */
data class ShoppingItem(
    val id: String,
    val name: String,
    val priceCents: Long,
    val checked: Boolean = false
)

data class ShoppingList(val items: List<ShoppingItem> = emptyList()) {
    val toBuyCents: Long get() = items.filterNot { it.checked }.sumOf { it.priceCents }
    val boughtCents: Long get() = items.filter { it.checked }.sumOf { it.priceCents }
    val totalCents: Long get() = items.sumOf { it.priceCents }
}

/** Everything the app owns. Saved as one JSON file on the device. */
data class AppData(
    val settings: Settings = Settings(),
    val expenses: List<Expense> = emptyList(),
    val shopping: ShoppingList = ShoppingList()
)
