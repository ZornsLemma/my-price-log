package app.zornslemma.mypricelog.ui.screens.selectshoppinglistitem

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.ui.common.isNotBusy
import app.zornslemma.mypricelog.ui.common.normalizedForSearch
import app.zornslemma.mypricelog.ui.common.rememberSortedByLocale
import app.zornslemma.mypricelog.ui.components.SearchTextField
import app.zornslemma.mypricelog.ui.components.SharedViewModel
import app.zornslemma.mypricelog.ui.components.generaledit.GeneralEditScreen
import app.zornslemma.mypricelog.ui.components.generalselector.GeneralSelectorScreenListItem
import app.zornslemma.mypricelog.ui.components.topAppBarTitle
import app.zornslemma.mypricelog.ui.maxItemNameLength

// ENHANCE: Note that we do not make any attempt to show a spinner if saving takes non-trivial time
// here. We are saving to a local sqlite database so it's not very likely. Moreover, it's not
// particularly obvious where we would show a spinner here. We do so (partly for historical
// implementation reasons) in other cases, but there we have a button we can replace with a spinner.
// Here we might replace the list item with a spinner, but it's possibly messy in terms of code and
// the changing height of the list item might be ugly. For a case that we don't expect to happen in
// the first place, it doesn't seem worthwhile.
enum class Mode {
    ADD,
    SELECT,
}

@Composable
fun SelectShoppingListItemScreen(
    sharedViewModel: SharedViewModel,
    viewModel: SelectShoppingListItemViewModel,
    requestClose: (Long?) -> Unit,
    onItemSelected: ((Long?, String?) -> Unit)? = null,
    mode: Mode,
) {
    val saveStatus by
        viewModel.generalEditScreenStateHolder.asyncOperationStatus.collectAsStateWithLifecycle()
    val itemList = viewModel.uiContent.staticContent.itemList

    GeneralEditScreen(
        stateHolder = viewModel.generalEditScreenStateHolder,
        title =
            topAppBarTitle(
                when (mode) {
                    Mode.ADD -> stringResource(R.string.title_add_to_shopping_list)
                    Mode.SELECT -> stringResource(R.string.title_select_shopping_list_item)
                },
                viewModel.uiContent.staticContent.dataSet.name,
            ),
        // There's at most a single text string typed into the search box at stake here, so we never
        // consider ourselves as dirty. This reduces friction for the user.
        isDirty = { false },
        validateForSave = { viewModel.validateForSave() },
        performSave = { viewModel.performSave() },
        onIdle = {},
        requestClose = requestClose,
        useBackNavigationIcon = true,
        useVerticalScroll = false,
        showSave = false,
        horizontalPadding = 0.dp,
    ) { requestSave ->
        val searchString by viewModel.searchStringFlow.collectAsStateWithLifecycle()
        SearchTextField(
            label = stringResource(R.string.label_search_or_type_anything),
            value = searchString,
            maxLength = maxItemNameLength,
            onValueChange = { viewModel.searchStringFlow.value = it },
            enabled = saveStatus.isNotBusy(),
            onClearClick = { viewModel.searchStringFlow.value = TextFieldValue("") },
        )

        val itemListSorted = itemList.rememberSortedByLocale { it.name }
        var displayListSorted: List<Pair<Long?, String>> = itemListSorted.map { it.id to it.name }
        val normalizedSearchString = searchString.text.normalizedForSearch()
        if (searchString.text.isNotBlank()) {
            displayListSorted =
                listOf(null to searchString.text.trim()) +
                    displayListSorted.filter { (id, name) ->
                        normalizedSearchString in name.normalizedForSearch()
                    }
        }
        LazyColumn {
            items(items = displayListSorted, key = { it.first ?: -1L }) {
                GeneralSelectorScreenListItem(
                    name =
                        if (it.first == null)
                            when (mode) {
                                Mode.ADD -> stringResource(R.string.message_add_custom, it.second)
                                Mode.SELECT ->
                                    stringResource(R.string.message_use_custom, it.second)
                            }
                        else it.second,
                    onItemSelected =
                        dropUnlessResumed {
                            val newEditableShoppingListEntry =
                                viewModel.uiContent.editableContent.value.copy(
                                    itemId = it.first,
                                    customName = if (it.first == null) it.second else null,
                                )

                            viewModel.setUiContentEditableShoppingListEntry(
                                newEditableShoppingListEntry
                            )

                            if (onItemSelected == null) {
                                requestSave()
                            } else {
                                onItemSelected(
                                    newEditableShoppingListEntry.itemId,
                                    newEditableShoppingListEntry.customName,
                                )
                            }
                        },
                )
            }
        }
    }
}
