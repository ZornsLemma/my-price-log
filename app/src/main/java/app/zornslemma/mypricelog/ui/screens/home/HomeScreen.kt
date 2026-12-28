@file:OptIn(ExperimentalMaterial3Api::class)

package app.zornslemma.mypricelog.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import app.zornslemma.mypricelog.domain.MeasurementUnit
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatusManager
import app.zornslemma.mypricelog.ui.common.isNotBusy
import app.zornslemma.mypricelog.ui.common.rememberSortedByLocale
import app.zornslemma.mypricelog.ui.common.sortedByLocale
import app.zornslemma.mypricelog.ui.components.AsyncOperationErrorAlertDialog
import app.zornslemma.mypricelog.ui.components.MyDropdownMenuItem
import app.zornslemma.mypricelog.ui.components.MyExposedDropdownMenuBox
import app.zornslemma.mypricelog.ui.components.SharedViewModel
import app.zornslemma.mypricelog.ui.homeScreenTabCrossfadeDurationMillis
import app.zornslemma.mypricelog.ui.listItemHorizontalPadding
import app.zornslemma.mypricelog.ui.maxNavigationDrawerWidth
import app.zornslemma.mypricelog.ui.oneLineListItemHeight
import app.zornslemma.mypricelog.ui.screenHorizontalBorder
import app.zornslemma.mypricelog.ui.screenVerticalBorder
import kotlinx.coroutines.launch

private enum class HomeScreenTab(val id: Long) {
    PRICE_COMPARISON(0),
    SHOPPING_LIST(1);

    companion object {
        fun fromId(id: Long): HomeScreenTab {
            return entries.firstOrNull { it.id == id } ?: PRICE_COMPARISON
        }
    }
}

