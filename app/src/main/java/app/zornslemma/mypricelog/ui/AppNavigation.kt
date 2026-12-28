package app.zornslemma.mypricelog.ui

import android.app.Activity
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisallowComposableCalls
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.app.MyApplication
import app.zornslemma.mypricelog.app.safeRestartApp
import app.zornslemma.mypricelog.data.EditableShoppingListEntry
import app.zornslemma.mypricelog.data.backupDatabase
import app.zornslemma.mypricelog.data.restoreDatabase
import app.zornslemma.mypricelog.data.toEditable
import app.zornslemma.mypricelog.debug.myRequire
import app.zornslemma.mypricelog.ui.common.findExistingShoppingListEntry
import app.zornslemma.mypricelog.ui.common.setSelectedDataSetIdKeepingSourceAsync
import app.zornslemma.mypricelog.ui.common.setSelectedItemIdAsync
import app.zornslemma.mypricelog.ui.common.setSelectedSourceIdAsync
import app.zornslemma.mypricelog.ui.components.SharedViewModel
import app.zornslemma.mypricelog.ui.components.generalselector.GeneralSelectorScreen
import app.zornslemma.mypricelog.ui.components.topAppBarTitle
import app.zornslemma.mypricelog.ui.screens.about.AboutScreen
import app.zornslemma.mypricelog.ui.screens.editdataset.EditDataSetScreen
import app.zornslemma.mypricelog.ui.screens.editdataset.EditDataSetViewModel
import app.zornslemma.mypricelog.ui.screens.edititem.EditItemScreen
import app.zornslemma.mypricelog.ui.screens.edititem.EditItemScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.edititem.EditItemViewModel
import app.zornslemma.mypricelog.ui.screens.editprice.EditPriceScreen
import app.zornslemma.mypricelog.ui.screens.editprice.EditPriceViewModel
import app.zornslemma.mypricelog.ui.screens.editshoppinglistentry.EditShoppingListEntryScreen
import app.zornslemma.mypricelog.ui.screens.editshoppinglistentry.EditShoppingListEntryViewModel
import app.zornslemma.mypricelog.ui.screens.editshoppinglistentry.SELECTED_SHOPPING_LIST_ITEM
import app.zornslemma.mypricelog.ui.screens.editsource.EditSourceScreen
import app.zornslemma.mypricelog.ui.screens.editsource.EditSourceViewModel
import app.zornslemma.mypricelog.ui.screens.home.HomeScreen
import app.zornslemma.mypricelog.ui.screens.home.HomeViewModel
import app.zornslemma.mypricelog.ui.screens.home.SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT
import app.zornslemma.mypricelog.ui.screens.legal.LegalScreen
import app.zornslemma.mypricelog.ui.screens.selectdataset.SelectDataSetViewModel
import app.zornslemma.mypricelog.ui.screens.selectitem.SelectItemScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.selectitem.SelectItemViewModel
import app.zornslemma.mypricelog.ui.screens.selectshoppinglistitem.Mode
import app.zornslemma.mypricelog.ui.screens.selectshoppinglistitem.SelectShoppingListItemScreen
import app.zornslemma.mypricelog.ui.screens.selectshoppinglistitem.SelectShoppingListItemViewModel
import app.zornslemma.mypricelog.ui.screens.selectsource.SelectSourceScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.selectsource.SelectSourceViewModel
import app.zornslemma.mypricelog.ui.screens.settings.SettingsScreen
import app.zornslemma.mypricelog.ui.screens.settings.SettingsViewModel
import app.zornslemma.mypricelog.ui.screens.viewpricehistory.ViewPriceHistoryScreen
import app.zornslemma.mypricelog.ui.screens.viewpricehistory.ViewPriceHistoryScreenStaticContent
import app.zornslemma.mypricelog.ui.screens.viewpricehistory.ViewPriceHistoryViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val sharedViewModel: SharedViewModel = viewModel()

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showRestartDialog by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val backupLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
            onResult = { uri ->
                if (uri != null) {
                    scope.launch(Dispatchers.IO) {
                        try {
                            backupDatabase(context, uri)
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                errorMessage =
                                    e.localizedMessage
                                        ?: context.getString(
                                            R.string.message_an_unknown_error_occurred
                                        )
                            }
                        }
                    }
                }
            },
        )

    val restoreLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
            onResult = { uri ->
                if (uri != null) {
                    scope.launch(Dispatchers.IO) {
                        try {
                            restoreDatabase(context, uri)
                            // All sorts of internal state is probably outdated. This is a rare
                            // operation and we don't want to massively complicate our code (e.g.
                            // the flows feeding the home screen) to handle it, so we just force a
                            // restart.
                            showRestartDialog = true
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                errorMessage =
                                    e.localizedMessage
                                        ?: context.getString(
                                            R.string.message_an_unknown_error_occurred
                                        )
                            }
                        }
                    }
                }
            },
        )

    NavHost(navController = navController, startDestination = "home") {
        // ENHANCE: It might be good to look at adding a fade to some of these animations - maybe a
        // fade added to the "top" screen and perhaps a fade added to the "bottom" screen as well. I
        // don't think it's a huge deal and it is "correct", but the border on the incoming screen
        // can - if you're really looking at the transition with paranoid eyes - give an impression
        // of the outgoing non-background content "flickering away" before being replaced by new
        // content. I say "correct" because if we're imagining cards sliding on top of one another
        // in a stack the border would indeed cause this kind of "flicker", but it might still look
        // nicer with some fading.
        fun AnimatedContentTransitionScope<NavBackStackEntry>.slideLeftTransition():
            EnterTransition =
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec =
                    tween(durationMillis = tweenDurationMillisEnter, easing = LinearOutSlowInEasing),
            )

        fun AnimatedContentTransitionScope<NavBackStackEntry>.slideRightTransition():
            ExitTransition =
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec =
                    tween(durationMillis = tweenDurationMillisExit, easing = FastOutLinearInEasing),
            )

        fun AnimatedContentTransitionScope<NavBackStackEntry>.slideUpTransition(): EnterTransition =
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Up,
                animationSpec =
                    tween(durationMillis = tweenDurationMillisEnter, easing = LinearOutSlowInEasing),
            )

        fun AnimatedContentTransitionScope<NavBackStackEntry>.slideDownTransition():
            ExitTransition =
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Down,
                animationSpec =
                    tween(durationMillis = tweenDurationMillisExit, easing = FastOutLinearInEasing),
            )

        // Note that we explicitly request a fresh ViewModel each time (because it's tied to the
        // backStackEntry) - this avoids stale data causing problems.

        composable(
            "home",
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
        ) { backStackEntry ->
            val locale = LocalConfiguration.current.locales[0]
            val homeViewModel =
                viewModel<HomeViewModel>(backStackEntry, factory = AppViewModelProvider.Factory)
            HomeScreen(
                sharedViewModel,
                homeViewModel,
                homeViewModel.priceComparisonTabStateHolder,
                homeViewModel.shoppingListTabStateHolder,
                navController,
                onPriceComparisonEditPriceClick = { uiContent, userUnitPriceDenominator ->
                    sharedViewModel.setEditPriceScreenInitialUiContentFromPriceComparison(
                        uiContent,
                        userUnitPriceDenominator,
                        locale,
                    )
                    navController.navigate("editPrice")
                },
                onShoppingListEditPriceClick = {
                    shoppingListUiContent,
                    item,
                    price,
                    augmentedPriceList ->
                    sharedViewModel.setEditPriceScreenInitialUiContentFromShoppingList(
                        shoppingListUiContent,
                        item,
                        price,
                        augmentedPriceList,
                        locale,
                    )
                    navController.navigate("editPrice")
                },
                onItemSearchClick = { uiContent ->
                    sharedViewModel.setSelectItemScreenInitialUiContent(uiContent)
                    navController.navigate("selectItem/select")
                },
                onViewHistoryClick = { uiContent, userUnitPriceDenominator ->
                    sharedViewModel.setViewPriceHistoryScreenInitialUiContent(
                        uiContent,
                        userUnitPriceDenominator,
                    )
                    navController.navigate(route = "viewPriceHistory")
                },
                onEditDataSetsClick = { uiContent ->
                    sharedViewModel.setSelectDataSetScreenContent(uiContent)
                    navController.navigate("selectDataSet")
                },
                onEditItemsClick = { uiContent ->
                    sharedViewModel.setSelectItemScreenInitialUiContent(uiContent)
                    navController.navigate("selectItem/edit")
                },
                onEditSourcesClick = { uiContent ->
                    sharedViewModel.setSelectSourceScreenInitialUiContent(uiContent)
                    navController.navigate(
                        "selectSource/${uiContent.dataSet!!.id}/${uiContent.dataSet.name}"
                    )
                },
                onSettingsClick = { navController.navigate("settings") },
                onShoppingListAddClick = { homeScreenUiContent, shoppingListUiContent ->
                    // !! is justified here as we shouldn't be invoked if there's no data set.
                    sharedViewModel.setSelectShoppingListItemScreenInitialUiContent(
                        homeScreenUiContent.dataSet!!,
                        homeScreenUiContent.itemList,
                        shoppingListUiContent?.sortedShoppingListEntryList?.map {
                            it.shoppingListEntry
                        } ?: emptyList(),
                        null,
                        homeScreenUiContent.settings.shoppingListAddOpensEditDialog,
                    )
                    navController.navigate("addShoppingListEntry")
                },
                onEditShoppingListEntryClick = { uiContent, shoppingListEntry ->
                    // !! is justified here as we shouldn't be invoked if there's no data set.
                    sharedViewModel.setEditShoppingListEntryScreenInitialUiContent(
                        shoppingListEntry.toEditable(uiContent.dataSet!!.id),
                        uiContent.dataSet!!,
                        uiContent.itemList,
                        openedFromAddFlow = false,
                    )
                    navController.navigate("editShoppingListEntry")
                },
                onShoppingListEntryClick = { shoppingListUiContent, itemId ->
                    // !! is OK because we can't have a list entry to click on without a data set.
                    setSelectedItemIdAsync(context, shoppingListUiContent.dataSet!!.id, itemId)
                },
            )
        }

        composable(
            "settings",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            SettingsScreen(
                viewModel(backStackEntry, factory = AppViewModelProvider.Factory),
                navController,
                onBackupClick = { backupLauncher.launch(generateDefaultBackupFilename(context)) },
                onRestoreClick = { restoreLauncher.launch(arrayOf("*/*")) },
                onAboutClick = { navController.navigate("about") },
            )
        }

        composable(
            "about",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) {
            AboutScreen(navController, onViewLegalClick = { navController.navigate("legal") })
        }

        composable(
            "legal",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) {
            LegalScreen(navController)
        }

        composable(
            "selectDataSet",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<SelectDataSetViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.selectDataSetScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    SelectDataSetViewModel(
                        savedStateHandle = handle,
                        initialList = sharedViewModel.selectDataSetScreenInitialUiContent,
                        dataQuery = app.repository.getAllDataSets(),
                    )
                },
            ) { viewModel ->
                val locale = LocalConfiguration.current.locales[0]
                GeneralSelectorScreen(
                    viewModel.generalSelectorScreenStateHolder,
                    navController,
                    title = topAppBarTitle(stringResource(R.string.title_edit_data_sets), null),
                    getId = { it.id },
                    getName = { it.name },
                    onAddClick = {
                        sharedViewModel.setEditDataSetScreenInitialUiContent(null, locale)
                        navController.navigate("editDataSet")
                    },
                    addContentDescription =
                        stringResource(R.string.content_description_add_data_set),
                    onItemSelected = {
                        sharedViewModel.setEditDataSetScreenInitialUiContent(it, locale)
                        navController.navigate("editDataSet")
                    },
                )
            }
        }

        composable(
            "selectItem/{action}",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            val action = backStackEntry.arguments?.getString("action")
            myRequire(action == "edit" || action == "select") { "Invalid action: $action" }
            val select = action == "select"
            ScreenWithViewModel<SelectItemViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.selectItemScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    SelectItemViewModel(
                        repository = app.repository,
                        savedStateHandle = handle,
                        initialStaticContent =
                            sharedViewModel.selectItemScreenInitialUiContent?.let {
                                SelectItemScreenStaticContent(it.itemList, it.dataSet)
                            },
                    )
                },
            ) { viewModel ->
                val context = LocalContext.current.applicationContext
                GeneralSelectorScreen(
                    viewModel.generalSelectorScreenStateHolder,
                    navController,
                    title =
                        topAppBarTitle(
                            if (!select) stringResource(R.string.title_edit_items)
                            else stringResource(R.string.title_select_item),
                            viewModel.uiContent.staticContent.dataSet.name,
                        ),
                    getId = { it.id },
                    getName = { it.name },
                    onAddClick = {
                        // We don't alter our behaviour here depending whether or not we're being
                        // used to select an item directly from the home screen or via "Edit
                        // products". It's handy to be able to directly add a missing item when
                        // searching from the home screen.
                        sharedViewModel.setEditItemScreenInitialUiContent(
                            null,
                            viewModel.uiContent.staticContent.dataSet,
                        )
                        navController.navigate("editItem")
                    },
                    addContentDescription = stringResource(R.string.content_description_add_item),
                    onItemSelected = {
                        if (!select) {
                            sharedViewModel.setEditItemScreenInitialUiContent(
                                it,
                                viewModel.uiContent.staticContent.dataSet,
                            )
                            navController.navigate("editItem")
                        } else {
                            setSelectedItemIdAsync(
                                context,
                                viewModel.uiContent.staticContent.dataSet.id,
                                it.id,
                            )
                            navController.popBackStack() // return to home screen
                        }
                    },
                    showSearch = true,
                )
            }
        }

        composable(
            "selectSource/{dataSetId}/{dataSetName}",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            val dataSetName = backStackEntry.arguments?.getString("dataSetName")
            ScreenWithViewModel<SelectSourceViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.selectSourceScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    SelectSourceViewModel(
                        repository = app.repository,
                        savedStateHandle = handle,
                        initialStaticContent =
                            sharedViewModel.selectSourceScreenInitialUiContent?.let {
                                SelectSourceScreenStaticContent(it.sourceList, it.dataSet)
                            },
                    )
                },
            ) { viewModel ->
                val locale = LocalConfiguration.current.locales[0]
                GeneralSelectorScreen(
                    viewModel.generalSelectorScreenStateHolder,
                    navController,
                    title =
                        topAppBarTitle(stringResource(R.string.title_edit_sources), dataSetName),
                    getId = { it.id },
                    getName = { it.name },
                    onAddClick = {
                        sharedViewModel.setEditSourceScreenInitialUiContent(
                            null,
                            viewModel.uiContent.staticContent.dataSet,
                            locale,
                        )
                        navController.navigate("editSource")
                    },
                    addContentDescription = stringResource(R.string.content_description_add_source),
                    onItemSelected = {
                        sharedViewModel.setEditSourceScreenInitialUiContent(
                            it,
                            viewModel.uiContent.staticContent.dataSet,
                            locale,
                        )
                        navController.navigate("editSource")
                    },
                )
            }
        }

        composable(
            "editPrice",
            enterTransition = { slideUpTransition() },
            popExitTransition = { slideDownTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<EditPriceViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.editPriceScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    EditPriceViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.editPriceScreenInitialUiContent?.editablePrice,
                        sharedViewModel.editPriceScreenInitialUiContent?.staticContent,
                    )
                },
            ) { viewModel ->
                EditPriceScreen(
                    sharedViewModel,
                    viewModel,
                    requestClose = { id ->
                        if (id == null) {
                            navController.popBackStack()
                        } else {
                            navController.popBackStack("home", inclusive = false)
                        }
                    },
                )
            }
        }

        composable(
            "editDataSet",
            enterTransition = { slideUpTransition() },
            popExitTransition = { slideDownTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<EditDataSetViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.editDataSetScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    EditDataSetViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.editDataSetScreenInitialUiContent,
                    )
                },
            ) { viewModel ->
                val context = LocalContext.current.applicationContext
                EditDataSetScreen(
                    viewModel,
                    requestClose = { newSelectedDataSetId ->
                        if (newSelectedDataSetId == null) {
                            navController.popBackStack()
                        } else {
                            setSelectedDataSetIdKeepingSourceAsync(
                                context,
                                newSelectedDataSetId,
                                (context.applicationContext as MyApplication).repository,
                            )
                            navController.popBackStack("home", inclusive = false)
                        }
                    },
                )
            }
        }

        composable(
            "editItem",
            enterTransition = { slideUpTransition() },
            popExitTransition = { slideDownTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<EditItemViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.editItemScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    EditItemViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.editItemScreenInitialUiContent?.editableItem,
                        sharedViewModel.editItemScreenInitialUiContent
                            ?.dataSet
                            ?.let(::EditItemScreenStaticContent),
                    )
                },
            ) { viewModel ->
                EditItemScreen(
                    viewModel,
                    requestClose = { newSelectedItemId ->
                        // It might be somewhat logical to just do popBackStack() here, but in
                        // reality if I've added or edited an item it's almost always because I want
                        // to actually work with it on the home screen.
                        // ENHANCE: Just possibly there should be a setting to always do a simple
                        // popBackStack() here instead of immediately selecting an item which we
                        // just added/edited.
                        if (newSelectedItemId == null) {
                            // The user cancelled the edit, so just go back one step.
                            navController.popBackStack()
                        } else {
                            // The user saved the edit, so select the edited item and return to the
                            // home screen.
                            setSelectedItemIdAsync(
                                context,
                                viewModel.uiContent.staticContent.dataSet.id,
                                newSelectedItemId,
                            )
                            navController.popBackStack("home", inclusive = false)
                        }
                    },
                )
            }
        }

        composable(
            "editSource",
            enterTransition = { slideUpTransition() },
            popExitTransition = { slideDownTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<EditSourceViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.editSourceScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    EditSourceViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.editSourceScreenInitialUiContent?.editableSource,
                        sharedViewModel.editSourceScreenInitialUiContent?.staticContent,
                    )
                },
            ) { viewModel ->
                val context = LocalContext.current.applicationContext
                EditSourceScreen(
                    viewModel,
                    requestClose = { newSelectedSourceId ->
                        if (newSelectedSourceId == null) {
                            navController.popBackStack()
                        } else {
                            setSelectedSourceIdAsync(
                                context,
                                viewModel.uiContent.staticContent.dataSet.id,
                                newSelectedSourceId,
                            )
                            navController.popBackStack("home", inclusive = false)
                        }
                    },
                )
            }
        }

        composable(
            "viewPriceHistory",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            val locale = LocalConfiguration.current.locales[0]
            ScreenWithViewModel<ViewPriceHistoryViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = { sharedViewModel.viewPriceHistoryScreenInitialUiContent = null },
                buildViewModel = { app, handle ->
                    ViewPriceHistoryViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.viewPriceHistoryScreenInitialUiContent?.let {
                            ViewPriceHistoryScreenStaticContent(
                                it.settings,
                                it.dataSet,
                                it.item,
                                it.source,
                                it.price,
                                it.initialUnitPriceDenominator,
                            )
                        },
                    )
                },
            ) { viewModel ->
                ViewPriceHistoryScreen(
                    sharedViewModel,
                    viewModel,
                    requestClose = { navController.popBackStack() },
                    requestEditAsNew = { priceHistory, initialUnitPriceDenominator ->
                        // ENHANCE: There might be some value into copying priceHistory.id onto the
                        // EditablePrice here (and from there onto PriceEntity/PriceHistory if the
                        // user saves it, so there's be a nullable "based_on_price_history_id"
                        // column on price/price_history tables), so there is a pseudo-audit trail
                        // showing the new price was generated by this route instead of the regular
                        // add/edit buttons on the home screen. We don't need solid forensic grade
                        // history though, and the user can edit the data before it's even saved, so
                        // I don't think this is a big deal. It might be interesting/useful for
                        // support/self-support purposes. ("Why did my notes disappear on this
                        // price? Oh, I rolled back to a historical price which didn't have them
                        // either.")

                        sharedViewModel.setEditPriceScreenInitialUiContentFromPriceHistory(
                            viewModel.uiContent.staticContent.settings,
                            viewModel.uiContent.staticContent.dataSet,
                            viewModel.uiContent.staticContent.item,
                            viewModel.uiContent.staticContent.source,
                            initialUnitPriceDenominator,
                            editablePrice =
                                priceHistory.toEditable(
                                    // It's important we provide the current price ID, since we must
                                    // update the current existing record instead of adding a new
                                    // one. The price ID might in principle have changed since the
                                    // history record was created.
                                    priceId = viewModel.uiContent.staticContent.price?.id ?: 0,
                                    locale,
                                    viewModel.uiContent.staticContent.dataSet,
                                ),
                            locale,
                        )
                        navController.navigate("editPrice")
                    },
                )
            }
        }

        // Shopping list routes. There are two pickers and one add-or-edit form:
        // - "addShoppingListEntry": the add-flow picker (Mode.ADD). Entered from the home-screen
        // FAB
        //   and slides in from the right, like the other picker screens.
        // - "editShoppingListEntry": the add-or-edit form, reached either from that picker or on
        // its
        //   own from a list item's overflow menu. Slides up as a dialog in both cases.
        // - "selectShoppingListItem": the picker for changing the item on an existing entry
        //   (Mode.SELECT); slides in from the right as a sibling of the form.
        // ENHANCE: "addShoppingListEntry" is a slight misnomer - it is the add-flow picker, not an
        // add operation (the add/edit happens on the form). A clearer name would be something like
        // "selectShoppingListItemToAdd", but renaming the flow root is a wider change than it
        // looks.
        composable(
            "addShoppingListEntry",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<SelectShoppingListItemViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = {
                    sharedViewModel.selectShoppingListItemScreenInitialUiContent = null
                },
                buildViewModel = { app, handle ->
                    SelectShoppingListItemViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.selectShoppingListItemScreenInitialUiContent
                            ?.editableShoppingListEntry,
                        sharedViewModel.selectShoppingListItemScreenInitialUiContent?.staticContent,
                    )
                },
            ) { viewModel ->
                SelectShoppingListItemScreen(
                    sharedViewModel,
                    viewModel,
                    requestClose = { shoppingListEntryId ->
                        if (shoppingListEntryId != null) {
                            val savedStateHandle =
                                navController.previousBackStackEntry?.savedStateHandle
                            savedStateHandle?.set(
                                SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT,
                                shoppingListEntryId,
                            )
                        }
                        navController.popBackStack()
                    },
                    // When the "edit items when adding" setting is enabled, picking an item hands
                    // off to the edit dialog (which only persists on save) rather than adding it
                    // immediately. When disabled, onItemSelected stays null and the screen saves
                    // directly as before.
                    onItemSelected =
                        if (viewModel.uiContent.staticContent.shoppingListAddOpensEditDialog) {
                            { itemId, customName ->
                                val existingShoppingListEntry =
                                    findExistingShoppingListEntry(
                                        viewModel.uiContent.staticContent.itemList,
                                        viewModel.uiContent.staticContent.shoppingListEntryList,
                                        itemId,
                                        customName,
                                    )
                                val editableShoppingListEntry =
                                    existingShoppingListEntry?.toEditable(
                                        viewModel.uiContent.staticContent.dataSet.id
                                    )
                                        ?: EditableShoppingListEntry.forNew(
                                            viewModel.uiContent.staticContent.dataSet.id,
                                            itemId,
                                            customName,
                                        )
                                sharedViewModel.setEditShoppingListEntryScreenInitialUiContent(
                                    editableShoppingListEntry,
                                    viewModel.uiContent.staticContent.dataSet,
                                    viewModel.uiContent.staticContent.itemList,
                                    openedFromAddFlow = true,
                                )
                                navController.navigate("editShoppingListEntry")
                            }
                        } else {
                            null
                        },
                    mode = Mode.ADD,
                )
            }
        }

        composable(
            "editShoppingListEntry",
            enterTransition = { slideUpTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideDownTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<EditShoppingListEntryViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = {
                    sharedViewModel.editShoppingListEntryScreenInitialUiContent = null
                },
                buildViewModel = { app, handle ->
                    EditShoppingListEntryViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.editShoppingListEntryScreenInitialUiContent
                            ?.editableShoppingListEntry,
                        sharedViewModel.editShoppingListEntryScreenInitialUiContent?.staticContent,
                    )
                },
            ) { viewModel ->
                EditShoppingListEntryScreen(
                    navController,
                    sharedViewModel,
                    viewModel,
                    requestClose = { shoppingListEntryId ->
                        if (
                            shoppingListEntryId != null &&
                                viewModel.uiContent.staticContent.openedFromAddFlow
                        ) {
                            // This edit was launched from the "add to shopping list" flow, so
                            // return to the home screen and highlight the entry that was just
                            // saved.
                            navController
                                .getBackStackEntry("home")
                                .savedStateHandle[SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT] =
                                shoppingListEntryId
                            navController.popBackStack("home", inclusive = false)
                        } else {
                            // The user dismissed the screen without saving, or this was a normal
                            // edit launched from the list. onRequestHighlight() performs a more
                            // restricted variant of the sort of thing other screens might do here.
                            navController.popBackStack()
                        }
                    },
                    onEditShoppingListEntryItem = {
                        navController.navigate("selectShoppingListItem")
                    },
                    // ENHANCE: Just possibly, if the name of an item is changed, we should arrange
                    // for onRequestHighlight (renamed, of course) to be called. That said, this is
                    // not necessary as it won't change the item's position, and editing the name to
                    // make substantial non-typo-fixing changes is a bit of an odd thing to do as
                    // well.
                    onRequestHighlight = { shoppingListEntryId ->
                        val savedStateHandle =
                            navController.previousBackStackEntry?.savedStateHandle
                        savedStateHandle?.set(
                            SHOPPING_LIST_ENTRY_ID_TO_HIGHLIGHT,
                            shoppingListEntryId,
                        )
                    },
                )
            }
        }

        composable(
            "selectShoppingListItem",
            enterTransition = { slideLeftTransition() },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { slideRightTransition() },
        ) { backStackEntry ->
            ScreenWithViewModel<SelectShoppingListItemViewModel>(
                backStackEntry = backStackEntry,
                clearUiContent = {
                    sharedViewModel.selectShoppingListItemScreenInitialUiContent = null
                },
                buildViewModel = { app, handle ->
                    SelectShoppingListItemViewModel(
                        app.repository,
                        handle,
                        sharedViewModel.selectShoppingListItemScreenInitialUiContent
                            ?.editableShoppingListEntry,
                        sharedViewModel.selectShoppingListItemScreenInitialUiContent?.staticContent,
                    )
                },
            ) { viewModel ->
                SelectShoppingListItemScreen(
                    sharedViewModel,
                    viewModel,
                    requestClose = { navController.popBackStack() },
                    onItemSelected = { itemId, customName ->
                        val savedStateHandle =
                            navController.previousBackStackEntry?.savedStateHandle
                        savedStateHandle?.set(SELECTED_SHOPPING_LIST_ITEM, itemId to customName)
                        navController.popBackStack()
                    },
                    mode = Mode.SELECT,
                )
            }
        }
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text(stringResource(R.string.title_error)) },
            text = { Text(errorMessage!!) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text(stringResource(R.string.button_ok))
                }
            },
        )
    }

    if (showRestartDialog) {
        LaunchedEffect(Unit) {
            delay(1500)
            safeRestartApp(activity!!)
        }

        AlertDialog(
            onDismissRequest = { /* prevent dismissal */ },
            title = { Text(stringResource(R.string.title_app_will_restart)) },
            text = { Text(stringResource(R.string.message_applying_restored_data)) },
            confirmButton = {},
        )
    }
}

