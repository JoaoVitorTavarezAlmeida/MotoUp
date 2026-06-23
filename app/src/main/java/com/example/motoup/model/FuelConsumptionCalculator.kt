package com.example.motoup.model

data class FuelConsumptionUpdate(
    val recordId: Long,
    val averageKmPerLiter: Double?,
    val costPerKmCents: Long?,
    val calculatedDistanceKm: Long?,
    val litersUsedInCalculationMilli: Long?,
    val previousFuelRecordId: Long?,
    val isConsumptionCalculated: Boolean,
)

object FuelConsumptionCalculator {
    fun recalculate(records: List<FuelRecord>): List<FuelConsumptionUpdate> {
        val ordered = records.sortedWith(compareBy<FuelRecord> { it.currentKm }.thenBy { it.createdAtMillis }.thenBy { it.id })
        return ordered.mapIndexed { index, current ->
            if (index == 0) {
                current.emptyUpdate()
            } else {
                val previous = ordered[index - 1]
                val distance = current.currentKm - previous.currentKm
                val litersUsed = previous.litersMilli
                if (distance > 0 && litersUsed > 0L) {
                    FuelConsumptionUpdate(
                        recordId = current.id,
                        averageKmPerLiter = distance / (litersUsed / 1000.0),
                        costPerKmCents = previous.totalCents / distance,
                        calculatedDistanceKm = distance,
                        litersUsedInCalculationMilli = litersUsed,
                        previousFuelRecordId = previous.id.takeIf { it > 0L },
                        isConsumptionCalculated = true,
                    )
                } else {
                    current.emptyUpdate(previous.id.takeIf { it > 0L })
                }
            }
        }
    }

    private fun FuelRecord.emptyUpdate(previousId: Long? = null): FuelConsumptionUpdate =
        FuelConsumptionUpdate(
            recordId = id,
            averageKmPerLiter = null,
            costPerKmCents = null,
            calculatedDistanceKm = null,
            litersUsedInCalculationMilli = null,
            previousFuelRecordId = previousId,
            isConsumptionCalculated = false,
        )
}