@Composable
fun HomeScreen(
    sharedViewModel: SharedViewModel,
    viewModel: HomeViewModel,
    priceComparisonStateHolder: PriceComparisonStateHolder,
    shoppingListStateHolder: ShoppingListStateHolder,
    navController: NavHostController,
    onPriceComparisonEditPriceClick: (PriceComparisonUiContent, MeasurementUnit?) -> Unit,
    onShoppingListEditPriceClick:
        (ShoppingListUiContent, Item, Price?, List<AugmentedPrice>) -> Unit,
    onItemSearchClick: (HomeScreenUiContent) -> Unit,
    onViewHistoryClick: (PriceComparisonUiContent, MeasurementUnit?) -> Unit,
    onEditDataSetsClick: (HomeScreenUiContent) -> Unit,
    onEditItemsClick: (HomeScreenUiContent) -> Unit,
    onEditSourcesClick: (HomeScreenUiContent) -> Unit,
    onSettingsClick: () -> Unit,
    onShoppingListAddClick: (HomeScreenUiContent, ShoppingListUiContent?) -> Unit,
    onEditShoppingListEntryClick: (ShoppingListUiContent, ShoppingListEntry) -> Unit,
    onShoppingListEntryClick: (ShoppingListUiContent, Long) -> Unit,
) {
    HomeScreenStateManager(viewModel)

    val uiContent = viewModel.uiContentStateFlow.collectAsStateWithLifecycle().value
    val asyncOperationStatus by viewModel.asyncOperationStatus.collectAsStateWithLifecycle()

    // In order to improve the UI appearance when the app first starts up, we don't compose anything
    // at all here until we're confident we have all the necessary data, leaving the screen blank
    // instead. This avoids the appearance of a blank screen followed a few ms later by the app
    // title bar and the tab headers followed a few ms later by the selected tab's content. We don't
    // wait for both tabs as we don't want to delay the appearance of the home screen unnecessarily.
    // Both tabs have eager StateFlows so we'll likely have the other tab populated by the time the
    // user can select it anyway.
    //
    // ENHANCE: If the initially invisible tab's flow is slow on initial load and the user switches
    // back and forth between the two tabs, the slow one will never finish because it keeps getting
    // restarted, and its StateFlow will never be populated. In practice this isn't a big deal. I
    // think this happens because changing the currently selected tab emits a new prefsFlow value,
    // which restarts the flow processing. Trying to stop this happening is likely to be more
    // trouble than it's worth for a practical non-issue, but it feels a little inelegant. (Adding a
    // debugDelay(5000) to one flow, selecting the other tab, re-starting the app and flicking back
    // and forth will demonstrate this.)

    if (uiContent == null) {
        // Just leave the home screen blank.
        return
    }

    val selectedTab =
        if (uiContent.settings.shoppingListEnabled)
            HomeScreenTab.fromId(uiContent.prefs.selectedHomeScreenTabIndex)
        else HomeScreenTab.PRICE_COMPARISON

    var showBlankHomeScreen by rememberSaveable { mutableStateOf(true) }
    if (showBlankHomeScreen) {
        val selectedTabHasData =
            when (selectedTab) {
                HomeScreenTab.PRICE_COMPARISON ->
                    priceComparisonStateHolder.uiContentFlow
                        .collectAsStateWithLifecycle(null)
                        .value != null
                HomeScreenTab.SHOPPING_LIST ->
                    shoppingListStateHolder.uiContentFlow.collectAsStateWithLifecycle(null).value !=
                        null
            }
        // A null data set is a valid loaded state (e.g. no collections, or the
        // selected collection was deleted), not a sign that data is still loading.
        if (selectedTabHasData || uiContent.dataSet == null) {
            showBlankHomeScreen = false
        }
    }

    if (showBlankHomeScreen) {
        // Just leave the home screen blank.
        return
    }

    // Unlike GeneralEditScreen(), we don't try to trap "back" and show a busy snackbar. We
    // probably could but:
    // - The data is saved as soon as it's entered - it's just a confirm/undo confirm or a
    // shopping list done/not done toggle. There isn't a lot of state to lose if the user does
    // go back and the save doesn't complete.
    // - "Back" from the home screen would leave the app. It's not so clear we should even try
    //   to stop the user doing that.
    // - The user can use the home or overview buttons/gestures to leave the app, and we
    //   probably can't and almost certainly shouldn't trap those if we are saving. (They can
    //   also do this during GeneralEditScreen too. It's just that there "back" has an in-app
    //   meaning and is a particularly expected case where we can reasonably interfere.)
    // - A slow save is extremely unlikely anyway.

    // Remove any pending undo opportunity when the home screen is no longer visible. The lifecycle
    // owner inside a navigation destination is the home NavBackStackEntry, so ON_STOP fires both
    // when the app is backgrounded and when another destination (e.g. the product selector) covers
    // the home screen.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                priceComparisonStateHolder.clearUndo()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val dataSet = uiContent.dataSet
    val floatingActionButton: (@Composable () -> Unit) =
        if (dataSet == null || selectedTab != HomeScreenTab.SHOPPING_LIST) {
            {}
        } else {
            @Composable {
                // The commented out options here would (I think) be MD3 compliant (picking the
                // "default" colour combination) but they seem to be the defaults anyway.
                FloatingActionButton(
                    onClick =
                        dropUnlessResumed {
                            onShoppingListAddClick(
                                uiContent,
                                shoppingListStateHolder.uiContentFlow.value,
                            )
                        }
                    // containerColor = MaterialTheme.colorScheme.primaryContainer,
                    // contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    // shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        // modifier = Modifier.size(24.dp),
                        imageVector = Icons.Default.Add,
                        contentDescription =
                            stringResource(R.string.content_description_add_to_shopping_list),
                    )
                }
            }
        }

    val dataSetListSorted = uiContent.dataSetList.rememberSortedByLocale { it.name }
    HomeScreenNavigationDrawer(
        drawerState,
        dataSet,
        dataSetListSorted,
        onSelectedDataSetIdChange = { it: Long ->
            priceComparisonStateHolder.clearUndo()
            viewModel.setSelectedDataSetId(it)
        },
    ) {
        HomeScreenScaffold(
            floatingActionButton,
            drawerState,
            dataSet,
            onEditDataSetsClick = { onEditDataSetsClick(uiContent) },
            onEditItemsClick = { onEditItemsClick(uiContent) },
            onEditSourcesClick = { onEditSourcesClick(uiContent) },
            onSettingsClick = onSettingsClick,
            asyncOperationStatus = asyncOperationStatus,
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
            ) {
                if (dataSet == null) {
                    Column(
                        modifier =
                            Modifier.padding(
                                horizontal = screenHorizontalBorder,
                                vertical = screenVerticalBorder,
                            )
                    ) {
                        // These are corner cases, caused by the current data set being deleted or
                        // all data sets being deleted. It wouldn't technically hurt to show the
                        // normal screen content, but it seems friendlier to explain what's going
                        // on.
                        if (uiContent.dataSetList.isEmpty()) {
                            Text(stringResource(R.string.message_no_data_sets))
                        } else {
                            Text(stringResource(R.string.message_no_data_set_selected))
                        }
                    }
                } else {
                    HomeScreenContent(
                        sharedViewModel,
                        viewModel,
                        priceComparisonStateHolder,
                        shoppingListStateHolder,
                        navController,
                        onPriceComparisonEditPriceClick,
                        onShoppingListEditPriceClick,
                        onItemSearchClick,
                        onViewHistoryClick,
                        onEditShoppingListEntryClick,
                        onShoppingListEntryClick,
                        uiContent,
                        selectedTab,
                        asyncOperationStatus,
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreenNavigationDrawer(
    drawerState: DrawerState,
    dataSet: DataSet?,
    dataSetListSorted: List<DataSet>,
    onSelectedDataSetIdChange: (Long) -> Unit,
    content: @Composable () -> Unit,
) {
    // ENHANCE: Navigation drawer is being deprecated in favour of expanded navigation rail in
    // Material 3 Expressive from May 2025. However, it appears to be a rotten fit for my
    // requirements here - it wants (in its non-expanded form) to be permanently on screen, and I
    // don't have the space, and it seems to be intended for "a few" designer-selected things, not
    // maybe 5-10+ user-defined categories. It also seems to want to live at the bottom of the
    // screen on a portrait smartphone layout. So I am going to stick with the navigation drawer for
    // now.

    val coroutineScope = rememberCoroutineScope()

    // ENHANCE: The navigation drawer appears to flicker in very briefly on the first composition
    // when the app is opened "cold". ChatGPT and Grok both tell me this is a known issue and offer
    // workarounds which don't work at all. I will just live with it for now. (Not composing
    // ModalNavigationDrawer until the first time the user clicks on the hamburger menu sort of
    // works, but the first appearance of the drawer is then ugly/badly animated somehow, so it's
    // probably worse than the problem it's trying to fix.) - This *may* have been fixed by changing
    // to the ModalDrawerSheet version which takes a drawerState, but I'm not sure yet.
    val screenWidthDp =
        with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            // We cap the drawer width at 2/3 of the screen width because although it's not MD3
            // standard, I really don't like the default behaviour of it taking the full screen
            // width on a portrait smartphone. If nothing else, that makes how to dismiss it feel
            // less discoverable.
            // ENHANCE: I just checked and GMail appears to use 3/4 of the screen width, so maybe
            // copy that.
            ModalDrawerSheet(
                drawerState = drawerState,
                modifier =
                    Modifier.wrapContentWidth()
                        .widthIn(max = min(screenWidthDp * 2f / 3f, maxNavigationDrawerWidth)),
            ) {
                Column {
                    Box(
                        modifier =
                            Modifier.height(oneLineListItemHeight)
                                .padding(start = listItemHorizontalPadding),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = stringResource(R.string.label_data_set),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    LazyColumn {
                        items(dataSetListSorted) { item ->
                            val selected = dataSet?.id == item.id
                            NavigationDrawerItem(
                                modifier =
                                    Modifier.padding(horizontal = 12.dp)
                                        .height(oneLineListItemHeight),
                                label = {
                                    Text(
                                        item.name,
                                        // color = if (selected)
                                        // MaterialTheme.colorScheme.onSecondaryContainer else
                                        // MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                selected = selected,
                                onClick = {
                                    coroutineScope.launch {
                                        onSelectedDataSetIdChange(item.id)
                                        drawerState.close()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
    ) {
        content()
    }
}

@Composable
fun HomeScreenScaffold(
    floatingActionButton: @Composable (() -> Unit) = {},
    drawerState: DrawerState,
    dataSet: DataSet?,
    onEditDataSetsClick: () -> Unit,
    onEditItemsClick: () -> Unit,
    onEditSourcesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    asyncOperationStatus: AsyncOperationStatus,
    content: @Composable (innerPadding: PaddingValues) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                // We will almost always have a DataSet to show the name of, but we might as well
                // show the app name if we don't.
                title = { Text(dataSet?.name ?: stringResource(R.string.app_name)) },
                navigationIcon = {
                    IconButton(
                        enabled = asyncOperationStatus.isNotBusy(),
                        onClick = { coroutineScope.launch { drawerState.open() } },
                        // To avoid visual distractions, we don't actually want this to change
                        // colour when it's disabled.
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                disabledContentColor = LocalContentColor.current
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription =
                                stringResource(R.string.content_description_open_drawer),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.content_description_menu),
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        MyDropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_item_edit_data_sets)) },
                            enabled = asyncOperationStatus.isNotBusy(),
                            onClick =
                                dropUnlessResumed {
                                    menuExpanded = false
                                    onEditDataSetsClick()
                                },
                        )
                        MyDropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_item_edit_items)) },
                            enabled = asyncOperationStatus.isNotBusy() && dataSet != null,
                            onClick =
                                dropUnlessResumed {
                                    menuExpanded = false
                                    onEditItemsClick()
                                },
                        )
                        MyDropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_item_edit_sources)) },
                            enabled = asyncOperationStatus.isNotBusy() && dataSet != null,
                            onClick =
                                dropUnlessResumed {
                                    menuExpanded = false
                                    onEditSourcesClick()
                                },
                        )
                        MyDropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_item_settings)) },
                            enabled = asyncOperationStatus.isNotBusy(),
                            onClick =
                                dropUnlessResumed {
                                    menuExpanded = false
                                    onSettingsClick()
                                },
                        )
                    }
                },
            )
        },
        floatingActionButton = floatingActionButton,
    ) { innerPadding ->
        content(innerPadding)
    }
}

