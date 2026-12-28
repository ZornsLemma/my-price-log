@file:OptIn(ExperimentalCoroutinesApi::class)

package app.zornslemma.mypricelog.ui.screens.home

import app.zornslemma.mypricelog.app.MyApplication
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.ShoppingListEntry
import app.zornslemma.mypricelog.data.Source
import app.zornslemma.mypricelog.debug.debugDelay
import app.zornslemma.mypricelog.debug.debugThrow
import app.zornslemma.mypricelog.domain.AugmentedPrice
import app.zornslemma.mypricelog.domain.Repository
import app.zornslemma.mypricelog.domain.Settings
import app.zornslemma.mypricelog.domain.analysePrices
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.common.CollatorCache
import app.zornslemma.mypricelog.ui.common.SyncedStateEvent
import app.zornslemma.mypricelog.ui.common.runAsyncOperation
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val TAG = "ShoppingListStateHolder"

data class ShoppingListUiEntry(
    val shoppingListEntry: ShoppingListEntry,
    val name: String,
    val notes: String,
    val done: Boolean,
    val augmentedPriceList: List<AugmentedPrice>,
    val augmentedPrice: AugmentedPrice?,
)

data class ShoppingListUiContent(
    val prefs: UserPrefs.CurrentSelections, // not currently used, but reasonable to make available
    val settings: Settings,
    val dataSet: DataSet,
    val itemList: List<Item>,
    val source: Source?,
    val sourceList: List<Source>,
    val sortedShoppingListEntryList: List<ShoppingListUiEntry>,
)

class ShoppingListStateHolder(
    private val repository: Repository,
    application: MyApplication,
    homeScreenUiContentFlow: Flow<HomeScreenUiContent>,
    val viewModelScope: CoroutineScope,
    val asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>,
) {
    val uiContentFlow =
        homeScreenUiContentFlow
            .flatMapLatest { homeScreenUiContent ->
                val prefs = homeScreenUiContent.prefs
                val dataSetId = homeScreenUiContent.dataSet?.id
                val itemsById = homeScreenUiContent.itemList.associateBy { it.id }

                val shoppingListEntryFlow =
                    if (dataSetId != null) repository.getAllShoppingListEntries(dataSetId)
                    else flowOf(emptyList())
                val priceFlow =
                    if (dataSetId != null) repository.getPricesForShoppingListEntries(dataSetId)
                    else flowOf(emptyList())
                val pricesByItemIdFlow =
                    priceFlow.map { priceList -> priceList.groupBy { price -> price.itemId } }

                val shoppingListUiEntryFlow =
                    combine(
                        shoppingListEntryFlow,
                        pricesByItemIdFlow,
                        application.environmentManager.localeFlow,
                    ) { shoppingList, pricesByItemId, locale ->
                        val collator = CollatorCache.getPrimaryStrengthCollator(locale)
                        shoppingList.mapNotNull { shoppingListEntry ->
                            if (shoppingListEntry.itemId == null) {
                                ShoppingListUiEntry(
                                    shoppingListEntry,
                                    shoppingListEntry.customName!!,
                                    shoppingListEntry.notes,
                                    shoppingListEntry.done,
                                    emptyList(),
                                    null,
                                )
                            } else {
                                // If we see an item ID we don't have in itemsById, that means we're
                                // seeing a temporarily inconsistent view of things and a consistent
                                // one will be emitted shortly. For now, it's fine to just
                                // completely ignore such an item. Database referential integrity
                                // means this can't be the truth.
                                val item =
                                    itemsById[shoppingListEntry.itemId] ?: return@mapNotNull null

                                val priceAnalysis =
                                    pricesByItemId[item.id]?.let { itemPriceList ->
                                        analysePrices(
                                            itemPriceList,
                                            homeScreenUiContent.sourceList,
                                            homeScreenUiContent.settings,
                                            collator,
                                        )
                                    }

                                val augmentedPrice =
                                    priceAnalysis?.augmentedPriceList?.singleOrNull {
                                        it.basePrice.sourceId == homeScreenUiContent.source?.id
                                    }
                                ShoppingListUiEntry(
                                    shoppingListEntry,
                                    item.name,
                                    shoppingListEntry.notes,
                                    shoppingListEntry.done,
                                    priceAnalysis?.augmentedPriceList ?: emptyList(),
                                    augmentedPrice,
                                )
                            }
                        }
                    }

                shoppingListUiEntryFlow.map { shoppingListUiEntries ->
                    if (homeScreenUiContent.dataSet == null) {
                        // See comment on corner case in PriceComparisonStateHolder's UI flow.
                        null
                    } else {
                        ShoppingListUiContent(
                            prefs,
                            homeScreenUiContent.settings,
                            homeScreenUiContent.dataSet,
                            homeScreenUiContent.itemList,
                            homeScreenUiContent.source,
                            homeScreenUiContent.sourceList,
                            shoppingListUiEntries.sortedWith(
                                compareByDescending<ShoppingListUiEntry> {
                                        it.shoppingListEntry.priority
                                    }
                                    .thenBy { it.shoppingListEntry.createdAt }
                            ),
                        )
                    }
                }
            }
            // analysePrices() is just possibly heavy enough that it's worth running on a separate
            // thread.
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun updateOrInsertShoppingListEntry(shoppingListEntry: ShoppingListEntry) {
        val now = Instant.now()
        val newShoppingListEntry = shoppingListEntry.copy(modifiedAt = now)
        viewModelScope.runAsyncOperation(TAG, "updateShoppingListEntry", asyncOperationStatus) {
            debugDelay()
            debugThrow()
            repository.updateOrInsertShoppingListEntry(newShoppingListEntry)
            AsyncOperationStatus.Success(null)
        }
    }

    fun deleteShoppingListEntry(shoppingListEntryId: Long) {
        viewModelScope.runAsyncOperation(TAG, "deleteShoppingListEntry", asyncOperationStatus) {
            debugDelay()
            repository.deleteShoppingListEntryById(shoppingListEntryId)
            AsyncOperationStatus.Success(null)
        }
    }

    fun deleteDoneShoppingListEntries(dataSetId: Long) {
        viewModelScope.runAsyncOperation(
            TAG,
            "deleteDoneShoppingListEntries",
            asyncOperationStatus,
        ) {
            debugDelay()
            repository.deleteDoneShoppingListEntries(dataSetId)
            AsyncOperationStatus.Success(null)
        }
    }
}
