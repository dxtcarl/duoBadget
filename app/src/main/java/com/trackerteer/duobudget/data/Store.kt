package com.trackerteer.duobudget.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/**
 * Persistence: the whole app state is one JSON file inside the app's private
 * folder (filesDir/duobudget.json). No server, no login, nothing leaves the
 * phone. Reads/writes are small (a few hundred expenses at most), so this is
 * plenty fast and keeps the project dependency-light.
 *
 * Writes are atomic: we write a .tmp file first, then rename it over the real
 * file, so a crash mid-write never leaves a half-written budget behind.
 */
object Store {

    private const val FILE_NAME = "duobudget.json"

    fun load(context: Context): AppData {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return AppData()
        return try {
            val root = JSONObject(file.readText())
            AppData(
                settings = readSettings(root.optJSONObject("settings")),
                expenses = readExpenses(root.optJSONArray("expenses")),
                shopping = readShopping(root.optJSONObject("shopping")),
                receipts = readReceipts(root.optJSONArray("receipts"))
            )
        } catch (e: Exception) {
            // A corrupted file must never crash the app: start clean instead.
            AppData()
        }
    }

    fun save(context: Context, data: AppData) {
        val json = JSONObject().apply {
            put("settings", JSONObject().apply {
                put("mode", data.settings.mode.name)
                put("monthlyBudgetCents", data.settings.monthlyBudgetCents)
                put("user1Name", data.settings.user1Name)
                put("user2Name", data.settings.user2Name)
            })
            put("expenses", JSONArray().apply {
                data.expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("amountCents", e.amountCents)
                        put("category", e.category.name)
                        put("note", e.note)
                        put("date", e.date.toString())
                        put("userId", e.userId)
                    })
                }
            })
            put("shopping", JSONObject().apply {
                put("items", JSONArray().apply {
                    data.shopping.items.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("name", item.name)
                            put("priceCents", item.priceCents)
                            put("quantity", item.quantity)
                            put("checked", item.checked)
                            item.paidByUserId?.let { put("paidByUserId", it) }
                        })
                    }
                })
            })
            put("receipts", JSONArray().apply {
                data.receipts.forEach { receipt ->
                    put(JSONObject().apply {
                        put("id", receipt.id)
                        put("finishedOn", receipt.finishedOn.toString())
                        put("items", JSONArray().apply {
                            receipt.items.forEach { line ->
                                put(JSONObject().apply {
                                    put("name", line.name)
                                    put("quantity", line.quantity)
                                    put("unitPriceCents", line.unitPriceCents)
                                    put("userId", line.userId)
                                })
                            }
                        })
                    })
                }
            })
        }
        val file = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        tmp.writeText(json.toString())
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    private fun readSettings(obj: JSONObject?): Settings {
        if (obj == null) return Settings()
        return Settings(
            mode = runCatching { PeriodMode.valueOf(obj.optString("mode", "SEMI_MONTHLY")) }
                .getOrDefault(PeriodMode.SEMI_MONTHLY),
            monthlyBudgetCents = obj.optLong("monthlyBudgetCents", 0L),
            user1Name = obj.optString("user1Name", "User 1").ifBlank { "User 1" },
            user2Name = obj.optString("user2Name", "User 2").ifBlank { "User 2" }
        )
    }

    private fun readShopping(obj: JSONObject?): ShoppingList {
        val array = obj?.optJSONArray("items") ?: return ShoppingList()
        val items = mutableListOf<ShoppingItem>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val name = o.optString("name", "").trim()
            val price = o.optLong("priceCents", 0L)
            if (name.isEmpty() || price <= 0L) continue
            items += ShoppingItem(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                name = name,
                priceCents = price,
                quantity = o.optInt("quantity", 1).coerceIn(1, 999),
                checked = o.optBoolean("checked", false),
                paidByUserId = if (o.has("paidByUserId")) o.optInt("paidByUserId", 1) else null
            )
        }
        return ShoppingList(items)
    }

    private fun readReceipts(array: JSONArray?): List<Receipt> {
        if (array == null) return emptyList()
        val out = mutableListOf<Receipt>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val date = runCatching { LocalDate.parse(o.optString("finishedOn")) }.getOrNull() ?: continue
            val linesArray = o.optJSONArray("items") ?: JSONArray()
            val lines = mutableListOf<ReceiptItem>()
            for (j in 0 until linesArray.length()) {
                val line = linesArray.optJSONObject(j) ?: continue
                val lineName = line.optString("name", "").trim()
                val price = line.optLong("unitPriceCents", 0L)
                if (lineName.isEmpty() || price <= 0L) continue
                lines += ReceiptItem(
                    name = lineName,
                    quantity = line.optInt("quantity", 1).coerceIn(1, 999),
                    unitPriceCents = price,
                    userId = if (line.optInt("userId", 1) == 2) 2 else 1
                )
            }
            if (lines.isEmpty()) continue
            out += Receipt(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                finishedOn = date,
                items = lines
            )
        }
        return out.sortedByDescending { it.finishedOn }
    }

    private fun readExpenses(array: JSONArray?): List<Expense> {
        if (array == null) return emptyList()
        val out = mutableListOf<Expense>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val category = runCatching { Category.valueOf(o.optString("category")) }
                .getOrDefault(Category.OTHER)
            val date = runCatching { LocalDate.parse(o.optString("date")) }
                .getOrNull() ?: continue
            val amount = o.optLong("amountCents", 0L)
            if (amount <= 0L) continue
            out += Expense(
                id = o.optString("id"),
                amountCents = amount,
                category = category,
                note = o.optString("note", ""),
                date = date,
                userId = if (o.optInt("userId", 1) == 2) 2 else 1
            )
        }
        return out
    }
}
