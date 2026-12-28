@file:OptIn(SavedStateHandleSaveableApi::class)

package app.zornslemma.mypricelog.ui.screens.home

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import app.zornslemma.mypricelog.app.MyApplication
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.Source
import app.zornslemma.mypricelog.debug.debugDelay
import app.zornslemma.mypricelog.debug.debugThrow
import app.zornslemma.mypricelog.domain.MeasurementUnit
import app.zornslemma.mypricelog.domain.PriceAnalysis
import app.zornslemma.mypricelog.domain.Repository
import app.zornslemma.mypricelog.domain.Settings
import app.zornslemma.mypricelog.domain.analysePrices
import app.zornslemma.mypricelog.domain.calculateAutoUnitPriceDenominator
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
import kotlinx.coroutines.flow.stateIn

private const val TAG = "PriceComparisonStateHolder"

// We could make things work so a null sourceId represents "None", but in practice it's more trouble
// than it's worth. (We could remove the CurrentSelections map entry for the data set ID key to
// represent a null value being associated with it.)
const val sourceIdNone = -1L

data class PriceComparisonUiContent(
    val settings: Settings,
    val dataSet: DataSet,
    val dataSetList: List<DataSet>,
    val item: Item?,
    val itemList: List<Item>,
    val source: Source?,
    val sourceList: List<Source>,
    val priceAnalysis: PriceAnalysis,
    val autoUnitPriceDenominator: MeasurementUnit?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PriceComparisonStateHolder(
    private val repository: Repository,
    savedStateHandle: SavedStateHandle,
    application: MyApplication,
    homeScreenUiContentFlow: Flow<HomeScreenUiContent>,
    val viewModelScope: CoroutineScope,
    val asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>,
) {
    val uiContentFlow =
        homeScreenUiContentFlow
            .flatMapLatest { homeScreenUiContent ->
                val dataSetId = homeScreenUiContent.dataSet?.id
                val itemId =
                    dataSetId?.let { homeScreenUiContent.prefs.selectedItemIdForDataSetIdMap[it] }
                val priceListFlow =
                    if (dataSetId != null && itemId != null)
                        repository.getPricesForItem(dataSetId, itemId)
                    else flowOf(emptyList())

                combine(priceListFlow, application.environmentManager.localeFlow) {
                    priceList,
                    locale ->
                    // The home screen itself won't compose the price comparison tab if there's no
                    // current data set, but in corner cases (e.g. deleting the current data set,
                    // then selecting another one), we may briefly see no data set in our content
                    // even if the home screen does have one. By emitting null in this case, we
                    // handle the corner case safely via the existing "no UI content" path with no
                    // extra complexity.
                    val dataSet = homeScreenUiContent.dataSet ?: return@combine null

                    val collator = CollatorCache.getPrimaryStrengthCollator(locale)
                    val source = homeScreenUiContent.source
                    val item = homeScreenUiContent.itemList.find { it.id == itemId }

                    val priceAnalysis =
                        analysePrices(
                            priceList,
                            homeScreenUiContent.sourceList,
                            homeScreenUiContent.settings,
                            collator,
                        )

                    val augmentedPrice =
                        priceAnalysis.augmentedPriceList.singleOrNull {
                            it.basePrice.sourceId == source?.id
                        }

                    val autoUnitPriceDenominator =
                        calculateAutoUnitPriceDenominator(
                            dataSet,
                            priceAnalysis.augmentedPriceList,
                            augmentedPrice?.basePrice,
                            item,
                        )

                    debugDelay()

                    PriceComparisonUiContent(
                        settings = homeScreenUiContent.settings,
                        dataSet = dataSet,
                        dataSetList = homeScreenUiContent.dataSetList,
                        item = item,
                        itemList = homeScreenUiContent.itemList,
                        source = source,
                        sourceList = homeScreenUiContent.sourceList,
                        priceAnalysis = priceAnalysis,
                        autoUnitPriceDenominator = autoUnitPriceDenominator,
                    )
                }
            }
            // analysePrices() is just possibly heavy enough that it's worth running on a separate
            // thread.
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var previousPrice: MutableState<Price?> = mutableStateOf(null)

    fun clearUndo() {
        previousPrice.value = null
    }

    var userUnitPriceDenominator by
        savedStateHandle.saveable { mutableStateOf<MeasurementUnit?>(null) }
    private var userUnitPriceDenominatorItemId by
        savedStateHandle.saveable { mutableStateOf<Long?>(null) }
        private set

    fun resetUserUnitPriceDenominatorOnItemChange(itemId: Long?) {
        if (itemId != null && itemId != userUnitPriceDenominatorItemId) {
            userUnitPriceDenominator = null
            userUnitPriceDenominatorItemId = itemId
        }
    }

    fun confirmPrice(price: Price, asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>) {
        val now = Instant.now()
        val newPrice = price.copy(confirmedAt = now, modifiedAt = now)
        viewModelScope.runAsyncOperation(TAG, "confirmPrice", asyncOperationStatus) {
            debugDelay()
            debugThrow()
            repository.updateOrInsertPrice(newPrice)
            previousPrice.value = price
            AsyncOperationStatus.Success(null)
        }
    }

    fun undoConfirmPrice(
        priceBeforeRevert: Price,
        priceAfterRevert: Price,
        asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>,
    ) {
        viewModelScope.runAsyncOperation(TAG, "undoConfirmPrice", asyncOperationStatus) {
            debugDelay()
            repository.revertPrice(
                priceBeforeRevert = priceBeforeRevert,
                priceAfterRevert = priceAfterRevert,
            )
            clearUndo()
            AsyncOperationStatus.Success(null)
        }
    }

    fun deletePrice(price: Price, asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>) {
        viewModelScope.runAsyncOperation(TAG, "deletePrice", asyncOperationStatus) {
            debugDelay()
            repository.deletePriceById(price.id)
            clearUndo()
            AsyncOperationStatus.Success(null)
        }
    }

    fun countPriceHistory(dataSetId: Long, itemId: Long, sourceId: Long) =
        repository.countPriceHistory(dataSetId, itemId, sourceId)
}
