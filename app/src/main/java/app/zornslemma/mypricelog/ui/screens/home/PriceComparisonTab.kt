@file:OptIn(ExperimentalMaterial3Api::class)

package app.zornslemma.mypricelog.ui.screens.home

import android.annotation.SuppressLint
import android.text.format.DateUtils
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.R.string.supporting_text_no_items_in_data_set
import app.zornslemma.mypricelog.common.orWarn
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.Source
import app.zornslemma.mypricelog.domain.AgeClass
import app.zornslemma.mypricelog.domain.AugmentedPrice
import app.zornslemma.mypricelog.domain.MeasurementUnit
import app.zornslemma.mypricelog.domain.PriceAnalysis
import app.zornslemma.mypricelog.domain.PriceJudgement
import app.zornslemma.mypricelog.domain.createCurrencyFormat
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.common.formatPrice
import app.zornslemma.mypricelog.ui.common.isNotBusy
import app.zornslemma.mypricelog.ui.components.BadPriceIcon
import app.zornslemma.mypricelog.ui.components.CardTitle
import app.zornslemma.mypricelog.ui.components.CellAlignment
import app.zornslemma.mypricelog.ui.components.ConfirmDialog
import app.zornslemma.mypricelog.ui.components.DataTable
import app.zornslemma.mypricelog.ui.components.GoodPriceIcon
import app.zornslemma.mypricelog.ui.components.ItemSelector
import app.zornslemma.mypricelog.ui.components.LabeledItem
import app.zornslemma.mypricelog.ui.components.MyDropdownMenuItem
import app.zornslemma.mypricelog.ui.components.OkPriceIcon
import app.zornslemma.mypricelog.ui.components.OnAppLifecycleEvent
import app.zornslemma.mypricelog.ui.components.OverflowMenu
import app.zornslemma.mypricelog.ui.components.PackPriceAndSizeRow
import app.zornslemma.mypricelog.ui.components.PriceJudgementIcon
import app.zornslemma.mypricelog.ui.components.SharedViewModel
import app.zornslemma.mypricelog.ui.components.selectUnitPriceDenominator
import app.zornslemma.mypricelog.ui.screenHorizontalBorder
import app.zornslemma.mypricelog.ui.screenVerticalBorder
import app.zornslemma.mypricelog.ui.storePriceGridGutterWidth
import app.zornslemma.mypricelog.ui.storePriceGridLeftColumnWeight
import app.zornslemma.mypricelog.ui.storePriceGridRightColumnWeight
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

private const val TAG = "PriceComparisonTab"

@Composable
fun PriceComparisonTab(
    sharedViewModel: SharedViewModel,
    stateHolder: PriceComparisonStateHolder,
    onSelectedSourceIdChange: (Long) -> Unit,
    onEditPriceClick: (PriceComparisonUiContent, MeasurementUnit?) -> Unit,
    onItemSearchClick: () -> Unit,
    onViewHistoryClick: (PriceComparisonUiContent, MeasurementUnit?) -> Unit,
    scrollState: ScrollState,
) {
    val uiContent = stateHolder.uiContentFlow.collectAsStateWithLifecycle().value
    val asyncOperationStatus by stateHolder.asyncOperationStatus.collectAsStateWithLifecycle()

    Column(
        modifier =
            Modifier.fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = screenHorizontalBorder,
                    end = screenHorizontalBorder,
                    top = screenVerticalBorder + 8.dp,
                    bottom = screenVerticalBorder,
                )
    ) {
        if (uiContent != null) {
            val userUnitPriceDenominator = stateHolder.userUnitPriceDenominator
            stateHolder.resetUserUnitPriceDenominatorOnItemChange(uiContent.item?.id)

            PriceComparisonTabContent(
                sharedViewModel,
                stateHolder,
                uiContent,
                userUnitPriceDenominator,
                onSelectedSourceIdChange = { it: Long ->
                    stateHolder.clearUndo()
                    onSelectedSourceIdChange(it)
                },
                onEditPriceClick = { onEditPriceClick(uiContent, userUnitPriceDenominator) },
                onItemSearchClick = onItemSearchClick,
                onViewHistoryClick = { onViewHistoryClick(uiContent, userUnitPriceDenominator) },
                onUnitPriceDenominatorChange = { stateHolder.userUnitPriceDenominator = it },
                asyncOperationStatus = asyncOperationStatus,
            )
        }
    }
}

