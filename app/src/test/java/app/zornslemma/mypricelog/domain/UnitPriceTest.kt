package app.zornslemma.mypricelog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitPriceTest {
    private val delta = 1e-9

    @Test
    fun calculateDividesPriceByCountAndQuantityInBaseUnit() {
        // 2.00 for 1 x 500 g -> 0.004 per gram (base unit for weight).
        val unitPrice = UnitPrice.calculate(2.0, 1, Quantity(500.0, MeasurementUnit.G))
        assertEquals(MeasurementUnit.G, unitPrice.denominator)
        assertEquals(0.004, unitPrice.numerator, delta)
    }

    @Test
    fun calculateWithExplicitDenominatorUsesThatUnit() {
        // Same price, but expressed per kg: 2.00 / 0.5 kg = 4.00 per kg.
        val unitPrice =
            UnitPrice.calculate(
                2.0,
                1,
                Quantity(500.0, MeasurementUnit.G),
                denominator = MeasurementUnit.KG,
            )
        assertEquals(MeasurementUnit.KG, unitPrice.denominator)
        assertEquals(4.0, unitPrice.numerator, delta)
    }

    @Test
    fun calculateWithZeroCountThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            UnitPrice.calculate(2.0, 0, Quantity(500.0, MeasurementUnit.G))
        }
    }

    @Test
    fun withDenominatorPreservesActualUnitPrice() {
        val perGram = UnitPrice.calculate(2.0, 1, Quantity(500.0, MeasurementUnit.G))
        val perKg = perGram.withDenominator(MeasurementUnit.KG)
        assertEquals(MeasurementUnit.KG, perKg.denominator)
        // 0.004 per g is 4.00 per kg.
        assertEquals(4.0, perKg.numerator, delta)
    }

    @Test
    fun withDifferentQuantityTypeDenominatorThrows() {
        val weightPrice = UnitPrice.calculate(2.0, 1, Quantity(500.0, MeasurementUnit.G))
        assertThrows(IllegalArgumentException::class.java) {
            weightPrice.withDenominator(MeasurementUnit.ML)
        }
    }

    @Test
    fun compareToOrdersAcrossUnitsOfSameQuantityType() {
        // 1.00 per kg is cheaper than 1.00 per 100 g.
        val perKg = UnitPrice(1.0, MeasurementUnit.KG)
        val per100g = UnitPrice(1.0, MeasurementUnit.G100)
        assertTrue(perKg < per100g)
        assertTrue(per100g > perKg)
    }

    @Test
    fun compareToAcrossQuantityTypesThrows() {
        val weightPrice = UnitPrice(1.0, MeasurementUnit.KG)
        val volumePrice = UnitPrice(1.0, MeasurementUnit.L)
        assertThrows(IllegalArgumentException::class.java) { weightPrice.compareTo(volumePrice) }
    }
}