@Composable
private fun HomeScreenContent(
    sharedViewModel: SharedViewModel,
    viewModel: HomeViewModel,
    priceComparisonStateHolder: PriceComparisonStateHolder,
    shoppingListStateHolder: ShoppingListStateHolder,
    navController: NavHostController,
    onPriceComparisonEditPriceClick: (PriceComparisonUiContent, MeasurementUnit?) -> Unit,
    onShoppingListEditPriceClick:
        (ShoppingListUiContent, Item, Price?, List<AugmentedPrice>) -> Unit,
    onItemSearchClick: (HomeScreenUiContent) -> Unit,
    onViewHistoryClick: (PriceComparisonUiContent, MeasurementUnit?) -> Unit,
    onEditShoppingListEntryClick: (ShoppingListUiContent, ShoppingListEntry) -> Unit,
    onShoppingListEntryClick: (ShoppingListUiContent, Long) -> Unit,
    uiContent: HomeScreenUiContent,
    selectedTab: HomeScreenTab,
    asyncOperationStatus: AsyncOperationStatus,
) {
    Spacer(modifier = Modifier.height(screenVerticalBorder))

    SourceSelector(
        asyncOperationStatus,
        uiContent.source,
        uiContent.sourceList,
        onSelectedSourceIdChange = { it: Long ->
            priceComparisonStateHolder.clearUndo()
            viewModel.setSelectedSourceId(it)
        },
        modifier = Modifier.padding(horizontal = screenHorizontalBorder),
    )

    if (uiContent.settings.shoppingListEnabled) {
        Spacer(modifier = Modifier.height(16.dp))

        fun selectTab(tab: HomeScreenTab) {
            if (selectedTab != tab) {
                viewModel.priceComparisonTabStateHolder.clearUndo()
                viewModel.setSelectedHomeScreenTabIndex(tab.id)
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab.id.toInt(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Tab(
                selected = selectedTab == HomeScreenTab.PRICE_COMPARISON,
                onClick = { selectTab(HomeScreenTab.PRICE_COMPARISON) },
                text = { Text(stringResource(R.string.label_prices)) },
            )
            Tab(
                selected = selectedTab == HomeScreenTab.SHOPPING_LIST,
                onClick = { selectTab(HomeScreenTab.SHOPPING_LIST) },
                text = { Text(stringResource(R.string.label_shopping_list)) },
            )
        }
    }

    var priceComparisonScrollState = rememberScrollState()
    val shoppingListLazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Crossfade(
        targetState = selectedTab,
        animationSpec = tween(durationMillis = homeScreenTabCrossfadeDurationMillis),
    ) { selectedTab ->
        when (selectedTab) {
            HomeScreenTab.PRICE_COMPARISON ->
                PriceComparisonTab(
                    sharedViewModel,
                    priceComparisonStateHolder,
                    onSelectedSourceIdChange = { viewModel.setSelectedSourceId(it) },
                    onPriceComparisonEditPriceClick,
                    onItemSearchClick = { onItemSearchClick(uiContent) },
                    onViewHistoryClick,
                    priceComparisonScrollState,
                )

            HomeScreenTab.SHOPPING_LIST ->
                ShoppingListTab(
                    shoppingListStateHolder,
                    navController,
                    asyncOperationStatus,
                    onEditShoppingListEntryClick,
                    onShoppingListEntryClick = { shoppingListUiContent, itemId ->
                        coroutineScope.launch {
                            onShoppingListEntryClick(shoppingListUiContent, itemId)
                            priceComparisonScrollState.scrollTo(0)
                            viewModel.setSelectedHomeScreenTabIndex(
                                HomeScreenTab.PRICE_COMPARISON.id
                            )
                        }
                    },
                    shoppingListLazyListState,
                    onShoppingListEditPriceClick,
                )
        }
    }
}

@Composable
private fun SourceSelector(
    asyncOperationStatus: AsyncOperationStatus,
    source: Source?,
    sourceList: List<Source>,
    onSelectedSourceIdChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // If sourceList is empty this will generate a single-item menu with just "None" in,
    // but that is probably better than the "skeleton" menu we get with no items in.
    val locale = LocalConfiguration.current.locales[0]
    val sourceNameNone = stringResource(R.string.source_name_none)
    val sourceListSorted =
        remember(sourceNameNone, sourceList, locale) {
            listOf(Pair(sourceIdNone, sourceNameNone)) +
                sourceList.sortedByLocale({ it.name }, locale).map { Pair(it.id, it.name) }
        }
    // ENHANCE: I did wonder if MyExposedDropdownMenuBox should allow null IDs in "items" to
    // avoid the need for the sourceIdNone hack here, but I really didn't want to have to make
    // every user of it be null-tolerant when it won't hand you a null itself unless you gave it
    // one in the input item list. I did try wrapping the null inside a simple Nullable<T> so it
    // could "pass through" MyExposedDropdownMenuBox without altering the API and I think the
    // idea is sound but I started to run into incomprehensible "out"/covariance stuff and it
    // just felt too much just to fix this where sourceIdNone is an easy hack.
    MyExposedDropdownMenuBox(
        modifier = modifier.fillMaxWidth(),
        // Note that if source is null, we pass that null through to selectedId so the dropdown
        // starts off with nothing selected and the "Store" label expands to form a large "prompt".
        // We could turn null into sourceIdNone and have "None" shown, but it's probably nicer this
        // way.
        selectedId = source?.id, /* ?: sourceIdNone */
        onItemSelected = { onSelectedSourceIdChange(it) },
        label = { Text(stringResource(R.string.label_source)) },
        // It's normal to have no source selected, but if there are no sources defined at all it
        // seems best to offer the user a hint.
        supportingText =
            if (sourceList.isNotEmpty()) null
            else {
                { Text(stringResource(R.string.supporting_text_no_sources_in_data_set)) }
            },
        items = sourceListSorted,
        getId = { it.first },
        getItemText = { it.second },
        getItemEnabled = { asyncOperationStatus.isNotBusy() },
    )
}

@Composable
fun HomeScreenStateManager(homeViewModel: HomeViewModel) {
    var showErrorDialogMessage by rememberSaveable { mutableStateOf<String?>(null) }

    AsyncOperationStatusManager(
        homeViewModel.asyncOperationStatus,
        onError = { message -> showErrorDialogMessage = message },
    )

    if (showErrorDialogMessage != null) {
        AsyncOperationErrorAlertDialog(
            onDismissRequest = { showErrorDialogMessage = null },
            message = showErrorDialogMessage!!,
        )
    }
}
