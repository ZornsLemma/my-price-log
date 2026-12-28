package app.zornslemma.mypricelog.data

import app.zornslemma.mypricelog.domain.MeasurementUnit
import app.zornslemma.mypricelog.domain.Quantity
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceConversionTest {
    private val delta = 1e-6
    private val now = Instant.now()

    private fun price(quantity: Quantity, itemDefaultUnit: MeasurementUnit) =
        Price(
            id = 7,
            dataSetId = 1,
            itemId = 2,
            sourceId = 3,
            count = 1,
            price = 2.5,
            quantity = quantity,
            confirmedAt = now,
            notes = "",
            modifiedAt = now,
            itemDefaultUnit = itemDefaultUnit,
        )

    @Test
    fun roundTripPreservesQuantityForMetricUnit() {
        val original = price(Quantity(500.0, MeasurementUnit.G), MeasurementUnit.G)
        val entity = original.toEntity()
        val restored = PriceWithItemEntity(entity, itemDefaultUnit = MeasurementUnit.G).toDomain()
        assertEquals(original.quantity.unit, restored.quantity.unit)
        assertEquals(original.quantity.value, restored.quantity.value, delta)
        assertEquals(original.price, restored.price, delta)
    }

    @Test
    fun roundTripPreservesQuantityForNonMetricUnit() {
        // A non-metric unit is stored in the metric base unit, so this checks the conversion back.
        val original = price(Quantity(1.0, MeasurementUnit.LB), MeasurementUnit.G)
        val entity = original.toEntity()
        val restored = PriceWithItemEntity(entity, itemDefaultUnit = MeasurementUnit.G).toDomain()
        assertEquals(MeasurementUnit.LB, restored.quantity.unit)
        assertEquals(1.0, restored.quantity.value, delta)
    }

    @Test
    fun toEntityStoresQuantityInBaseUnit() {
        val original = price(Quantity(1.0, MeasurementUnit.KG), MeasurementUnit.KG)
        val entity = original.toEntity()
        // Base unit for weight is grams.
        assertEquals(1000.0, entity.quantityInBaseUnit, delta)
        assertEquals(MeasurementUnit.KG, entity.userUnit)
    }
}
