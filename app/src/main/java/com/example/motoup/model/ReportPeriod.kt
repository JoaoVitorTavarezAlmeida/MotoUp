package com.example.motoup.model

import java.util.Calendar

typealias ReportPeriod = PeriodFilterType

enum class PeriodFilterType(val label: String) {
    TODAY("Hoje"),
    LAST_7_DAYS("Ultimos 7 dias"),
    LAST_15_DAYS("Ultimos 15 dias"),
    LAST_30_DAYS("Ultimos 30 dias"),
    WEEKLY("Semanal"),
    MONTHLY("Mensal"),
    CUSTOM("Personalizado"),
}

data class PeriodFilter(
    val type: PeriodFilterType = PeriodFilterType.TODAY,
    val startDate: Long = 0L,
    val endDate: Long = 0L,
) {
    val label: String
        get() = type.label
}

data class DateRange(
    val startMillis: Long,
    val endMillis: Long,
)

fun getDateRange(filter: PeriodFilter, nowMillis: Long = System.currentTimeMillis()): DateRange {
    if (filter.type == PeriodFilterType.CUSTOM && filter.startDate > 0L && filter.endDate > 0L) {
        val start = startOfDay(filter.startDate)
        val end = startOfDay(filter.endDate).apply { add(Calendar.DAY_OF_YEAR, 1) }
        return if (end.timeInMillis > start.timeInMillis) {
            DateRange(startMillis = start.timeInMillis, endMillis = end.timeInMillis)
        } else {
            DateRange(startMillis = end.timeInMillis, endMillis = start.apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis)
        }
    }

    val todayStart = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val end = (todayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val start = (todayStart.clone() as Calendar).apply {
        when (filter.type) {
            PeriodFilterType.TODAY -> Unit
            PeriodFilterType.LAST_7_DAYS -> add(Calendar.DAY_OF_YEAR, -6)
            PeriodFilterType.LAST_15_DAYS -> add(Calendar.DAY_OF_YEAR, -14)
            PeriodFilterType.LAST_30_DAYS -> add(Calendar.DAY_OF_YEAR, -29)
            PeriodFilterType.WEEKLY -> {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            PeriodFilterType.MONTHLY -> set(Calendar.DAY_OF_MONTH, 1)
            PeriodFilterType.CUSTOM -> Unit
        }
    }
    return DateRange(startMillis = start.timeInMillis, endMillis = end.timeInMillis)
}

fun getDateRange(period: PeriodFilterType, nowMillis: Long = System.currentTimeMillis()): DateRange =
    getDateRange(PeriodFilter(type = period), nowMillis)

fun defaultPeriodFilter(type: PeriodFilterType = PeriodFilterType.TODAY, nowMillis: Long = System.currentTimeMillis()): PeriodFilter {
    val range = getDateRange(type, nowMillis)
    return PeriodFilter(type = type, startDate = range.startMillis, endDate = inclusiveEndDate(range.endMillis))
}

fun inclusiveEndDate(exclusiveEndMillis: Long): Long =
    startOfDay(exclusiveEndMillis).apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis

private fun startOfDay(millis: Long): Calendar =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