// ENHANCE: This function was mostly written by ChatGPT. I'm loosely aware of what it does but I
// don't pretend to understand the details at this point.
@Composable
private inline fun <reified VM : ViewModel> ScreenWithViewModel(
    backStackEntry: NavBackStackEntry,
    noinline clearUiContent: () -> Unit,
    noinline buildViewModel: @DisallowComposableCalls (MyApplication, SavedStateHandle) -> VM,
    crossinline content: @Composable (VM) -> Unit,
) {
    val factory =
        remember(backStackEntry) {
            viewModelFactoryWithHandle { app, handle -> buildViewModel(app, handle) }
        }

    LaunchedEffect(Unit) { clearUiContent() }

    val viewModel: VM = viewModel(viewModelStoreOwner = backStackEntry, factory = factory)

    content(viewModel)
}

// ENHANCE: This function was mostly written by ChatGPT. I'm loosely aware of what it does but I
// don't pretend to understand the details at this point.
private inline fun <reified VM : ViewModel> viewModelFactoryWithHandle(
    crossinline builder: (MyApplication, SavedStateHandle) -> VM
): ViewModelProvider.Factory {
    return viewModelFactory {
        initializer {
            val handle = createSavedStateHandle()
            // As written by ChatGPT, this passed "this", a CreationExtras, as the first argument of
            // builder. Given how we actually use this, it saves code duplication to just extract a
            // MyApplication here and pass that instead.
            builder(
                this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication,
                handle,
            )
        }
    }
}

// AppViewModelProvider.Factory allows us to control the arguments passed to our ViewModel
// constructors when viewModel() is called.
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer<HomeViewModel> {
            val app =
                this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication
            HomeViewModel(app.repository, createSavedStateHandle(), app)
        }
        initializer<SettingsViewModel> {
            val app =
                this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication
            SettingsViewModel(app)
        }
    }
}

fun generateDefaultBackupFilename(context: Context): String {
    val currentDate = LocalDate.now()
    val formatter = DateTimeFormatter.ofPattern("yyyy_MM_dd")
    val formattedDate = currentDate.format(formatter)
    return context.getString(R.string.default_backup_filename, formattedDate)
}
