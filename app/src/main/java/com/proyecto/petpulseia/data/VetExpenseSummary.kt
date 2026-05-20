package com.proyecto.petpulseia.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthlyExpenseSummary(
    val monthLabel: String,
    val yearMonth: String,
    val total: Float,
    val count: Int,
    val byType: List<Pair<String, Float>>,
    val expenses: List<VetExpense>
)

object VetExpenseSummary {

    private val spanishLocale: Locale
        get() = Locale.forLanguageTag("es-CO").takeIf { it.language.isNotEmpty() } ?: Locale.getDefault()

    private val copFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(spanishLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }

    fun forMonth(expenses: List<VetExpense>, year: Int, month: Int): MonthlyExpenseSummary {
        val cal = Calendar.getInstance(Locale.getDefault())
        cal.set(year, month, 1, 0, 0, 0)
        val monthLabel = SimpleDateFormat("MMMM yyyy", spanishLocale).format(cal.time)
        val key = String.format(Locale.US, "%04d-%02d", year, month + 1)

        val filtered = expenses.filter { it.date.startsWith(key) }.sortedByDescending { it.date }
        val total = filtered.sumOf { it.amount.toDouble() }.toFloat()
        val byType = filtered
            .groupBy { it.type }
            .mapValues { (_, list) -> list.sumOf { it.amount.toDouble() }.toFloat() }
            .toList()
            .sortedByDescending { it.second }

        return MonthlyExpenseSummary(
            monthLabel = monthLabel.replaceFirstChar { it.titlecase(Locale.getDefault()) },
            yearMonth = key,
            total = total,
            count = filtered.size,
            byType = byType,
            expenses = filtered
        )
    }

    fun currentMonth(expenses: List<VetExpense>): MonthlyExpenseSummary {
        val cal = Calendar.getInstance(Locale.getDefault())
        return forMonth(expenses, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun formatAmount(amount: Float): String {
        return try {
            copFormat.format(amount.toDouble())
        } catch (_: Exception) {
            "$${String.format(Locale.US, "%,.0f", amount)}"
        }
    }

    /** Acepta 85000, 85.000, 85,000 o $85.000 */
    fun parseAmount(input: String): Float? {
        var s = input.trim()
            .replace("$", "")
            .replace(Regex("(?i)cop"), "")
            .replace(" ", "")
        if (s.isEmpty()) return null

        if (s.contains('.') && !s.contains(',')) {
            val parts = s.split('.')
            if (parts.size >= 2 && parts.last().length == 3 && parts.last().all { it.isDigit() }) {
                return s.replace(".", "").toFloatOrNull()
            }
        }
        if (s.contains(',')) {
            s = if (s.contains('.')) {
                s.replace(".", "").replace(",", ".")
            } else {
                s.replace(",", ".")
            }
        }
        return s.toFloatOrNull()
    }
}
