package app.zornslemma.mypricelog.domain

import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.PriceHistory
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class SanitiseUnitsTest {
    private val delta = 1e-9

    private fun metricDataSet() =
        DataSet(
            id = 1,
            name = "Test",
            currencyCode = "GBP",
            allowMetric = true,
            allowImperial = false,
            allowUSCustomary = false,
            notes = "",
        )

    private fun price(quantity: Quantity, itemDefaultUnit: MeasurementUnit) =
        Price(
            id = 1,
            dataSetId = 1,
            itemId = 2,
            sourceId = 3,
            count = 1,
            price = 2.0,
            quantity = quantity,
            confirmedAt = Instant.now(),
            notes = "",
            modifiedAt = Instant.now(),
            itemDefaultUnit = itemDefaultUnit,
        )

    @Test
    fun priceInUnsupportedUnitIsConvertedToMetric() {
        val original = price(Quantity(1.0, MeasurementUnit.IMPERIAL_PINT), MeasurementUnit.ML)
        val result = metricDataSet().sanitisePriceUnits(listOf(original))

        assertEquals(1, result.size)
        assertEquals(MeasurementUnit.ML, result[0].quantity.unit)
        // 1 imperial pint is 568.26125 ml.
        assertEquals(568.26125, result[0].quantity.value, delta)
    }

    @Test
    fun priceInSupportedUnitIsLeftAlone() {
        val original = price(Quantity(500.0, MeasurementUnit.G), MeasurementUnit.G)
        val result = metricDataSet().sanitisePriceUnits(listOf(original))

        assertEquals(MeasurementUnit.G, result[0].quantity.unit)
        assertEquals(500.0, result[0].quantity.value, delta)
    }

    @Test
    fun itemDefaultUnitInUnsupportedFamilyIsConverted() {
        val item =
            Item(
                id = 2,
                dataSetId = 1,
                name = "Test item",
                defaultUnit = MeasurementUnit.OZ,
                allowMultipack = false,
                notes = "",
            )
        val result = metricDataSet().sanitiseItems(listOf(item))

        // Ounces are imperial/US customary, so the metric replacement for weight is grams.
        assertEquals(MeasurementUnit.G, result[0].defaultUnit)
    }

    @Test
    fun priceHistoryInUnsupportedUnitIsConverted() {
        val history =
            PriceHistory(
                id = 1,
                priceId = 1,
                dataSetId = 1,
                itemId = 2,
                sourceId = 3,
                price = 2.0,
                count = 1,
                quantityInBaseUnit = 568.26125,
                userUnit = MeasurementUnit.IMPERIAL_PINT,
                confirmedAt = Instant.now(),
                notes = "",
                modifiedAt = Instant.now(),
            )
        val result = metricDataSet().sanitisePriceHistoryUnits(listOf(history))

        // Only the unit is rewritten; the value is already stored in the metric base unit.
        assertEquals(MeasurementUnit.ML, result[0].userUnit)
        assertEquals(568.26125, result[0].quantityInBaseUnit, delta)
    }
}
