package com.example.motoup.model

import java.util.Calendar

enum class ReportPeriod(val label: String) {
    TODAY("Hoje"),
    LAST_7_DAYS("Ultimos 7 dias"),
    LAST_15_DAYS("Ultimos 15 dias"),
    LAST_30_DAYS("Ultimos 30 dias"),
    CURRENT_WEEK("Semanal"),
    CURRENT_MONTH("Mensal"),
}

data class DateRange(
    val startMillis: Long,
    val endMillis: Long,
)

fun getDateRange(period: ReportPeriod, nowMillis: Long = System.currentTimeMillis()): DateRange {
    val todayStart = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val end = (todayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val start = (todayStart.clone() as Calendar).apply {
        when (period) {
            ReportPeriod.TODAY -> Unit
            ReportPeriod.LAST_7_DAYS -> add(Calendar.DAY_OF_YEAR, -6)
            ReportPeriod.LAST_15_DAYS -> add(Calendar.DAY_OF_YEAR, -14)
            ReportPeriod.LAST_30_DAYS -> add(Calendar.DAY_OF_YEAR, -29)
            ReportPeriod.CURRENT_WEEK -> {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            ReportPeriod.CURRENT_MONTH -> set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    return DateRange(startMillis = start.timeInMillis, endMillis = end.timeInMillis)
}
