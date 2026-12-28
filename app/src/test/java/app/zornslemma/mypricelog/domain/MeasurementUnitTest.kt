package app.zornslemma.mypricelog.domain

import app.zornslemma.mypricelog.data.DataSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MeasurementUnitTest {
    private fun dataSet(
        allowMetric: Boolean = true,
        allowImperial: Boolean = false,
        allowUSCustomary: Boolean = false,
    ) =
        DataSet(
            id = 1,
            name = "Test",
            currencyCode = "GBP",
            allowMetric = allowMetric,
            allowImperial = allowImperial,
            allowUSCustomary = allowUSCustomary,
            notes = "",
        )

    @Test
    fun baseUnitMatchesQuantityType() {
        assertEquals(MeasurementUnit.G, QuantityType.WEIGHT.baseUnit())
        assertEquals(MeasurementUnit.ML, QuantityType.VOLUME.baseUnit())
        assertEquals(MeasurementUnit.EACH, QuantityType.ITEM.baseUnit())
    }

    @Test
    fun relevantUnitFamiliesForMetricDataSet() {
        assertEquals(setOf(UnitFamily.METRIC, UnitFamily.ITEM), dataSet().getRelevantUnitFamilies())
    }

    @Test
    fun relevantUnitFamiliesRejectsImperialAndUsCustomaryTogether() {
        assertThrows(IllegalStateException::class.java) {
            dataSet(allowImperial = true, allowUSCustomary = true).getRelevantUnitFamilies()
        }
    }

    @Test
    fun relevantMeasurementUnitsFiltersByQuantityTypeAndDisplayOnly() {
        val metric = dataSet()
        // Non-display-only weight units for a metric data set: grams and kilograms.
        assertEquals(
            listOf(MeasurementUnit.G, MeasurementUnit.KG),
            metric.getRelevantMeasurementUnits(QuantityType.WEIGHT, includeDisplayOnly = false),
        )
        // Including display-only adds the 100 g unit.
        assertEquals(
            listOf(MeasurementUnit.G, MeasurementUnit.G100, MeasurementUnit.KG),
            metric.getRelevantMeasurementUnits(QuantityType.WEIGHT, includeDisplayOnly = true),
        )
    }

    @Test
    fun sameQuantityTypeAndUnitFamilyIncludesSelfAndStaysInFamily() {
        val metric = dataSet()
        val units =
            metric.getMeasurementUnitsOfSameQuantityTypeAndUnitFamily(
                MeasurementUnit.G,
                includeDisplayOnly = false,
            )
        assertEquals(listOf(MeasurementUnit.G, MeasurementUnit.KG), units)
        assertTrue(units.contains(MeasurementUnit.G))
    }

    @Test
    fun areDifferentUnitFamiliesDetectsFamilyMismatch() {
        assertTrue(areDifferentUnitFamilies(MeasurementUnit.G, MeasurementUnit.OZ))
        assertFalse(areDifferentUnitFamilies(MeasurementUnit.G, MeasurementUnit.KG))
    }
}