@Composable
private fun PriceComparisonTabContent(
    sharedViewModel: SharedViewModel,
    stateHolder: PriceComparisonStateHolder,
    uiContent: PriceComparisonUiContent,
    userUnitPriceDenominator: MeasurementUnit?,
    onSelectedSourceIdChange: (Long) -> Unit,
    onEditPriceClick: () -> Unit,
    onItemSearchClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onUnitPriceDenominatorChange: (MeasurementUnit) -> Unit,
    asyncOperationStatus: AsyncOperationStatus,
) {
    val dataSet = uiContent.dataSet
    val source = uiContent.source
    val item = uiContent.item
    val itemList = uiContent.itemList
    val priceAnalysis = uiContent.priceAnalysis
    val autoUnitPriceDenominator = uiContent.autoUnitPriceDenominator

    var showDeletePriceConfirmDialog by rememberSaveable { mutableStateOf(false) }

    ItemSelector(
        itemName = item?.name ?: "",
        enabled = asyncOperationStatus.isNotBusy(),
        visuallyEnabled = true,
        onClick = dropUnlessResumed { onItemSearchClick() },
        // It is rare to have no item selected, but if this happens and some items are
        // defined, the user should fairly easily figure out what's happening (they just
        // need to tap this TextField to open the selector). So we show a supportingText
        // only if there are no items at all.
        // ENHANCE: Wondering if it might be friendlier to show a supportingText for the no item
        // case (with different wording to the no items at all case). It isn't common but I did hit
        // it during (what was effectively) restoring a database to a new phone in dev and was
        // momentarily disconcerted.
        supportingText =
            if (item != null || itemList.isNotEmpty()) null
            else {
                { Text(stringResource(supporting_text_no_items_in_data_set)) }
            },
    )

    Spacer(modifier = Modifier.height(16.dp).fillMaxWidth())

    // ENHANCE: I don't know if this is remotely correct, but ChatGPT suggested:
    //     var lastFoo by remember { mutableStateOf<Foo?>(null) }
    //     if (foo != null) lastFoo = foo
    // and then using:
    //     lastFoo?.let { safeFoo ->
    // to compose the contents of the AnimatedVisibility. This (might) give us consistent
    // appearance as we animate out without requiring actual ability to handle null
    // source/item inside the content, and would (if this works) actually make things mildly
    // *less* janky as the content would be *the same* not some null-based approximation.
    // But there may well be subtleties.
    VerticalAnimatedVisibility(visible = item != null && source != null) {
        Column {
            ItemSourceInfoLive(
                sharedViewModel = sharedViewModel,
                stateHolder = stateHolder,
                asyncOperationStatus = asyncOperationStatus,
                dataSet = dataSet,
                item = item,
                source = source,
                augmentedPrice =
                    priceAnalysis.augmentedPriceList.singleOrNull {
                        it.basePrice.sourceId == source?.id
                    },
                autoUnitPriceDenominator = autoUnitPriceDenominator,
                userUnitPriceDenominator = userUnitPriceDenominator,
                onEditPriceClick = onEditPriceClick,
                onViewHistoryClick = onViewHistoryClick,
                onDeletePriceClick = { showDeletePriceConfirmDialog = true },
                onUnitPriceDenominatorChange = onUnitPriceDenominatorChange,
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // ENHANCE: Just possibly we should use AnimatedVisibility here. However, it's not that
    // big a deal (but maybe do look into it) as the only way to have item be null is if
    // there *are* no items - unlike source, you can't deliberately set it to null. So this
    // is not a particularly common case and the animation would only be firing if we were
    // navigating back from an edit item screen where we've removed the last item or
    // something like that - it's not a "something changed within the screen itself"
    // animation like having source go between null and non-null is.
    if (item != null) {
        // Clicking on one of the items on this card selects its source, just as if it had
        // been selected via the source dropdown. This is technically redundant, but I found
        // myself wanting to do it all the time to quickly see the details of a price, so
        // I've implemented it. (The dropdown is still needed, as it's the only way to
        // select sources which don't appear on the price comparison card.)
        PriceComparisonCard(
            dataSet,
            source,
            priceAnalysis,
            autoUnitPriceDenominator,
            onClick = { onSelectedSourceIdChange(it) },
            asyncOperationStatus,
        )
    }

    if (showDeletePriceConfirmDialog) {
        val augmentedPrice =
            priceAnalysis.augmentedPriceList.singleOrNull { it.basePrice.sourceId == source?.id }
        if (augmentedPrice != null) {
            DeletePriceConfirmDialog(
                stateHolder,
                augmentedPrice.basePrice,
                onDismissRequest = { showDeletePriceConfirmDialog = false },
            )
        }
    }
}

@Composable
private fun DeletePriceConfirmDialog(
    stateHolder: PriceComparisonStateHolder,
    price: Price,
    onDismissRequest: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(R.string.title_delete_price),
        // We could mention in the message here that you can recover the price using the history
        // (via "Edit as new price") but it's probably best not to over-explain. We just avoid any
        // scary messages about losing data.
        text = stringResource(R.string.message_confirm_delete_price),
        confirmButtonLabel = stringResource(R.string.button_delete),
        onDismissRequest = onDismissRequest,
        onConfirmRequest = { stateHolder.deletePrice(price, stateHolder.asyncOperationStatus) },
    )
}

@Composable
private fun StalePriceIcon() {
    Icon(
        // Idea with this icon is "the 'fresh' period is over, we started a timer now it's stale".
        // ENHANCE: Just possibly create my own hourglass_middle icon and use that here instead? We
        // probably would keep to no icon for fresh rather than using hourglass top, but the
        // "tri-state metaphor" would maybe be a bit more obvious to users.
        painter = painterResource(R.drawable.baseline_hourglass_top_24),
        contentDescription = stringResource(R.string.content_description_stale_price),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun AncientPriceIcon() {
    Icon(
        // Idea with this icon is that the "stale timer" we started has now run out.
        painter = painterResource(R.drawable.baseline_hourglass_bottom_24),
        contentDescription = stringResource(R.string.content_description_ancient_price),
        tint = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun PriceComparisonCard(
    dataSet: DataSet,
    source: Source?,
    priceAnalysis: PriceAnalysis,
    autoUnitPriceDenominator: MeasurementUnit?,
    onClick: (Long) -> Unit,
    asyncOperationStatus: AsyncOperationStatus,
) {
    // ENHANCE: We could make denominator user-selectable in this list header. If so it should
    // probably offer all the user's selected units of the right type, as the unit price dropdown on
    // ItemSourceInfo does. It should probably change and be changed by alterations to the
    // denominator on the store card for consistency (as we do e.g. on the edit price screen), and
    // if neither of these is manually changed after selecting a product, we use an auto-selected
    // default.
    val locale = LocalConfiguration.current.locales[0]
    val currencyFormat = remember(dataSet, locale) { dataSet.createCurrencyFormat(locale) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        // The extra padding at the bottom compared to the top is to try to visually keep the sharp
        // corners of the table away from the rounded edges of the card.
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
        ) {
            CardTitle(
                title = stringResource(R.string.title_price_comparison),
                subtitle = stringResource(R.string.subtitle_adjusted_for_discounts_and_age),
            )

            if (priceAnalysis.augmentedPriceList.isEmpty()) {
                Text(stringResource(R.string.message_no_prices_for_item_at_source))
            } else {
                // It may be technically incorrect to show the currency symbol both in the header
                // ("£/100g") and on the individual unit prices, but I think that for practical
                // purposes this is the least confusing way to show it. An "incomplete" header
                // ("/100g") feels unclear, as does having prices which aren't marked with a
                // currency symbol.

                val headerUnitPriceDenominator =
                    autoUnitPriceDenominator.orWarn(
                        priceAnalysis.augmentedPriceList.first().unitPrice.denominator,
                        "PriceComparisonCard",
                    )
                // We use "prefix or suffix" in the header because although the prefix or suffix
                // nature of a currency symbol in a locale matters in some other places, here it is
                // appearing in isolation *without* a price next to it.
                val header =
                    listOf(
                        stringResource(R.string.label_source),
                        "${currencyFormat.prefix ?: currencyFormat.suffix ?: ""}${headerUnitPriceDenominator.perSymbol}${stringResource(headerUnitPriceDenominator.symbol)}",
                        "",
                    )
                // We use a custom content description with the idea that a screen reader may not be
                // able to read "£/oz" out correctly, particularly when it appears like that with no
                // context rather than in a sentence. Using the word "Price" instead of the currency
                // shouldn't be a problem because each individual price includes the currency
                // symbol.
                // ENHANCE: It wouldn't surprise me in the least if the localisation here is
                // unusable for some languages, but let's start here and address issues as they
                // arise. We might be better off just having a localised string on each unit with
                // the full equivalent of "Price (per) <this unit full name>".
                val headerPriceContentDescription =
                    if (headerUnitPriceDenominator.perSymbol.trim().isNotEmpty()) {
                        stringResource(
                            R.string.content_description_header_price_per,
                            stringResource(headerUnitPriceDenominator.fullName),
                        )
                    } else {
                        stringResource(
                            R.string.content_description_header_price_no_per,
                            stringResource(headerUnitPriceDenominator.fullName),
                        )
                    }
                Log.d(TAG, "headerPriceContentDescription: $headerPriceContentDescription")

                val headerTextModifiers =
                    listOf(
                        Modifier,
                        Modifier.semantics { contentDescription = headerPriceContentDescription },
                        Modifier,
                    )
                val highlightRow =
                    priceAnalysis.augmentedPriceList
                        .indexOfFirst { it.sourceName == source?.name }
                        .takeIf { it != -1 }

                val columns =
                    remember(dataSet, locale, headerUnitPriceDenominator) {
                        listOf<@Composable (AugmentedPrice) -> Unit>(
                            { augmentedPrice -> Text(augmentedPrice.sourceName) },
                            { augmentedPrice ->
                                Text(
                                    formatPrice(
                                        augmentedPrice.unitPrice
                                            .withDenominator(headerUnitPriceDenominator)
                                            .numerator,
                                        dataSet,
                                        locale,
                                    )
                                )
                            },
                            // ENHANCE: We could add blank icons here so we have a column of
                            // "judgement" icons and a column of "age class" icons. Not sure if that
                            // would look better or not.
                            { augmentedPrice ->
                                Row {
                                    PriceJudgementIcon(augmentedPrice)

                                    if (augmentedPrice.ageClass == AgeClass.STALE) {
                                        StalePriceIcon()
                                    } else if (augmentedPrice.ageClass == AgeClass.ANCIENT) {
                                        AncientPriceIcon()
                                    }
                                }
                            },
                        )
                    }
                DataTable(
                    header = header,
                    headerTextModifiers = headerTextModifiers,
                    items = priceAnalysis.augmentedPriceList,
                    columns = columns,
                    highlightRow = highlightRow,
                    // ENHANCE: It might be better to calculate the space needed for the longest
                    // unit price and the longest number of icons, then assign anything left over to
                    // the source name. In practice these simple fixed weights seem to be working
                    // quite well for now.
                    columnWeights = listOf(1.7f, 1.1f, 0.8f),
                    columnAlignments =
                        listOf(CellAlignment.Start, CellAlignment.End, CellAlignment.Start),
                    onClick =
                        if (asyncOperationStatus.isNotBusy()) {
                            { augmentedPrice -> onClick(augmentedPrice.basePrice.sourceId) }
                        } else null,
                )
            }
        }
    }
}

@Composable
private fun PriceJudgementIndicator(priceJudgement: PriceJudgement) {
    Row {
        when (priceJudgement) {
            PriceJudgement.NONE -> {}
            PriceJudgement.GOOD -> {
                GoodPriceIcon()
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.message_good_price))
            }

            PriceJudgement.OK -> {
                OkPriceIcon()
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.message_ok_price))
            }

            PriceJudgement.BAD -> {
                BadPriceIcon()
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.message_bad_price))
            }
        }
    }
}

