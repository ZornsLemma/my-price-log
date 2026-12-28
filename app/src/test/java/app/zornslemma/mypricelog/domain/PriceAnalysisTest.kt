package app.zornslemma.mypricelog.domain

import app.zornslemma.mypricelog.data.LoyaltyType
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.Source
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Comparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceAnalysisTest {
    private val delta = 1e-9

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

    private fun source(id: Long, name: String) =
        Source(
            id = id,
            dataSetId = 1,
            name = name,
            loyaltyType = LoyaltyType.NONE,
            loyaltyMultiplier = 1.0,
            notes = "",
        )

    // Quantity of 1 g with count 1 makes the unit price numerically equal to the price, which keeps
    // the expected values below easy to reason about.
    private fun price(sourceId: Long, price: Double, confirmedAt: Instant) =
        Price(
            id = 0,
            dataSetId = 1,
            itemId = 2,
            sourceId = sourceId,
            count = 1,
            price = price,
            quantity = Quantity(1.0, MeasurementUnit.G),
            confirmedAt = confirmedAt,
            notes = "",
            modifiedAt = confirmedAt,
            itemDefaultUnit = MeasurementUnit.G,
        )

    private val naturalOrder = Comparator.naturalOrder<String>()

    @Test
    fun emptyPriceListGivesEmptyAnalysis() {
        val result = analysePrices(emptyList(), listOf(source(1, "A")), settings(), naturalOrder)

        assertTrue(result.augmentedPriceList.isEmpty())
        assertNull(result.priceClassificationThresholds)
    }

    @Test
    fun pricesWithUnknownSourcesAreDropped() {
        val result =
            analysePrices(
                listOf(price(sourceId = 99, price = 1.0, confirmedAt = Instant.now())),
                listOf(source(1, "A")),
                settings(),
                naturalOrder,
            )

        assertTrue(result.augmentedPriceList.isEmpty())
        assertNull(result.priceClassificationThresholds)
    }

    @Test
    fun fewerThanThreeRecentPricesMeansNoJudgement() {
        val now = Instant.now()
        val result =
            analysePrices(
                listOf(
                    price(sourceId = 1, price = 1.0, confirmedAt = now),
                    price(sourceId = 2, price = 2.0, confirmedAt = now),
                ),
                listOf(source(1, "A"), source(2, "B")),
                settings(),
                naturalOrder,
            )

        assertNull(result.priceClassificationThresholds)
        result.augmentedPriceList.forEach { assertEquals(PriceJudgement.NONE, it.priceJudgement) }
    }

    @Test
    fun threeRecentPricesProduceThresholdsAndClassifyEachPrice() {
        val now = Instant.now()
        val result =
            analysePrices(
                listOf(
                    price(sourceId = 1, price = 1.0, confirmedAt = now),
                    price(sourceId = 2, price = 2.0, confirmedAt = now),
                    price(sourceId = 3, price = 3.0, confirmedAt = now),
                ),
                listOf(source(1, "A"), source(2, "B"), source(3, "C")),
                settings(),
                naturalOrder,
            )

        val thresholds = result.priceClassificationThresholds
        assertNotNull(thresholds)
        // With unit prices [1, 2, 3], Q1 = 1.5 and Q3 = 2.5, buffered by k = 0.1.
        assertEquals(1.35, thresholds!!.good.numerator, delta)
        assertEquals(2.75, thresholds.bad.numerator, delta)

        // The list is sorted by unit price ascending.
        assertEquals(PriceJudgement.GOOD, result.augmentedPriceList[0].priceJudgement)
        assertEquals(PriceJudgement.OK, result.augmentedPriceList[1].priceJudgement)
        assertEquals(PriceJudgement.BAD, result.augmentedPriceList[2].priceJudgement)
    }

    @Test
    fun ancientPricesAreStillShownButExcludedFromThresholds() {
        val now = Instant.now()
        val result =
            analysePrices(
                listOf(
                    price(sourceId = 1, price = 1.0, confirmedAt = now),
                    price(sourceId = 2, price = 2.0, confirmedAt = now),
                    price(sourceId = 3, price = 3.0, confirmedAt = now.minus(200, ChronoUnit.DAYS)),
                ),
                listOf(source(1, "A"), source(2, "B"), source(3, "C")),
                settings(),
                naturalOrder,
            )

        // Only the two fresh prices count towards the thresholds, so there aren't enough.
        assertNull(result.priceClassificationThresholds)
        // The ancient price is still present in the displayed list.
        assertEquals(3, result.augmentedPriceList.size)
        assertTrue(result.augmentedPriceList.any { it.ageClass == AgeClass.ANCIENT })
    }

    @Test
    fun equalUnitPricesAreOrderedBySourceName() {
        val now = Instant.now()
        val result =
            analysePrices(
                listOf(
                    price(sourceId = 1, price = 1.0, confirmedAt = now),
                    price(sourceId = 2, price = 1.0, confirmedAt = now),
                ),
                listOf(source(1, "B"), source(2, "A")),
                settings(),
                naturalOrder,
            )

        assertEquals("A", result.augmentedPriceList[0].sourceName)
        assertEquals("B", result.augmentedPriceList[1].sourceName)
    }
}
