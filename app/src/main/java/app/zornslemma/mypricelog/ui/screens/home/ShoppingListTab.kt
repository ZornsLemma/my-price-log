package app.zornslemma.mypricelog.ui.screens.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavHostController
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.Price
import app.zornslemma.mypricelog.data.ShoppingListEntry
import app.zornslemma.mypricelog.data.Source
import app.zornslemma.mypricelog.domain.AugmentedPrice
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.common.UiText
import app.zornslemma.mypricelog.ui.common.isNotBusy
import app.zornslemma.mypricelog.ui.components.ConfirmDialog
import app.zornslemma.mypricelog.ui.components.MyDropdownMenuItem
import app.zornslemma.mypricelog.ui.components.OverflowMenu
import app.zornslemma.mypricelog.ui.components.PriceForQuantity
import app.zornslemma.mypricelog.ui.components.PriceJudgementIcon
import app.zornslemma.mypricelog.ui.dummyListItemHeightForFloatingActionButton
import app.zornslemma.mypricelog.ui.maxCrossedOffItemsShownInDeleteDialog
import app.zornslemma.mypricelog.ui.screenHorizontalBorder
import app.zornslemma.mypricelog.ui.screenVerticalBorder
import app.zornslemma.mypricelog.ui.shoppingListHighlightExitDelayMillis
import app.zornslemma.mypricelog.ui.shoppingListPulseFadeInDurationMillis
import app.zornslemma.mypricelog.ui.shoppingListPulseFadeOutDurationMillis
import app.zornslemma.mypricelog.ui.shoppingListPulseHoldDurationMillis
import app.zornslemma.mypricelog.ui.shoppingListPulseMaxAlpha
import kotlinx.coroutines.delay

const val SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT = "shoppingListEntryIdToHighlight"

