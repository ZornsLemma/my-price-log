package app.zornslemma.mypricelog.domain

import app.zornslemma.mypricelog.data.LoyaltyType
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.Source
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AugmentedPriceTest {
    private val delta = 1e-9
    private val staleDays = 30
    private val ancientDays = 180

    private fun settings() =
        Settings(
            stalePriceThresholdDays = staleDays,
            ancientPriceThresholdDays = ancientDays,
            annualInflationPercent = 5,
            minorUnitPriceEntry = false,
            shoppingListEnabled = true,
            shoppingListAddOpensEditDialog = true,
            sourceSelectionAcrossDataSets = false,
        )

    private fun source(loyaltyType: LoyaltyType, loyaltyMultiplier: Double) =
        Source(
            id = 3,
            dataSetId = 1,
            name = "Test source",
            loyaltyType = loyaltyType,
            loyaltyMultiplier = loyaltyMultiplier,
            notes = "",
        )

    private fun price(price: Double, confirmedAt: Instant) =
        Price(
            id = 1,
            dataSetId = 1,
            itemId = 2,
            sourceId = 3,
            count = 1,
            price = price,
            quantity = Quantity(1.0, MeasurementUnit.G),
            confirmedAt = confirmedAt,
            notes = "",
            modifiedAt = confirmedAt,
            itemDefaultUnit = MeasurementUnit.G,
        )

    @Test
    fun noLoyaltyLeavesPriceUnchanged() {
        val augmented =
            AugmentedPrice.fromPrice(
                price(2.0, Instant.now()),
                source(LoyaltyType.NONE, 1.0),
                settings(),
            )
        assertEquals(2.0, augmented.loyaltyPrice, delta)
    }

    @Test
    fun loyaltyMultiplierIsApplied() {
        val augmented =
            AugmentedPrice.fromPrice(
                price(2.0, Instant.now()),
                source(LoyaltyType.DISCOUNT, 0.8),
                settings(),
            )
        // A 20% discount means the effective price is 80% of the shelf price.
        assertEquals(1.6, augmented.loyaltyPrice, delta)
    }

    @Test
    fun ageClassUsesInclusiveBoundaries() {
        val now = Instant.now()
        fun ageClassFor(ageDays: Long): AgeClass =
            AugmentedPrice.fromPrice(
                    price(1.0, now.minus(ageDays, ChronoUnit.DAYS)),
                    source(LoyaltyType.NONE, 1.0),
                    settings(),
                )
                .ageClass

        // The thresholds are described as "after", so the boundary day itself is still fresh/stale.
        assertEquals(AgeClass.FRESH, ageClassFor(staleDays.toLong()))
        assertEquals(AgeClass.STALE, ageClassFor(staleDays + 1L))
        assertEquals(AgeClass.STALE, ageClassFor(ancientDays.toLong()))
        assertEquals(AgeClass.ANCIENT, ageClassFor(ancientDays + 1L))
    }

    @Test
    fun inflationIsNotAppliedToFreshPrices() {
        val augmented =
            AugmentedPrice.fromPrice(
                price(2.0, Instant.now().minus(10, ChronoUnit.DAYS)),
                source(LoyaltyType.NONE, 1.0),
                settings(),
            )
        assertEquals(augmented.loyaltyPrice, augmented.inflatedLoyaltyPrice, delta)
    }

    @Test
    fun inflationIsAppliedOncePriceIsOlderThanStaleThreshold() {
        val ageDays = 395L
        val augmented =
            AugmentedPrice.fromPrice(
                price(2.0, Instant.now().minus(ageDays, ChronoUnit.DAYS)),
                source(LoyaltyType.NONE, 1.0),
                settings(),
            )
        // Inflation only accrues beyond the stale threshold, pro-rated over a 365.25-day year.
        val expected = 2.0 * (1.0 + 5.0 / 100.0).pow((ageDays - staleDays).toDouble() / 365.25)
        assertEquals(expected, augmented.inflatedLoyaltyPrice, delta)
        assertTrue(augmented.inflatedLoyaltyPrice > augmented.loyaltyPrice)
    }
}
