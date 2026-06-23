package com.example.motoup.model

data class FuelRecord(
    val id: Long = 0,
    val currentKm: Long,
    val litersMilli: Long,
    val totalCents: Long,
    val fuelType: String,
    val station: String,
    val note: String,
    val createdAtMillis: Long,
    val averageKmPerLiter: Double?,
    val costPerKmCents: Long?,
    val calculatedDistanceKm: Long? = null,
    val litersUsedInCalculationMilli: Long? = null,
    val previousFuelRecordId: Long? = null,
    val isConsumptionCalculated: Boolean = false,
    val transactionId: Long?,
)
