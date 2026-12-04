package com.example.wisespend.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object MoneyFormat {
    private val currency: NumberFormat = NumberFormat.getCurrencyInstance(Locale.US)

    fun format(amount: Long): String = currency.format(amount)

    fun formatSigned(amount: Long, isExpense: Boolean): String {
        val prefix = if (isExpense) "−" else "+"
        return prefix + currency.format(amount)
    }
}

object DateFormatters {
    private val full = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val short = SimpleDateFormat("MMM d", Locale.getDefault())
    private val monthYear = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    fun full(millis: Long): String = full.format(Date(millis))
    fun short(millis: Long): String = short.format(Date(millis))
    fun monthYear(month: Int, year: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYear.format(cal.time)
    }
}

object DateRanges {
    fun currentMonthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        return start to cal.timeInMillis
    }

    fun monthRange(month: Int, year: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        return start to cal.timeInMillis
    }
}
