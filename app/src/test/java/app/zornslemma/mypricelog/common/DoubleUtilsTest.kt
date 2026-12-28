package app.zornslemma.mypricelog.common

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DoubleUtilsTest {
    private val delta = 1e-9

    @Test
    fun parsesNumberWithUsGroupingAndDecimalPoint() {
        assertEquals(1234.5, parseStringAsDoubleOrNull(Locale.US, "1,234.5")!!, delta)
    }

    @Test
    fun parsesNumberWithGermanGroupingAndDecimalComma() {
        assertEquals(1234.5, parseStringAsDoubleOrNull(Locale.GERMANY, "1.234,5")!!, delta)
    }

    @Test
    fun parsesGermanDecimalCommaWithoutGrouping() {
        assertEquals(1.5, parseStringAsDoubleOrNull(Locale.GERMANY, "1,5")!!, delta)
    }

    @Test
    fun returnsNullForUnparseableInput() {
        assertNull(parseStringAsDoubleOrNull(Locale.US, "abc"))
    }

    @Test
    fun roundToRoundsToRequestedPlaces() {
        assertEquals(1.23, 1.23456.roundTo(2), delta)
        assertEquals(1.0, 1.004.roundTo(2), delta)
    }
}
