@file:OptIn(ExperimentalCoroutinesApi::class)

package app.zornslemma.mypricelog.ui.screens.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.zornslemma.mypricelog.app.MyApplication
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Source
import app.zornslemma.mypricelog.domain.Repository
import app.zornslemma.mypricelog.domain.Settings
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.common.SyncedStateEvent
import app.zornslemma.mypricelog.ui.common.setSelectedDataSetIdKeepingSourceAsync
import app.zornslemma.mypricelog.ui.common.setSelectedHomeScreenTabIndexAsync
import app.zornslemma.mypricelog.ui.common.setSelectedSourceIdAsync
import app.zornslemma.mypricelog.ui.common.userPreferencesStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

data class HomeScreenUiContent(
    val prefs: UserPrefs.CurrentSelections,
    val settings: Settings,
    val dataSet: DataSet?,
    val dataSetList: List<DataSet>,
    val itemList: List<Item>,
    val source: Source?,
    val sourceList: List<Source>,
)

class HomeViewModel(
    private val repository: Repository,
    savedStateHandle: SavedStateHandle,
    private val application: MyApplication,
) : ViewModel() {
    fun setSelectedDataSetId(dataSetId: Long) {
        setSelectedDataSetIdKeepingSourceAsync(application, dataSetId, repository)
    }

    fun setSelectedSourceId(sourceId: Long) {
        val dataSetId = uiContentStateFlow.value?.dataSet?.id
        if (dataSetId != null) {
            // This shouldn't really happen. We don't have the concept of a null selected data set
            // ID (if a data set is deleted we keep the old ID "selected", as we do for sources and
            // items, and just end up with null objects arising from our failure to find the
            // selected ID in the database results), so this can only return null during initial
            // async data loading. But if we haven't even loaded the current data set ID it
            // shouldn't be possible for the user to see any items, let alone select one. Since this
            // is just a user selection, if this "impossible" case does occur, we just quietly do
            // nothing (it's likely some rapid sequence of changes) rather than crashing out.
            setSelectedSourceIdAsync(application, dataSetId, sourceId)
        }
    }

    fun setSelectedHomeScreenTabIndex(tabIndex: Long) {
        setSelectedHomeScreenTabIndexAsync(application, tabIndex)
    }

    val asyncOperationStatus = SyncedStateEvent<AsyncOperationStatus>(AsyncOperationStatus.Idle)

    private val prefsFlow =
        application.userPreferencesStore.data.shareIn(
            viewModelScope,
            SharingStarted.Eagerly,
            replay = 1,
        )

    private val uiContentFlow =
        combine(prefsFlow, application.settingsRepository.settingsFlow) { prefs, settings ->
                prefs to settings
            }
            .flatMapLatest { (prefs, settings) ->
                // When prefs/settings re-emit, we re-create all the parameterised query flows. This
                // avoids the risk of seeing serious mismatches (e.g. sources from data set 1 and
                // items from data set 2) briefly. We can still experience brief and more tolerable
                // mismatches due to the flows emitting separately.
                val dataSetId = prefs.selectedDataSetId.takeIf { it != 0L }
                val dataSetListFlow = repository.getAllDataSets()
                val itemListFlow =
                    dataSetId?.let { repository.getAllItems(it) } ?: flowOf(emptyList())
                val sourceListFlow =
                    dataSetId?.let { repository.getAllSources(it) } ?: flowOf(emptyList())
                combine(dataSetListFlow, itemListFlow, sourceListFlow) {
                    dataSetList,
                    itemList,
                    sourceList ->
                    val dataSet = dataSetList.find { it.id == dataSetId }
                    val sourceId = prefs.selectedSourceIdForDataSetIdMap[dataSetId]
                    val source = sourceList.find { it.id == sourceId }
                    HomeScreenUiContent(
                        prefs = prefs,
                        settings = settings,
                        dataSet = dataSet,
                        dataSetList = dataSetList,
                        itemList = itemList,
                        source = source,
                        sourceList = sourceList,
                    )
                }
            }

    val uiContentStateFlow = uiContentFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // ENHANCE: The state holders below take the cold uiContentFlow, so each of the three
    // collectors (this stateIn plus the two holders) independently re-runs the upstream combine and
    // parameterised database queries. Passing uiContentStateFlow instead would share one upstream
    // subscription. Not worth changing for a local database where queries are cheap, but worth
    // knowing if this ever becomes a bottleneck.
    val priceComparisonTabStateHolder =
        PriceComparisonStateHolder(
            repository,
            savedStateHandle,
            application,
            uiContentFlow,
            viewModelScope,
            asyncOperationStatus,
        )

    val shoppingListTabStateHolder =
        ShoppingListStateHolder(
            repository,
            application,
            uiContentFlow,
            viewModelScope,
            asyncOperationStatus,
        )
}
