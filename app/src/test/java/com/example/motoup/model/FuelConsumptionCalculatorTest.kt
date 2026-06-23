package com.example.motoup.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelConsumptionCalculatorTest {
    @Test
    fun firstFuelRecordDoesNotCalculateAverage() {
        val updates = FuelConsumptionCalculator.recalculate(listOf(fuel(id = 1, km = 1000, liters = 10_000)))

        assertEquals(1, updates.size)
        assertFalse(updates[0].isConsumptionCalculated)
        assertNull(updates[0].averageKmPerLiter)
    }

    @Test
    fun secondFuelRecordUsesPreviousLiters() {
        val updates = FuelConsumptionCalculator.recalculate(
            listOf(
                fuel(id = 1, km = 1000, liters = 10_000),
                fuel(id = 2, km = 1300, liters = 8_000),
            )
        )

        val second = updates.single { it.recordId == 2L }
        assertTrue(second.isConsumptionCalculated)
        assertEquals(300L, second.calculatedDistanceKm)
        assertEquals(10_000L, second.litersUsedInCalculationMilli)
        assertEquals(30.0, second.averageKmPerLiter!!, 0.001)
    }

    @Test
    fun thirdFuelRecordUsesSecondFuelLiters() {
        val updates = FuelConsumptionCalculator.recalculate(
            listOf(
                fuel(id = 1, km = 1000, liters = 10_000),
                fuel(id = 2, km = 1300, liters = 8_000),
                fuel(id = 3, km = 1550, liters = 9_000),
            )
        )

        val third = updates.single { it.recordId == 3L }
        assertTrue(third.isConsumptionCalculated)
        assertEquals(250L, third.calculatedDistanceKm)
        assertEquals(8_000L, third.litersUsedInCalculationMilli)
        assertEquals(31.25, third.averageKmPerLiter!!, 0.001)
    }

    @Test
    fun doesNotCalculateWhenCurrentKmIsNotGreaterThanPreviousKm() {
        val updates = FuelConsumptionCalculator.recalculate(
            listOf(
                fuel(id = 1, km = 1000, liters = 10_000),
                fuel(id = 2, km = 1000, liters = 8_000),
            )
        )

        val second = updates.single { it.recordId == 2L }
        assertFalse(second.isConsumptionCalculated)
        assertNull(second.averageKmPerLiter)
    }

    @Test
    fun recalculatesNextRecordWhenPreviousFuelLitersChange() {
        val updates = FuelConsumptionCalculator.recalculate(
            listOf(
                fuel(id = 1, km = 1000, liters = 12_000),
                fuel(id = 2, km = 1300, liters = 8_000),
            )
        )

        val second = updates.single { it.recordId == 2L }
        assertEquals(12_000L, second.litersUsedInCalculationMilli)
        assertEquals(25.0, second.averageKmPerLiter!!, 0.001)
    }

    private fun fuel(id: Long, km: Long, liters: Long): FuelRecord =
        FuelRecord(
            id = id,
            currentKm = km,
            litersMilli = liters,
            totalCents = liters / 1000 * 5_00L,
            fuelType = "Gasolina",
            station = "",
            note = "",
            createdAtMillis = id,
            averageKmPerLiter = null,
            costPerKmCents = null,
            transactionId = null,
        )
}
