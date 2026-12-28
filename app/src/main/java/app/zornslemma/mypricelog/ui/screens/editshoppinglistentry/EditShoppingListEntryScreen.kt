package app.zornslemma.mypricelog.ui.screens.editshoppinglistentry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.data.EditableShoppingListEntry
import app.zornslemma.mypricelog.data.Priority
import app.zornslemma.mypricelog.ui.common.isNotBusy
import app.zornslemma.mypricelog.ui.components.ControlLabel
import app.zornslemma.mypricelog.ui.components.ItemSelector
import app.zornslemma.mypricelog.ui.components.NotesTextField
import app.zornslemma.mypricelog.ui.components.SharedViewModel
import app.zornslemma.mypricelog.ui.components.ValidatedFilteredTextField
import app.zornslemma.mypricelog.ui.components.generaledit.GeneralEditScreen
import app.zornslemma.mypricelog.ui.components.keyboardCapitalization
import app.zornslemma.mypricelog.ui.components.rememberSyncedTextFieldValue
import app.zornslemma.mypricelog.ui.components.topAppBarTitle
import app.zornslemma.mypricelog.ui.maxItemNameLength

const val SELECTED_SHOPPING_LIST_ITEM = "selectedShoppingListItem"

@Composable
fun EditShoppingListEntryScreen(
    navController: NavController,
    sharedViewModel: SharedViewModel,
    viewModel: EditShoppingListEntryViewModel,
    requestClose: (Long?) -> Unit,
    onEditShoppingListEntryItem: () -> Unit,
    onRequestHighlight: (Long) -> Unit,
) {
    val originalShoppingListEntry = viewModel.uiContent.originalContent
    val editableShoppingListEntry by
        viewModel.uiContent.editableContent.collectAsStateWithLifecycle()
    val dataSet = viewModel.uiContent.staticContent.dataSet
    val openedFromAddFlow = viewModel.uiContent.staticContent.openedFromAddFlow

    val saveStatus by
        viewModel.generalEditScreenStateHolder.asyncOperationStatus.collectAsStateWithLifecycle()

    // If we invoked the full screen dialog to allow the user to select an item or a free text
    // string, it will have passed a result back as an (item ID, custom name) pair (with one of
    // those being null) in SELECTED_SHOPPING_LIST_ITEM.
    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    val selectedItem =
        savedStateHandle
            ?.getStateFlow<Pair<Long?, String?>?>(SELECTED_SHOPPING_LIST_ITEM, null)
            ?.collectAsState()
            ?.value
    LaunchedEffect(selectedItem) {
        if (selectedItem != null) {
            viewModel.setUiContentEditableShoppingListEntry(
                editableShoppingListEntry.copy(
                    itemId = selectedItem.first,
                    customName = selectedItem.second,
                )
            )
            savedStateHandle.set(SELECTED_SHOPPING_LIST_ITEM, null)
        }
    }

    GeneralEditScreen(
        stateHolder = viewModel.generalEditScreenStateHolder,
        title =
            topAppBarTitle(
                if (originalShoppingListEntry.id == 0L)
                    stringResource(R.string.title_add_shopping_list_item)
                else stringResource(R.string.title_edit_shopping_list_item),
                dataSet.name,
            ),
        isDirty = { editableShoppingListEntry != originalShoppingListEntry },
        validateForSave = { viewModel.validateForSave() },
        performSave = {
            val id = viewModel.performSave()
            // There are two ways to reach this screen, and they highlight the saved entry
            // differently. When opened from the add flow, requestClose() returns to the home screen
            // and highlights the entry itself. For a normal edit we pop back to the list, and only
            // ask for a highlight if the priority changed, since that may have reordered the list.
            if (
                !openedFromAddFlow &&
                    originalShoppingListEntry.priority != editableShoppingListEntry.priority
            ) {
                onRequestHighlight(originalShoppingListEntry.id)
            }
            id
        },
        onIdle = {},
        requestClose = requestClose,
    ) {
        if (editableShoppingListEntry.itemId != null) {
            val itemName =
                viewModel.uiContent.staticContent.itemList.singleOrNull {
                    it.id == editableShoppingListEntry.itemId
                }
            ItemSelector(
                itemName = itemName?.name ?: "",
                enabled = saveStatus.isNotBusy(),
                onClick =
                    dropUnlessResumed {
                        sharedViewModel.setSelectShoppingListItemScreenInitialUiContent(
                            dataSet,
                            viewModel.uiContent.staticContent.itemList,
                            emptyList(),
                            null,
                            false,
                        )
                        onEditShoppingListEntryItem()
                    },
            )
        } else {
            CustomNameTextField(
                sharedViewModel,
                viewModel,
                editableShoppingListEntry,
                enabled = saveStatus.isNotBusy(),
                onEditShoppingListEntryItem,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        PrioritySelector(
            selectedPriority = editableShoppingListEntry.priority,
            onClick = { priority ->
                viewModel.setUiContentEditableShoppingListEntry(
                    editableShoppingListEntry.copy(priority = priority)
                )
            },
        )

        Spacer(modifier = Modifier.height(16.dp))

        NotesTextField(
            modelState = editableShoppingListEntry.notes,
            onValueChange = {
                viewModel.setUiContentEditableShoppingListEntry(
                    editableShoppingListEntry.copy(notes = it.text)
                )
            },
            enabled = saveStatus.isNotBusy(),
        )
    }
}

@Composable
private fun PrioritySelector(selectedPriority: Priority, onClick: (Priority) -> Unit) {
    ControlLabel(stringResource(R.string.label_priority))

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        // ENHANCE: We could make the order of these (low/medium/high vs high/medium/low)
        // controllable by a string resource, a bit like we do with keyboard capitalization. But
        // don't add this complexity unless we have a real need for it.
        Priority.entries.forEachIndexed { index, priority ->
            SegmentedButton(
                shape =
                    SegmentedButtonDefaults.itemShape(index = index, count = Priority.entries.size),
                selected = selectedPriority == priority,
                onClick = { onClick(priority) },
            ) {
                Text(stringResource(priority.nameResource))
            }
        }
    }
}

@Composable
private fun CustomNameTextField(
    sharedViewModel: SharedViewModel,
    viewModel: EditShoppingListEntryViewModel,
    editableShoppingListEntry: EditableShoppingListEntry,
    enabled: Boolean,
    onEditShoppingListEntryItem: () -> Unit,
) {
    val dataSet = viewModel.uiContent.staticContent.dataSet

    var itemName by rememberSyncedTextFieldValue(editableShoppingListEntry.customName ?: "")
    val itemNameValidationRules by viewModel.customNameValidationRules.collectAsStateWithLifecycle()

    ValidatedFilteredTextField(
        label = { Text(stringResource(R.string.label_item)) },
        keyboardOptions =
            KeyboardOptions(keyboardCapitalization(R.string.keyboard_capitalization_data_set_name)),
        value = itemName,
        maxLength = maxItemNameLength,
        onValueChange = {
            itemName = it
            viewModel.setUiContentEditableShoppingListEntry(
                editableShoppingListEntry.copy(customName = it.text)
            )
        },
        enabled = enabled,
        validationRules = itemNameValidationRules.value ?: emptyList(),
        validationRulesKey = itemNameValidationRules.version,
        allowEmpty = !viewModel.generalEditScreenStateHolder.saveAttempted,
        singleLine = true,
        validationFlow = viewModel.saveValidationEvents,
        validationFlowFieldId = EditShoppingListEntryViewModel.EditableField.CUSTOM_NAME,
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.content_description_search_products),
                modifier =
                    Modifier.clickable(
                        onClick =
                            dropUnlessResumed {
                                sharedViewModel.setSelectShoppingListItemScreenInitialUiContent(
                                    dataSet,
                                    viewModel.uiContent.staticContent.itemList,
                                    emptyList(),
                                    null,
                                    false,
                                )
                                onEditShoppingListEntryItem()
                            }
                    ),
            )
        },
    )
}