@Composable
private fun SourcePriceCardBody(
    sharedViewModel: SharedViewModel,
    stateHolder: PriceComparisonStateHolder,
    asyncOperationStatus: AsyncOperationStatus,
    dataSet: DataSet,
    augmentedPrice: AugmentedPrice?,
    autoUnitPriceDenominator: MeasurementUnit?,
    userUnitPriceDenominator: MeasurementUnit?,
    onEditPriceClick: () -> Unit,
    onUnitPriceDenominatorChange: (MeasurementUnit) -> Unit,
) {
    // ENHANCE: When the card expands, the button(s) on the "bottom" row of the card jump
    // down instead of animating smoothly "following" the bottom of the card - probably
    // because this layout is sort of "top to bottom". I suspect this can be worked around
    // by using a box and having most of the content inside a column with
    // .align(Alignment.TopStart) and then follow that by the button row with
    // .align(Alignment.BottomCenter) or something along these lines. The trouble with the
    // code as currently structured is that the buttons are generated in conditional code
    // and getting the right layout of composables isn't trivial. It is probably worth
    // tweaking this for visual polish - it might make things clearer anyway, e.g. if we
    // factor out some sub-composables - but I'm not going to get involved with it right
    // now. We may need to attach .animateContentSize() to the Card instead of the Column.
    // All this said, because the "Store" dropdown tends to obscure this card in practice,
    // this isn't all that noticeable.
    Column(
        modifier =
            Modifier.animateContentSize()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
    ) {
        CardTitle(stringResource(R.string.title_source_price))

        if (augmentedPrice == null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.message_no_price_for_item_at_source))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FilledTonalButton(
                        onClick = dropUnlessResumed { onEditPriceClick() },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(stringResource(R.string.button_add))
                    }
                }
            }
        } else {
            val price = augmentedPrice.basePrice

            val safeAutoUnitPriceDenominator =
                autoUnitPriceDenominator.orWarn(
                    augmentedPrice.unitPrice.denominator,
                    "SourcePriceCardBody",
                )
            PackPriceAndSizeRow(
                price.price,
                price.count,
                price.quantity,
                selectUnitPriceDenominator(safeAutoUnitPriceDenominator, userUnitPriceDenominator),
                onUnitPriceDenominatorChange = onUnitPriceDenominatorChange,
                dataSet,
                asyncOperationStatus,
            )

            Row(
                modifier = Modifier.padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(storePriceGridGutterWidth),
            ) {
                LabeledItem(
                    modifier = Modifier.weight(storePriceGridLeftColumnWeight),
                    label = stringResource(R.string.label_confirmed),
                ) {
                    RelativeTimeText(augmentedPrice)
                }

                Box(
                    modifier =
                        Modifier.weight(storePriceGridRightColumnWeight)
                            .fillMaxSize()
                            .align(Alignment.CenterVertically)
                ) {
                    // TODO: Note that unlike PriceJudgementIcon(), this function does not care
                    // whether the augmentedPrice is ancient or not. This may be OK but I ought to
                    // think about it. It's also a bit confusing to have these two functions with
                    // similar names.
                    PriceJudgementIndicator(augmentedPrice.priceJudgement)
                }
            }

            if (price.notes.trim().isNotEmpty()) {
                Row(modifier = Modifier.padding(bottom = 8.dp)) {
                    LabeledItem(stringResource(R.string.label_notes)) { Text(price.notes) }
                }
            }

            EditConfirmButtons(stateHolder, asyncOperationStatus, augmentedPrice, onEditPriceClick)
        }
    }
}

