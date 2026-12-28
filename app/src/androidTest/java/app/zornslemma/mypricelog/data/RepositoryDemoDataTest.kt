package app.zornslemma.mypricelog.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.zornslemma.mypricelog.domain.Repository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A non-UI sanity check of the data layer.
 *
 * It builds a throwaway in-memory database, seeds it through the same [populateDemoData] path used
 * on first launch, and then checks that the data is internally consistent. The assertions are
 * deliberately invariants rather than exact demo values (counts, names, prices), so tweaks to the
 * demo data won't break the test, but a broken DAO, type converter, schema or foreign-key
 * relationship will.
 *
 * This complements [HomeScreenSmokeTest]: it has no animations or UI timing, so it is very stable,
 * and it covers the query/DAO layer that the home screen depends on.
 */
@RunWith(AndroidJUnit4::class)
class RepositoryDemoDataTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: Repository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository =
            RepositoryImpl(
                db,
                db.dataSetDao(),
                db.productDao(),
                db.sourceDao(),
                db.priceDao(),
                db.priceHistoryDao(),
                db.shoppingListEntryDao(),
            )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun demoDataIsInternallyConsistent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        populateDemoData(repository, context)

        val dataSets = repository.getAllDataSets().first()
        assertEquals("expected exactly one demo data set", 1, dataSets.size)
        val dataSet = dataSets.first()
        assertTrue("demo data set name should not be blank", dataSet.name.isNotBlank())

        val items = repository.getAllItems(dataSet.id).first()
        val sources = repository.getAllSources(dataSet.id).first()
        assertTrue("expected demo items", items.isNotEmpty())
        assertTrue("expected demo sources", sources.isNotEmpty())

        val itemIds = items.map { it.id }.toSet()
        val sourceIds = sources.map { it.id }.toSet()
        items.forEach { assertEquals(dataSet.id, it.dataSetId) }
        sources.forEach { assertEquals(dataSet.id, it.dataSetId) }

        var priceCount = 0
        items.forEach { item ->
            repository.getPricesForItem(dataSet.id, item.id).first().forEach { price ->
                priceCount++
                assertEquals(dataSet.id, price.dataSetId)
                assertTrue("price references unknown item ${price.itemId}", price.itemId in itemIds)
                assertTrue(
                    "price references unknown source ${price.sourceId}",
                    price.sourceId in sourceIds,
                )
            }
        }
        assertTrue("expected demo prices", priceCount > 0)

        val shoppingListEntries = repository.getAllShoppingListEntries(dataSet.id).first()
        assertTrue("expected demo shopping list entries", shoppingListEntries.isNotEmpty())
        shoppingListEntries.forEach { entry ->
            assertEquals(dataSet.id, entry.dataSetId)
            if (entry.itemId != null) {
                assertTrue(
                    "shopping list entry references unknown item ${entry.itemId}",
                    entry.itemId in itemIds,
                )
            }
        }

        val pricesForShoppingList = repository.getPricesForShoppingListEntries(dataSet.id).first()
        assertTrue("expected prices for shopping list entries", pricesForShoppingList.isNotEmpty())
    }
}
