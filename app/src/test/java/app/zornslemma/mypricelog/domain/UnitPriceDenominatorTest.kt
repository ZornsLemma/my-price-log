package app.zornslemma.mypricelog.domain

import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.LoyaltyType
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.Source
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitPriceDenominatorTest {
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

    @Test
    fun friendlyDenominatorIsChosenFromSameFamily() {
        val dataSet = metricDataSet()
        val unitPrices =
            listOf(
                UnitPrice.calculate(2.0, 1, Quantity(500.0, MeasurementUnit.G)),
                UnitPrice.calculate(3.0, 1, Quantity(1.0, MeasurementUnit.KG)),
            )
        val chosen = calculateFriendlyUnitPriceDenominator(dataSet, MeasurementUnit.G, unitPrices)
        // Must be a metric weight unit from the same family as the preferred unit.
        assertTrue(chosen in setOf(MeasurementUnit.G, MeasurementUnit.G100, MeasurementUnit.KG))
        assertEquals(QuantityType.WEIGHT, chosen.quantityType)
    }

    @Test
    fun friendlyDenominatorRejectsEmptyList() {
        assertThrows(IllegalArgumentException::class.java) {
            calculateFriendlyUnitPriceDenominator(metricDataSet(), MeasurementUnit.G, emptyList())
        }
    }

    @Test
    fun autoDenominatorFallsBackWhenNoPrices() {
        // No data set and no prices: falls back to the item's default unit.
        val result =
            calculateAutoUnitPriceDenominator(
                dataSet = null,
                augmentedPriceList = emptyList(),
                price = null,
                item = null,
            )
        assertNull(result)
    }

    @Test
    fun autoDenominatorUsesPriceUnitAsFallbackWhenListEmpty() {
        val dataSet = metricDataSet()
        val price =
            Price(
                dataSetId = 1,
                itemId = 2,
                sourceId = 3,
                count = 1,
                price = 2.0,
                quantity = Quantity(1.0, MeasurementUnit.KG),
                confirmedAt = java.time.Instant.now(),
                notes = "",
                modifiedAt = java.time.Instant.now(),
                itemDefaultUnit = MeasurementUnit.KG,
            )
        val result =
            calculateAutoUnitPriceDenominator(
                dataSet = dataSet,
                augmentedPriceList = emptyList(),
                price = price,
                item = null,
            )
        // Empty list hits the fallback branch, which returns the price's unit.
        assertEquals(MeasurementUnit.KG, result)
    }

    private fun makePrice(price: Double, quantity: Quantity, itemDefaultUnit: MeasurementUnit) =
        Price(
            id = 1,
            dataSetId = 1,
            itemId = 2,
            sourceId = 3,
            count = 1,
            price = price,
            quantity = quantity,
            confirmedAt = Instant.now(),
            notes = "",
            modifiedAt = Instant.now(),
            itemDefaultUnit = itemDefaultUnit,
        )

    private fun source() =
        Source(
            id = 3,
            dataSetId = 1,
            name = "Test source",
            loyaltyType = LoyaltyType.NONE,
            loyaltyMultiplier = 1.0,
            notes = "",
        )

    private fun settings() =
        Settings(
            stalePriceThresholdDays = 30,
            ancientPriceThresholdDays = 180,
            annualInflationPercent = 5,
            minorUnitPriceEntry = false,
            shoppingListEnabled = true,
            shoppingListAddOpensEditDialog = true,
            sourceSelectionAcrossDataSets = false,
        )

    @Test
    fun friendlyDenominatorPrefersKilogramsForSmallPerGramPrice() {
        // £0.004 per g is £4 per kg, which reads as 4.0 (three significant figures).
        val chosen =
            calculateFriendlyUnitPriceDenominator(
                metricDataSet(),
                MeasurementUnit.G,
                listOf(UnitPrice(0.004, MeasurementUnit.G)),
            )
        assertEquals(MeasurementUnit.KG, chosen)
    }

    @Test
    fun friendlyDenominatorPrefers100GramsForMediumPerGramPrice() {
        // £0.04 per g would be £40 per kg, but 0.40 per 100 g reads better.
        val chosen =
            calculateFriendlyUnitPriceDenominator(
                metricDataSet(),
                MeasurementUnit.G,
                listOf(UnitPrice(0.04, MeasurementUnit.G)),
            )
        assertEquals(MeasurementUnit.G100, chosen)
    }

    @Test
    fun friendlyDenominatorPrefersGramsForHighPerGramPrice() {
        val chosen =
            calculateFriendlyUnitPriceDenominator(
                metricDataSet(),
                MeasurementUnit.G,
                listOf(UnitPrice(1.0, MeasurementUnit.G)),
            )
        assertEquals(MeasurementUnit.G, chosen)
    }

    @Test
    fun autoDenominatorUsesFriendlyDenominatorFromNonEmptyList() {
        val price = makePrice(0.004, Quantity(1.0, MeasurementUnit.G), MeasurementUnit.G)
        val augmented = AugmentedPrice.fromPrice(price, source(), settings())

        val chosen =
            calculateAutoUnitPriceDenominator(
                metricDataSet(),
                listOf(augmented),
                price,
                item = null,
            )
        assertEquals(MeasurementUnit.KG, chosen)
    }

    @Test
    fun autoDenominatorFallsBackToItemDefaultUnitWhenListEmptyAndPriceNull() {
        val item =
            Item(
                id = 2,
                dataSetId = 1,
                name = "Test item",
                defaultUnit = MeasurementUnit.KG,
                allowMultipack = false,
                notes = "",
            )
        val chosen =
            calculateAutoUnitPriceDenominator(
                metricDataSet(),
                augmentedPriceList = emptyList(),
                price = null,
                item = item,
            )
        assertEquals(MeasurementUnit.KG, chosen)
    }
}
