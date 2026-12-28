package app.zornslemma.mypricelog.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizeStringTest {

    @Test
    fun diacriticsAndCaseAreIgnored() {
        assertEquals("Café".normalizedForSearch(), "Cafe".normalizedForSearch())
        assertEquals("CAFÉ".normalizedForSearch(), "cafe".normalizedForSearch())
    }

    @Test
    fun apostrophesAreRemoved() {
        assertEquals("Jones' Wheaty".normalizedForSearch(), "Jones Wheaty".normalizedForSearch())
        assertEquals("Jones’ Wheaty".normalizedForSearch(), "Jones Wheaty".normalizedForSearch())
    }

    @Test
    fun punctuationBecomesSpaces() {
        assertEquals("foo-bar".normalizedForSearch(), "foo bar".normalizedForSearch())
        assertEquals("foo, bar".normalizedForSearch(), "foo bar".normalizedForSearch())
    }

    @Test
    fun whitespaceIsCollapsedAndTrimmed() {
        assertEquals("a b".normalizedForSearch(), "  a   b  ".normalizedForSearch())
    }
}
