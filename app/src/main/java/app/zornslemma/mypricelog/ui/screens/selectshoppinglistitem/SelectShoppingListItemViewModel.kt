package app.zornslemma.mypricelog.ui.screens.selectshoppinglistitem

import android.os.Parcelable
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.EditableShoppingListEntry
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.ShoppingListEntry
import app.zornslemma.mypricelog.data.toDomain
import app.zornslemma.mypricelog.domain.Repository
import app.zornslemma.mypricelog.ui.common.PersistentUiContent
import app.zornslemma.mypricelog.ui.common.findExistingShoppingListEntry
import app.zornslemma.mypricelog.ui.components.generaledit.GeneralEditScreenStateHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.parcelize.Parcelize

@Parcelize
data class SelectShoppingListItemScreenStaticContent(
    val dataSet: DataSet,
    val itemList: List<Item>,
    val shoppingListEntryList: List<ShoppingListEntry>,
    // Read by the navigation layer, not by this screen: when true (add mode with the "edit items
    // when adding" setting enabled) picking an item hands off to the edit screen instead of saving
    // immediately. The screen itself only branches on whether an onItemSelected callback was
    // passed.
    val shoppingListAddOpensEditDialog: Boolean,
) : Parcelable

class SelectShoppingListItemViewModel(
    private val repository: Repository,
    savedStateHandle: SavedStateHandle,
    initialEditableContent: EditableShoppingListEntry?,
    initialStaticContent: SelectShoppingListItemScreenStaticContent?,
) : ViewModel() {
    val uiContent =
        PersistentUiContent(
            this,
            savedStateHandle,
            // In general EditFooViewModel will use "Foo" as the keySuffix. However, for
            // ShoppingListEntry we have both select and edit screens, so to avoid a possible clash
            // we include "Select" or "Edit" in the keySuffix.
            "SelectShoppingListEntry",
            initialEditableContent,
            initialStaticContent,
        )

    val generalEditScreenStateHolder = GeneralEditScreenStateHolder(savedStateHandle)

    val searchStringFlow = MutableStateFlow(TextFieldValue(""))

    fun setUiContentEditableShoppingListEntry(
        newEditableShoppingListEntry: EditableShoppingListEntry
    ) {
        uiContent.update(newEditableShoppingListEntry)
    }

    suspend fun validateForSave(): Boolean {
        return true
    }

    suspend fun performSave(): Long {
        // We make a best-effort attempt to "recycle" an existing shopping list entry for the
        // same item name rather than let the user add duplicates. This is not enforced
        // rigorously; the user can edit the names on shopping list entries to create duplicates
        // if they wish. The intent here is just to steer the user away from duplicates without
        // being absolutely dogmatic about it.
        //
        // This is the "add immediately" path (the "edit items when adding" setting is off), so the
        // find happens here at save time. The setting-on path does the same find at pick time,
        // since
        // it needs the existing entry in order to hand off to the edit screen.
        val editableContent = uiContent.editableContent.value
        val existingShoppingListEntry =
            findExistingShoppingListEntry(
                uiContent.staticContent.itemList,
                uiContent.staticContent.shoppingListEntryList,
                editableContent.itemId,
                editableContent.customName,
            )
        if (existingShoppingListEntry != null) {
            return existingShoppingListEntry.id
        } else {
            val shoppingListEntry = uiContent.editableContent.value.toDomain()
            return repository.updateOrInsertShoppingListEntry(shoppingListEntry)
        }
    }
}
