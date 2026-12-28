package app.zornslemma.mypricelog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class QuantityTest {
    private val delta = 1e-9

    @Test
    fun addingSameQuantityTypeAddsInFirstUnit() {
        val total = Quantity(500.0, MeasurementUnit.G) + Quantity(500.0, MeasurementUnit.G)
        assertEquals(1000.0, total.value, delta)
        assertEquals(MeasurementUnit.G, total.unit)
    }

    @Test
    fun addingDifferentUnitsConvertsToFirstUnit() {
        // 1 kg + 500 g should be 1.5 kg, expressed in the left-hand operand's unit.
        val total = Quantity(1.0, MeasurementUnit.KG) + Quantity(500.0, MeasurementUnit.G)
        assertEquals(1.5, total.value, delta)
        assertEquals(MeasurementUnit.KG, total.unit)
    }

    @Test
    fun addingDifferentQuantityTypesThrows() {
        val weight = Quantity(1.0, MeasurementUnit.KG)
        val volume = Quantity(1.0, MeasurementUnit.ML)
        assertThrows(IllegalArgumentException::class.java) { weight + volume }
    }

    @Test
    fun toSameQuantityTypeConvertsCorrectly() {
        assertEquals(1000.0, Quantity(1.0, MeasurementUnit.KG).to(MeasurementUnit.G).value, delta)
        assertEquals(1.0, Quantity(1000.0, MeasurementUnit.G).to(MeasurementUnit.KG).value, delta)
        assertEquals(1000.0, Quantity(1.0, MeasurementUnit.L).to(MeasurementUnit.ML).value, delta)
    }

    @Test
    fun toImperialWeightUsesCorrectBaseFactor() {
        // 1 lb is 453.59237 g by definition.
        assertEquals(
            453.59237,
            Quantity(1.0, MeasurementUnit.LB).to(MeasurementUnit.G).value,
            delta,
        )
    }

    @Test
    fun toDifferentQuantityTypeThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            Quantity(1.0, MeasurementUnit.KG).to(MeasurementUnit.ML)
        }
    }

    @Test
    fun imperialAndUsCustomaryVolumesDiffer() {
        // The two gallon definitions must not be conflated.
        assertEquals(
            4546.09,
            Quantity(1.0, MeasurementUnit.IMPERIAL_GAL).to(MeasurementUnit.ML).value,
            delta,
        )
        assertEquals(
            3785.411784,
            Quantity(1.0, MeasurementUnit.US_CUSTOMARY_GAL).to(MeasurementUnit.ML).value,
            delta,
        )
    }

    @Test
    fun asValueConvertsToRequestedUnit() {
        assertEquals(1000.0, Quantity(1.0, MeasurementUnit.KG).asValue(MeasurementUnit.G), delta)
    }

    @Test
    fun roundTripThroughAnotherUnitIsStable() {
        val original = Quantity(2.0, MeasurementUnit.LB)
        val roundTripped = original.to(MeasurementUnit.G).to(MeasurementUnit.LB)
        assertEquals(original.value, roundTripped.value, 1e-6)
        assertEquals(original.unit, roundTripped.unit)
    }
}
