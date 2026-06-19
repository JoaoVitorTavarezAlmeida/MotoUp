package com.example.motoup.model

sealed interface MaintenanceHistoryItem {
    val id: Long
    val createdAtMillis: Long

    data class Fuel(val record: FuelRecord) : MaintenanceHistoryItem {
        override val id: Long = record.id
        override val createdAtMillis: Long = record.createdAtMillis
    }

    data class Service(val record: MaintenanceRecord) : MaintenanceHistoryItem {
        override val id: Long = record.id
        override val createdAtMillis: Long = record.createdAtMillis
    }
}