@Composable
fun ShoppingListUiEntryListItem(
    modifier: Modifier = Modifier,
    shoppingListStateHolder: ShoppingListStateHolder,
    shoppingListUiContent: ShoppingListUiContent,
    dataSet: DataSet,
    source: Source?,
    shoppingListUiEntry: ShoppingListUiEntry,
    asyncOperationStatus: AsyncOperationStatus,
    onEditShoppingListEntryClick: () -> Unit,
    onShoppingListEntryClick: (Long) -> Unit,
    onEditPriceClick: (ShoppingListUiContent, Item, Price?, List<AugmentedPrice>) -> Unit,
) {
    var showDeleteListEntryConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val shoppingListEntry = shoppingListUiEntry.shoppingListEntry

    // The list items are a bit "busy" but I think it's mostly unavoidable. This makes it hard to
    // directly apply MD3 guidance on list items, but this formatting (derived from some initial
    // ChatGPT code) is probably not too bad.

    val clickableModifier =
        if (asyncOperationStatus.isNotBusy() && shoppingListEntry.itemId != null)
            Modifier.clickable { onShoppingListEntryClick(shoppingListEntry.itemId) }
        else Modifier
    Row(
        modifier = modifier.fillMaxWidth().then(clickableModifier).heightIn(56.dp),
        // In MD3 one- and two-line list items use vertical centring but three-line list items use
        // top alignment. Since our list items are rather variable length and potentially quite
        // long, I've gone with using top alignment all the time.
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(
            modifier = Modifier.padding(horizontal = 16.dp),
            checked = shoppingListUiEntry.done,
            onCheckedChange = {
                // We would like to invisibly disable this checkbox during an asynchronous
                // operation, as other parts of this screen do. The approach taken elsewhere is
                // to set enabled based on isNotBusy() and pass a set of colors which make
                // disabled look like enabled. However, in practice this causes subtle but
                // annoying animation glitches here and the workarounds are far more trouble
                // than they're worth for what is already an unlikely corner case. The main
                // thing is to avoid the visual glitch of the checkbox blipping to disabled and
                // back during the fast asynchronous operation, so we avoid disabling it and
                // just make the onCheckedChange() a no-op if we're still saving. This does mean
                // the user can see a ripple on the control if they tap it, but nothing actually
                // happens. This isn't the end of the world even in the unlikely event they're
                // fast enough to do it.
                if (asyncOperationStatus.isNotBusy()) {
                    shoppingListStateHolder.updateOrInsertShoppingListEntry(
                        shoppingListEntry.copy(done = !shoppingListEntry.done)
                    )
                }
            },
        )

        Column(modifier = Modifier.weight(1f).padding(end = 8.dp, top = 10.dp, bottom = 10.dp)) {
            val primaryTextColor =
                if (shoppingListUiEntry.done) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            val textDecoration = if (shoppingListUiEntry.done) TextDecoration.LineThrough else null
            Row {
                Text(
                    shoppingListUiEntry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    color = primaryTextColor,
                    textDecoration = textDecoration,
                )

                Spacer(modifier = Modifier.width(8.dp))

                val augmentedPrice = shoppingListUiEntry.augmentedPrice
                if (augmentedPrice != null) {
                    // ENHANCE: Just possibly we could use "/" instead of " for " here to save
                    // space. Maybe with zero width spaces before or after the "/" to improve the
                    // appearance when we do need to wrap. priceColumnWidth() might need tweaking
                    // to accommodate this. I am not at all sure this is a good idea though.
                    PriceForQuantity(
                        dataSet,
                        augmentedPrice.basePrice.price,
                        augmentedPrice.basePrice.count,
                        augmentedPrice.basePrice.quantity,
                        modifier = Modifier.width(priceColumnWidth()).alignByBaseline(),
                        color = primaryTextColor,
                        textDecoration = textDecoration,
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Box(modifier = Modifier.width(24.dp)) { PriceJudgementIcon(augmentedPrice) }
                }
            }

            if (shoppingListUiEntry.notes.trim().isNotEmpty()) {
                Text(
                    shoppingListUiEntry.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = textDecoration,
                )
            }
        }

        OverflowMenu { requestMenuClose ->
            // ENHANCE: I am tempted to include a "Confirm price" menu option, which (analogously to
            // the confirm button on the price tab) temporarily turns into "Undo" after a
            // confirmation. It's sensible to encourage confirming prices here: the user is likely
            // going to head over to the shelf and check the price is correct before they put the
            // item in their basket. To be honest, one reason for not implementing this right now is
            // that I'm aiming for MVP and this isn't necessary: the user can choose "Edit price"
            // and confirm there. But there's a larger issue too: unlike on the price tab, there is
            // no indication that the price has been confirmed, so if the user confirms by accident
            // they may not even realise they did it. This feels a little bit dangerous, but there
            // isn't really space (our shopping list items already feel fairly information- and
            // UI-heavy) to add a confirmation indicator. I am therefore going to leave "Confirm
            // price" out for now, see how the real world user experience is and reconsider
            // later. (Just possibly we could animate the row when the user confirms it, e.g. pulse
            // the background colour or make it "sparkle" or something. This might address the no
            // visual feedback issue, giving the user has a chance to notice and undo an accidental
            // confirmation.)
            val item =
                shoppingListUiContent.itemList.singleOrNull { it.id == shoppingListEntry.itemId }
            MyDropdownMenuItem(
                text = { Text(stringResource(R.string.menu_item_edit_price)) },
                enabled = asyncOperationStatus.isNotBusy() && item != null && source != null,
                onClick =
                    dropUnlessResumed {
                        requestMenuClose()
                        // item!! is OK because this menu item isn't enabled unless item is
                        // non-null.
                        onEditPriceClick(
                            shoppingListUiContent,
                            item!!,
                            shoppingListUiEntry.augmentedPrice?.basePrice,
                            shoppingListUiEntry.augmentedPriceList,
                        )
                    },
            )
            MyDropdownMenuItem(
                text = { Text(stringResource(R.string.menu_item_edit_list_item)) },
                enabled = asyncOperationStatus.isNotBusy(),
                onClick =
                    dropUnlessResumed {
                        requestMenuClose()
                        onEditShoppingListEntryClick()
                    },
            )
            MyDropdownMenuItem(
                text = { Text(stringResource(R.string.menu_item_delete_list_item)) },
                enabled = asyncOperationStatus.isNotBusy(),
                onClick = {
                    requestMenuClose()
                    showDeleteListEntryConfirmDialog = true
                },
            )
        }

        Spacer(modifier = Modifier.width(16.dp))
    }

    if (showDeleteListEntryConfirmDialog) {
        ConfirmDialog(
            title = stringResource(R.string.title_delete_item_from_list),
            text = stringResource(R.string.message_action_cannot_be_undone),
            confirmButtonLabel = stringResource(R.string.button_delete),
            onDismissRequest = { showDeleteListEntryConfirmDialog = false },
            onConfirmRequest = {
                shoppingListStateHolder.deleteShoppingListEntry(shoppingListEntry.id)
            },
        )
    }
}

// ENHANCE: We need to format the shopping list with a pseudo-table structure, so prices (where we
// have them) line up neatly between different items. Theoretically we might be able to do some
// whole-list analysis and try to find some "optimal" way to split up the space left over after we
// allocate space for the checkbox and price judgement icon and overflow menu, but this feels
// horrifically complex and isn't even likely to give great results. For now, we allocate the right
// amount of space for "the first line of a fairly verbose price" and go with that. I do mostly
// understand this code, but it is essentially the result of asking ChatGPT to iterate.
@Composable
fun priceColumnWidth(): Dp {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val text = stringResource(R.string.measure_price_for)
    val style = MaterialTheme.typography.bodyMedium

    return remember(style, density) {
        with(density) { textMeasurer.measure(text = text, style = style).size.width.toDp() + 8.dp }
    }
}

@Composable
fun ShoppingListTab(
    stateHolder: ShoppingListStateHolder,
    navController: NavHostController,
    asyncOperationStatus: AsyncOperationStatus,
    onEditShoppingListEntryClick: (ShoppingListUiContent, ShoppingListEntry) -> Unit,
    onShoppingListEntryClick: (ShoppingListUiContent, Long) -> Unit,
    shoppingListLazyListState: LazyListState,
    onEditPriceClick: (ShoppingListUiContent, Item, Price?, List<AugmentedPrice>) -> Unit,
) {
    val uiContent = stateHolder.uiContentFlow.collectAsStateWithLifecycle().value

    if (uiContent != null) {
        // The highlight hand-off works in two stages: an id arrives via the saved state handle, we
        // scroll to it, and only then do we pulse it (see the LaunchedEffects below).
        var shoppingListEntryIdToPulse by remember { mutableStateOf<Long?>(null) }
        val pulseAnimation = remember { Animatable(0f) }
        var showDeleteDoneConfirmationDialog by rememberSaveable { mutableStateOf(false) }

        val sortedShoppingListEntryList = uiContent.sortedShoppingListEntryList
        val doneEntryCount = sortedShoppingListEntryList.count { it.done }

        if (sortedShoppingListEntryList.isEmpty()) {
            Text(
                modifier = Modifier.padding(horizontal = screenHorizontalBorder, vertical = 16.dp),
                text = stringResource(R.string.message_shopping_list_is_empty),
            )
        } else {
            LazyColumn(
                modifier = Modifier.animateContentSize(),
                contentPadding =
                    PaddingValues(top = screenVerticalBorder + 8.dp, bottom = screenVerticalBorder),
                state = shoppingListLazyListState,
            ) {
                itemsIndexed(
                    items = sortedShoppingListEntryList,
                    key = { _, it -> it.shoppingListEntry.id },
                ) { index, shoppingListUiEntry ->
                    val shoppingListEntry = shoppingListUiEntry.shoppingListEntry
                    val priority = sortedShoppingListEntryList[index].shoppingListEntry.priority
                    if (
                        index == 0 ||
                            sortedShoppingListEntryList[index - 1].shoppingListEntry.priority !=
                                priority
                    ) {
                        ShoppingListHeader(stringResource(priority.headerResource), index == 0)
                    }

                    ShoppingListUiEntryListItem(
                        modifier =
                            Modifier.animateItem()
                                .then(
                                    if (shoppingListEntryIdToPulse == shoppingListEntry.id)
                                        Modifier.background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(
                                                alpha = pulseAnimation.value
                                            )
                                        )
                                    else Modifier
                                ),
                        stateHolder,
                        uiContent,
                        uiContent.dataSet,
                        uiContent.source,
                        shoppingListUiEntry,
                        asyncOperationStatus = asyncOperationStatus,
                        { onEditShoppingListEntryClick(uiContent, shoppingListEntry) },
                        onShoppingListEntryClick = { itemId ->
                            onShoppingListEntryClick(uiContent, itemId)
                        },
                        onEditPriceClick = onEditPriceClick,
                    )
                }

                // ENHANCE: It might be nice to animate this appearing and disappearing, but I'm not
                // sure it's actually a good idea. It also appears a little fiddly to avoid showing
                // "0 items" during a transition, so I'm not doing this now.
                if (doneEntryCount > 0) {
                    item(key = "crossed_off_items_surface") {
                        Spacer(Modifier.height(16.dp))
                        CrossedOffItemsSurface(
                            doneEntryCount,
                            onDeleteClick = { showDeleteDoneConfirmationDialog = true },
                            enabled = asyncOperationStatus.isNotBusy(),
                        )
                    }
                }

                item(key = "final_spacer") {
                    Spacer(
                        Modifier.height(
                            dummyListItemHeightForFloatingActionButton - screenVerticalBorder
                        )
                    )
                }
            }

            val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
            val shoppingListEntryIdToHighlight =
                savedStateHandle
                    ?.getStateFlow<Long?>(SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT, null)
                    ?.collectAsState()
                    ?.value

            LaunchedEffect(sortedShoppingListEntryList, shoppingListEntryIdToHighlight) {
                if (shoppingListEntryIdToHighlight != null) {

                    val targetIndex =
                        sortedShoppingListEntryList.indexOfFirst {
                            it.shoppingListEntry.id == shoppingListEntryIdToHighlight
                        }
                    if (targetIndex >= 0) {
                        // We scroll the list instantaneously, so that with luck as the outgoing
                        // screen animates away, it looks like this screen is already in the right
                        // place.
                        // ENHANCE: This brings the item to the top of the viewport (or as near as
                        // it can for things which are towards the end of the list). This might be
                        // ideal, but it might be better for the user's spatial model of the list if
                        // we didn't scroll at all if the item was already on screen. It might also
                        // be better to scroll the list so the item is near the centre of the
                        // screen. I think there's potentially quite a lot of code complexity here
                        // (note that shoppingListLazyListState.layoutInfo.visibleItemsInfo will
                        // tell us if an item is *partially* visible but not if it's entirely
                        // visible, which is what we need here) so I'm going to resolve the genuine
                        // UI doubt by choosing the simplest code for the moment.
                        shoppingListLazyListState.scrollToItem(targetIndex)

                        // We wait for the outgoing screen animation to finish, so as to avoid it
                        // distracting the user's attention away from our highlight.
                        delay(shoppingListHighlightExitDelayMillis)

                        // We deliberately scroll instantaneously rather than animating the scroll:
                        // an animated scroll on top of the outgoing screen transition reads as
                        // three separate mechanical steps (outgoing screen leaves, list scrolls,
                        // item highlights) rather than one smooth transition. The pulse below is
                        // what actually draws the eye to the item.

                        // Now we're ready to pulse the item.
                        shoppingListEntryIdToPulse = shoppingListEntryIdToHighlight

                        savedStateHandle[SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT] = null
                    }
                }
            }

            LaunchedEffect(shoppingListEntryIdToPulse) {
                if (shoppingListEntryIdToPulse != null) {
                    pulseAnimation.snapTo(0f)
                    pulseAnimation.animateTo(
                        shoppingListPulseMaxAlpha,
                        tween(
                            durationMillis = shoppingListPulseFadeInDurationMillis,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                    delay(shoppingListPulseHoldDurationMillis)

                    pulseAnimation.animateTo(
                        0f,
                        tween(
                            durationMillis = shoppingListPulseFadeOutDurationMillis,
                            easing = LinearOutSlowInEasing,
                        ),
                    )
                    shoppingListEntryIdToPulse = null
                }
            }

            if (showDeleteDoneConfirmationDialog) {
                DeleteCrossedOffItemsDialog(
                    crossedOffItemNames =
                        sortedShoppingListEntryList.filter { it.done }.map { it.name },
                    onDismissRequest = { showDeleteDoneConfirmationDialog = false },
                    onConfirmRequest = {
                        stateHolder.deleteDoneShoppingListEntries(uiContent.dataSet.id)
                    },
                )
            }
        }
    }
}

// The confirmation shown before deleting every crossed-off item. When there are only a few such
// items we list their names, so the user can spot one they crossed off by accident; above
// maxCrossedOffItemsShownInDeleteDialog we show just the count, because a long list would make the
// dialog unwieldy and the user is unlikely to read that many names carefully anyway. The list is
// scrollable purely as an emergency fallback for extreme cases (very large fonts, long names).
@Composable
private fun DeleteCrossedOffItemsDialog(
    crossedOffItemNames: List<String>,
    onDismissRequest: () -> Unit,
    onConfirmRequest: () -> Unit,
) {
    AlertDialog(
        title = { Text(stringResource(R.string.title_delete_crossed_off_items)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (crossedOffItemNames.size <= maxCrossedOffItemsShownInDeleteDialog) {
                    Text(stringResource(R.string.message_following_items_will_be_deleted))
                    Spacer(Modifier.height(8.dp))
                    crossedOffItemNames.forEach { name -> Text(name) }
                } else {
                    Text(
                        pluralStringResource(
                            R.plurals.message_x_crossed_off_items_will_be_deleted,
                            crossedOffItemNames.size,
                            crossedOffItemNames.size,
                        )
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.message_action_cannot_be_undone))
            }
        },
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(R.string.button_cancel)) }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismissRequest()
                    onConfirmRequest()
                }
            ) {
                Text(stringResource(R.string.button_delete))
            }
        },
    )
}

@Composable
fun ShoppingListHeader(text: String, isFirstListItem: Boolean) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier =
            Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = if (isFirstListItem) 0.dp else 16.dp,
                bottom = 8.dp,
            ),
    )
}

// ChatGPT gave me the layout details for this, I have lightly tweaked them. I couldn't find any
// explicit MD3 guidance. This surface is MD3-ish but not necessarily a formal MD3 thing.
@Composable
fun CrossedOffItemsSurface(doneEntryCount: Int, onDeleteClick: () -> Unit, enabled: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                    UiText.PluralsRes(
                            R.plurals.message_x_items_crossed_off,
                            doneEntryCount,
                            listOf(doneEntryCount),
                        )
                        .asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.weight(1f))

            val textButtonColors = ButtonDefaults.textButtonColors()
            TextButton(
                onClick = onDeleteClick,
                enabled = enabled,
                // To avoid visual distractions, we don't actually want this to change colour when
                // it's disabled.
                colors =
                    textButtonColors.copy(
                        disabledContentColor = textButtonColors.contentColor,
                        disabledContainerColor = textButtonColors.containerColor,
                    ),
            ) {
                Text(stringResource(R.string.button_delete))
            }
        }
    }
}
