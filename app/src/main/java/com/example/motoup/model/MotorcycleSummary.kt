package com.example.motoup.model

data class MotorcycleSummary(
    val currentKm: Long = 0,
    val lastFuelCents: Long = 0,
    val estimatedAverageKmPerLiter: Double? = null,
    val averageCostPerKmCents: Long? = null,
    val totalMaintenanceCents: Long = 0,
    val totalFuelCents: Long = 0,
    val periodMaintenanceCents: Long = 0,
    val periodFuelCents: Long = 0,
    val registeredKm: Long = 0,
)
