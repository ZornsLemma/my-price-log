package app.zornslemma.mypricelog.ui.common

import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Priority
import app.zornslemma.mypricelog.data.ShoppingListEntry
import app.zornslemma.mypricelog.domain.MeasurementUnit
import java.time.Instant
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class ShoppingListEntryMatchingTest {
    private val now = Instant.now()

    private fun item(id: Long, name: String) =
        Item(
            id = id,
            dataSetId = 1,
            name = name,
            defaultUnit = MeasurementUnit.G,
            allowMultipack = false,
            notes = "",
        )

    private fun entry(id: Long, itemId: Long?, customName: String?, done: Boolean = false) =
        ShoppingListEntry(
            id = id,
            dataSetId = 1,
            itemId = itemId,
            customName = customName,
            notes = "",
            done = done,
            priority = Priority.MEDIUM,
            createdAt = now,
            modifiedAt = now,
        )

    @Test
    fun matchesProductById() {
        val itemList = listOf(item(1, "Cola"))
        val entries = listOf(entry(10, itemId = 1, customName = null))

        assertSame(
            entries.first(),
            findExistingShoppingListEntry(itemList, entries, itemId = 1, customName = null),
        )
    }

    @Test
    fun matchesCustomNameIgnoringCaseDiacriticsAndPunctuation() {
        val entries = listOf(entry(10, itemId = null, customName = "Jones' Wheaty"))

        assertSame(
            entries.first(),
            findExistingShoppingListEntry(
                emptyList(),
                entries,
                itemId = null,
                customName = "jones wheaty",
            ),
        )
        assertSame(
            entries.first(),
            findExistingShoppingListEntry(
                emptyList(),
                entries,
                itemId = null,
                customName = "  JONES-WHEATY  ",
            ),
        )
    }

    @Test
    fun ignoresDoneEntries() {
        val entries = listOf(entry(10, itemId = null, customName = "Cola", done = true))

        assertNull(
            findExistingShoppingListEntry(emptyList(), entries, itemId = null, customName = "Cola")
        )
    }

    @Test
    fun prefersNonDoneEntryWhenBothExist() {
        val done = entry(10, itemId = null, customName = "Cola", done = true)
        val notDone = entry(11, itemId = null, customName = "Cola")

        assertSame(
            notDone,
            findExistingShoppingListEntry(
                emptyList(),
                listOf(done, notDone),
                itemId = null,
                customName = "Cola",
            ),
        )
    }

    @Test
    fun returnsNullWhenNothingMatches() {
        val entries = listOf(entry(10, itemId = null, customName = "Cola"))

        assertNull(
            findExistingShoppingListEntry(emptyList(), entries, itemId = null, customName = "Pepsi")
        )
    }

    @Test
    fun matchesProductToCustomEntryWithSameName() {
        val itemList = listOf(item(1, "Cola"))
        val entries = listOf(entry(10, itemId = null, customName = "Cola"))

        assertSame(
            entries.first(),
            findExistingShoppingListEntry(itemList, entries, itemId = 1, customName = null),
        )
    }
}