@Composable
private fun ItemSourceInfoLive(
    sharedViewModel: SharedViewModel,
    stateHolder: PriceComparisonStateHolder,
    asyncOperationStatus: AsyncOperationStatus,
    dataSet: DataSet,
    item: Item?,
    source: Source?,
    augmentedPrice: AugmentedPrice?,
    autoUnitPriceDenominator: MeasurementUnit?,
    userUnitPriceDenominator: MeasurementUnit?,
    onEditPriceClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onDeletePriceClick: () -> Unit,
    onUnitPriceDenominatorChange: (MeasurementUnit) -> Unit,
) {
    // ENHANCE: Redundant with the always-composed ON_STOP handler in HomeScreen.kt (the lifecycle
    // owner here is the home NavBackStackEntry, so ON_STOP also fires when another destination
    // covers the home screen). Harmless because clearUndo() is idempotent; could be dropped in a
    // future tidy-up. The HomeScreen handler is the load-bearing one.
    OnAppLifecycleEvent { event ->
        if (event == Lifecycle.Event.ON_STOP) {
            stateHolder.clearUndo()
        }
    }

    // ENHANCE: Will we have a "special offer"/"short term price" flag and maybe associated data?
    // Gut feeling is no, how to handle expiry/deletion gets complex from UI and internal
    // perspective. It's not as if the offer duration is usually clearly stated. Free text note
    // probably can be used for this.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box {
            SourcePriceCardBody(
                sharedViewModel,
                stateHolder,
                asyncOperationStatus,
                dataSet,
                augmentedPrice,
                autoUnitPriceDenominator,
                userUnitPriceDenominator,
                onEditPriceClick,
                onUnitPriceDenominatorChange,
            )
            SourcePriceCardMenu(
                stateHolder,
                asyncOperationStatus,
                dataSet,
                item,
                source,
                augmentedPrice,
                onViewHistoryClick,
                onDeletePriceClick,
                menuModifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun SourcePriceCardMenu(
    stateHolder: PriceComparisonStateHolder,
    asyncOperationStatus: AsyncOperationStatus,
    dataSet: DataSet,
    item: Item?,
    source: Source?,
    augmentedPrice: AugmentedPrice?,
    onViewHistoryClick: () -> Unit,
    onDeletePriceClick: () -> Unit,
    @SuppressLint("ModifierParameter") menuModifier: Modifier,
) {
    val priceHistoryCount by
        remember(dataSet.id, item?.id, source?.id) {
                if (item != null && source != null) {
                    stateHolder.countPriceHistory(dataSet.id, item.id, source.id)
                } else {
                    flowOf(0L)
                }
            }
            .collectAsStateWithLifecycle(initialValue = 0L)

    OverflowMenu(modifier = menuModifier) { requestMenuClose ->
        MyDropdownMenuItem(
            text = { Text(stringResource(R.string.menu_item_view_history)) },
            enabled = asyncOperationStatus.isNotBusy() && priceHistoryCount > 0,
            onClick =
                dropUnlessResumed {
                    requestMenuClose()
                    onViewHistoryClick()
                },
        )
        MyDropdownMenuItem(
            text = { Text(stringResource(R.string.menu_item_delete_price)) },
            enabled = asyncOperationStatus.isNotBusy() && augmentedPrice != null,
            onClick = {
                requestMenuClose()
                onDeletePriceClick()
            },
        )
    }
}

@Composable
private fun EditConfirmButtons(
    stateHolder: PriceComparisonStateHolder,
    asyncOperationStatus: AsyncOperationStatus,
    augmentedPrice: AugmentedPrice,
    onEditPriceClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        FilledTonalButton(
            onClick = dropUnlessResumed { onEditPriceClick() },
            shape = MaterialTheme.shapes.small,
            enabled = asyncOperationStatus.isNotBusy(),
            colors = filledTonalButtonColorsAlwaysEnabled(),
        ) {
            Text(stringResource(R.string.button_edit))
        }

        Spacer(modifier = Modifier.width(8.dp))

        // ENHANCE: A couple of possible polish opportunities here:
        // - We should maybe disable the "Confirm" button if the label is "now", although arguably
        //   this is a bit unnecessary and leads to a small visual distraction if the user is
        //   looking at the screen when it ticks over to 1 minute and is re-enabled.
        // - We should maybe animate changes to the "Confirmed" text label if it changes due to a
        //   confirm/undo click (rather than just because time passed and it ticked to the next
        //   value). This would help make it more obvious to the user what Confirm/Undo are actually
        //   affecting.

        // The "Confirm" button is the primary button - we expect it to be the
        // button users click on most on this card (most of the time prices
        // won't have changed on subsequent visits) - so it gets the position on
        // the right.
        val showConfirmButton = stateHolder.previousPrice.value == null
        FilledTonalButton(
            /* modifier = Modifier.width(confirmButtonWidth) ,*/
            onClick = {
                if (showConfirmButton) {
                    stateHolder.confirmPrice(
                        augmentedPrice.basePrice,
                        stateHolder.asyncOperationStatus,
                    )
                } else {
                    stateHolder.undoConfirmPrice(
                        augmentedPrice.basePrice,
                        stateHolder.previousPrice.value!!,
                        stateHolder.asyncOperationStatus,
                    )
                }
            },
            shape = MaterialTheme.shapes.small,
            enabled = asyncOperationStatus.isNotBusy(),
            colors = filledTonalButtonColorsAlwaysEnabled(),
        ) {
            AnimatedContent(targetState = showConfirmButton) { showConfirm ->
                // ENHANCE: "Undo" is perhaps borderline unclear as to what it is undoing, although
                // I hope the user observing the transition from "Confirm"->"Undo" will act as a
                // strong hint. The current layout does offer enough space to have "Undo confirm" if
                // I want it, but I'm inclined to stick with a plain "Undo".
                Text(
                    if (showConfirm) stringResource(R.string.button_confirm)
                    else stringResource(R.string.button_undo)
                )
            }
        }
    }
}

@Composable
private fun filledTonalButtonColorsAlwaysEnabled() =
    ButtonDefaults.filledTonalButtonColors(
        disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        disabledContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )

@Composable
private fun RelativeTimeText(augmentedPrice: AugmentedPrice) {
    val confirmedAt = augmentedPrice.basePrice.confirmedAt
    var now by remember(confirmedAt) { mutableStateOf(Instant.now()) }
    val ageInSeconds = Duration.between(confirmedAt, now).seconds

    // This LaunchedEffect causes the *state variable* "now" to update periodically, forcing a
    // recomposition so the user can see the age increasing.
    LaunchedEffect(confirmedAt) {
        // NB: The captured ageInSeconds will *not* update in here - this coroutine is launched once
        // on the first composition for a specific value of "instant".
        while (true) {
            // ENHANCE: We could maybe sleep until "the next minute boundary" when ageInMinutes<60,
            // so we're not executing every second for the first minute when the display only has
            // minute resolution.
            val ageInMinutes = Duration.between(confirmedAt, Instant.now()).toMinutes()
            val delayDuration =
                when {
                    ageInMinutes < 1 -> 1_000L // update every second for first minute
                    ageInMinutes < 24 * 60 -> 60_000L // every minute for first day
                    else -> 60 * 60 * 1_000L // every hour after that
                }
            delay(delayDuration)
            now = Instant.now()
        }
    }

    // getRelativeTimeSpanString() returns "0 min. ago" in English for ages under 60 seconds, and
    // presumably similar in other languages, so we special-case this.
    val relativeTime =
        if (ageInSeconds < 60) stringResource(R.string.relative_time_span_string_now)
        else
            DateUtils.getRelativeTimeSpanString(
                    confirmedAt.toEpochMilli(),
                    now.toEpochMilli(),
                    DateUtils.MINUTE_IN_MILLIS,
                    DateUtils.FORMAT_ABBREV_RELATIVE,
                )
                .toString()
    // ENHANCE: I don't know if it's slightly weird to color this to indicate it's stale without
    // showing a stale icon or having some supporting text. May want to revisit this in the future.
    Text(
        relativeTime,
        color =
            if (augmentedPrice.ageClass == AgeClass.FRESH) Color.Unspecified
            else MaterialTheme.colorScheme.error,
    )
}

// This is ChatGPT-suggested code. I used to use plain AnimatedVisibility and it gave this kind of
// vertical-only animation by default, but for whatever reason that stopped working and it feels
// best to just be explicit about the animation for consistency.
@Composable
private fun VerticalAnimatedVisibility(
    visible: Boolean,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        content = content,
    )
}
