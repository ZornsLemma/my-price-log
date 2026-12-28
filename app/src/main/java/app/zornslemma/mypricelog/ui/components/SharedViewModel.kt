package app.zornslemma.mypricelog.ui.components

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.zornslemma.mypricelog.common.orWarn
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.EditableDataSet
import app.zornslemma.mypricelog.data.EditableItem
import app.zornslemma.mypricelog.data.EditablePrice
import app.zornslemma.mypricelog.data.EditableShoppingListEntry
import app.zornslemma.mypricelog.data.EditableSource
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.ShoppingListEntry
import app.zornslemma.mypricelog.data.Source
import app.zornslemma.mypricelog.data.toEditable
import app.zornslemma.mypricelog.domain.AugmentedPrice
import app.zornslemma.mypricelog.domain.MeasurementUnit
import app.zornslemma.mypricelog.domain.Settings
import app.zornslemma.mypricelog.domain.calculateAutoUnitPriceDenominator
import app.zornslemma.mypricelog.domain.createCurrencyFormat
import app.zornslemma.mypricelog.domain.sanitiseItems
import app.zornslemma.mypricelog.ui.screens.editprice.EditPriceScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.editshoppinglistentry.EditShoppingListEntryScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.editsource.EditSourceScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.home.HomeScreenUiContent
import app.zornslemma.mypricelog.ui.screens.home.PriceComparisonUiContent
import app.zornslemma.mypricelog.ui.screens.home.ShoppingListUiContent
import app.zornslemma.mypricelog.ui.screens.selectshoppinglistitem.SelectShoppingListItemScreenStaticContent
import java.util.Locale

private const val TAG = "SharedViewModel"

class SharedViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    data class EditPriceScreenInitialUiContent(
        val editablePrice: EditablePrice,
        val staticContent: EditPriceScreenStaticContent,
    )

    var editPriceScreenInitialUiContent: EditPriceScreenInitialUiContent? = null

    fun setEditPriceScreenInitialUiContentFromPriceComparison(
        uiContent: PriceComparisonUiContent,
        userUnitPriceDenominator: MeasurementUnit?,
        frozenLocale: Locale,
    ) {
        // !! is justified because uiContent was shown on the home screen and the edit price button
        // was visible, which can only happen if we have all three available.
        val dataSet = uiContent.dataSet!!
        val item = uiContent.item!!
        val source = uiContent.source!!
        val autoUnitPriceDenominator =
            uiContent.autoUnitPriceDenominator.orWarn(
                item.defaultUnit,
                "setEditPriceScreenInitialUiContent",
            )

        val price =
            uiContent.priceAnalysis.augmentedPriceList
                .map { it.basePrice }
                .find {
                    it.dataSetId == dataSet.id && it.itemId == item.id && it.sourceId == source.id
                }

        val editablePrice =
            price?.toEditable(frozenLocale, dataSet.createCurrencyFormat(frozenLocale))
                ?: EditablePrice.forNew(
                    dataSetId = dataSet.id,
                    itemId = item.id,
                    sourceId = source.id,
                    itemDefaultUnit = item.defaultUnit,
                )

        editPriceScreenInitialUiContent =
            EditPriceScreenInitialUiContent(
                editablePrice = editablePrice,
                staticContent =
                    EditPriceScreenStaticContent(
                        settings = uiContent.settings,
                        dataSet = dataSet,
                        item = item,
                        source = source,
                        initialUnitPriceDenominator =
                            if (price == null) null
                            else
                                selectUnitPriceDenominator(
                                    autoUnitPriceDenominator,
                                    userUnitPriceDenominator,
                                ),
                        nonLinearEdit = false,
                        frozenLocale = frozenLocale,
                    ),
            )
    }

    fun setEditPriceScreenInitialUiContentFromShoppingList(
        uiContent: ShoppingListUiContent,
        item: Item,
        price: Price?,
        augmentedPriceList: List<AugmentedPrice>,
        frozenLocale: Locale,
    ) {
        // !! is justified here because we cannot edit a price if we don't have a source.
        val dataSet = uiContent.dataSet
        val source = uiContent.source!!

        // !! is justified because we have an item so we always have a non-null denominator.
        val initialUnitPriceDenominator =
            calculateAutoUnitPriceDenominator(dataSet, augmentedPriceList, price, item)!!

        val editablePrice =
            price?.toEditable(frozenLocale, dataSet.createCurrencyFormat(frozenLocale))
                ?: EditablePrice.forNew(
                    dataSetId = dataSet.id,
                    itemId = item.id,
                    sourceId = source.id,
                    itemDefaultUnit = item.defaultUnit,
                )

        editPriceScreenInitialUiContent =
            EditPriceScreenInitialUiContent(
                editablePrice = editablePrice,
                staticContent =
                    EditPriceScreenStaticContent(
                        settings = uiContent.settings,
                        dataSet = dataSet,
                        item = item,
                        source = source,
                        initialUnitPriceDenominator = initialUnitPriceDenominator,
                        nonLinearEdit = false,
                        frozenLocale = frozenLocale,
                    ),
            )
    }

    fun setEditPriceScreenInitialUiContentFromPriceHistory(
        settings: Settings,
        dataSet: DataSet,
        item: Item,
        source: Source,
        initialUnitPriceDenominator: MeasurementUnit,
        editablePrice: EditablePrice,
        frozenLocale: Locale,
    ) {
        editPriceScreenInitialUiContent =
            EditPriceScreenInitialUiContent(
                editablePrice = editablePrice,
                staticContent =
                    EditPriceScreenStaticContent(
                        settings = settings,
                        dataSet = dataSet,
                        item = item,
                        source = source,
                        initialUnitPriceDenominator = initialUnitPriceDenominator,
                        nonLinearEdit = true,
                        frozenLocale = frozenLocale,
                    ),
            )
    }

    data class ViewPriceHistoryScreenInitialUiContent(
        val settings: Settings,
        val dataSet: DataSet,
        val item: Item,
        val source: Source,
        val price: Price?,
        val initialUnitPriceDenominator: MeasurementUnit,
    )

    var viewPriceHistoryScreenInitialUiContent: ViewPriceHistoryScreenInitialUiContent? = null

    fun setViewPriceHistoryScreenInitialUiContent(
        uiContent: PriceComparisonUiContent,
        userUnitPriceDenominator: MeasurementUnit?,
    ) {
        // !! is justified because uiContent was shown on the home screen and the view history
        // option was enabled, which can only happen if we have all three available.
        //
        // We use this ID triplet instead of the price ID here, so that if a price gets deleted, we
        // can still see the full history. We can also tell where deletions occurred by
        // discontinuities in the price ID, albeit we won't know the precise time they happened.
        val dataSet = uiContent.dataSet
        val item = uiContent.item!!
        val source = uiContent.source!!

        val price =
            uiContent.priceAnalysis.augmentedPriceList
                .map { it.basePrice }
                .find {
                    it.dataSetId == dataSet.id && it.itemId == item.id && it.sourceId == source.id
                }
        val autoUnitPriceDenominator =
            uiContent.autoUnitPriceDenominator.orWarn(
                item.defaultUnit,
                "setViewPriceHistoryScreenInitialUiContent",
            )

        viewPriceHistoryScreenInitialUiContent =
            ViewPriceHistoryScreenInitialUiContent(
                settings = uiContent.settings,
                dataSet = dataSet,
                item = item,
                source = source,
                price = price,
                initialUnitPriceDenominator =
                    selectUnitPriceDenominator(autoUnitPriceDenominator, userUnitPriceDenominator),
            )
    }

    data class SelectItemScreenInitialUiContent(val itemList: List<Item>, val dataSet: DataSet)

    data class SelectSourceScreenInitialUiContent(
        val sourceList: List<Source>,
        val dataSet: DataSet,
    )

    var selectDataSetScreenInitialUiContent: List<DataSet>? = null
    var selectItemScreenInitialUiContent: SelectItemScreenInitialUiContent? = null
    var selectSourceScreenInitialUiContent: SelectSourceScreenInitialUiContent? = null

    // If it's helpful for debugging, one way to make it possible to see that the initial list is
    // used for the following select screen is to add a tweaked copy of the list to itself. This
    // gives a doubled-up list initially which is then replaced when the database query returns. For
    // example:
    //     selectDataSetScreenInitialUiContent =
    //         uiContent.dataSetList +
    //         uiContent.dataSetList.map { it -> it.copy(id = it.id * 1000) }
    // (The ID change is needed because we use the ID as a LazyColumn key.)

    fun setSelectDataSetScreenContent(uiContent: HomeScreenUiContent) {
        selectDataSetScreenInitialUiContent = uiContent.dataSetList
    }

    fun setSelectItemScreenInitialUiContent(uiContent: HomeScreenUiContent) {
        selectItemScreenInitialUiContent =
            SelectItemScreenInitialUiContent(uiContent.itemList, uiContent.dataSet!!)
    }

    fun setSelectSourceScreenInitialUiContent(uiContent: HomeScreenUiContent) {
        selectSourceScreenInitialUiContent =
            SelectSourceScreenInitialUiContent(uiContent.sourceList, uiContent.dataSet!!)
    }

    var editDataSetScreenInitialUiContent: EditableDataSet? = null

    fun setEditDataSetScreenInitialUiContent(dataSet: DataSet?, locale: Locale) {
        editDataSetScreenInitialUiContent = dataSet.toEditable(locale)
    }

    data class EditItemScreenInitialUiContent(val editableItem: EditableItem, val dataSet: DataSet)

    var editItemScreenInitialUiContent: EditItemScreenInitialUiContent? = null

    fun setEditItemScreenInitialUiContent(item: Item?, dataSet: DataSet) {
        val sanitisedItem: Item? = item?.let { dataSet.sanitiseItems(listOf(it)).first() }
        val editableItem = sanitisedItem.toEditable(dataSet)
        editItemScreenInitialUiContent = EditItemScreenInitialUiContent(editableItem, dataSet)
    }

    data class EditSourceScreenInitialUiContent(
        val editableSource: EditableSource,
        val staticContent: EditSourceScreenStaticContent,
    )

    var editSourceScreenInitialUiContent: EditSourceScreenInitialUiContent? = null

    fun setEditSourceScreenInitialUiContent(
        source: Source?,
        dataSet: DataSet,
        frozenLocale: Locale,
    ) {
        val editableSource = source.toEditable(dataSet.id, frozenLocale)
        editSourceScreenInitialUiContent =
            EditSourceScreenInitialUiContent(
                editableSource = editableSource,
                EditSourceScreenStaticContent(dataSet = dataSet, frozenLocale = frozenLocale),
            )
    }

    data class SelectShoppingListItemScreenInitialUiContent(
        val editableShoppingListEntry: EditableShoppingListEntry,
        val staticContent: SelectShoppingListItemScreenStaticContent,
    )

    var selectShoppingListItemScreenInitialUiContent:
        SelectShoppingListItemScreenInitialUiContent? =
        null

    fun setSelectShoppingListItemScreenInitialUiContent(
        dataSet: DataSet,
        itemList: List<Item>,
        shoppingListEntryListYYY: List<ShoppingListEntry>,
        shoppingListEntry: ShoppingListEntry?,
        shoppingListAddOpensEditDialog: Boolean,
    ) {
        selectShoppingListItemScreenInitialUiContent =
            SelectShoppingListItemScreenInitialUiContent(
                editableShoppingListEntry = shoppingListEntry.toEditable(dataSet.id),
                staticContent =
                    SelectShoppingListItemScreenStaticContent(
                        dataSet,
                        itemList,
                        shoppingListEntryListYYY,
                        shoppingListAddOpensEditDialog,
                    ),
            )
    }

    data class EditShoppingListEntryScreenInitialUiContent(
        val editableShoppingListEntry: EditableShoppingListEntry,
        val staticContent: EditShoppingListEntryScreenStaticContent,
    )

    var editShoppingListEntryScreenInitialUiContent: EditShoppingListEntryScreenInitialUiContent? =
        null

    fun setEditShoppingListEntryScreenInitialUiContent(
        editableShoppingListEntry: EditableShoppingListEntry,
        dataSet: DataSet,
        itemList: List<Item>,
        openedFromAddFlow: Boolean,
    ) {
        editShoppingListEntryScreenInitialUiContent =
            EditShoppingListEntryScreenInitialUiContent(
                editableShoppingListEntry = editableShoppingListEntry,
                staticContent =
                    EditShoppingListEntryScreenStaticContent(dataSet, itemList, openedFromAddFlow),
            )
    }
}
