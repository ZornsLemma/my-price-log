package app.zornslemma.mypricelog.ui.screens.editshoppinglistentry

import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.data.EditableShoppingListEntry
import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.toDomain
import app.zornslemma.mypricelog.debug.debugDelay
import app.zornslemma.mypricelog.domain.Repository
import app.zornslemma.mypricelog.ui.common.PersistentUiContent
import app.zornslemma.mypricelog.ui.common.nameValidationRulesFlow
import app.zornslemma.mypricelog.ui.common.validationRulesOk
import app.zornslemma.mypricelog.ui.components.generaledit.GeneralEditScreenStateHolder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.parcelize.Parcelize

@Parcelize
data class EditShoppingListEntryScreenStaticContent(
    val dataSet: DataSet,
    val itemList: List<Item>,
    // True when this screen was opened from the add flow (FAB -> picker -> pick), either for a new
    // entry or for the existing entry that was recycled for it. In that case requestClose() returns
    // to the home screen and highlights the saved entry. False for a normal edit launched from the
    // shopping list's per-item menu, where we pop back to the list and only highlight if the
    // priority changed (which may reorder the list).
    val openedFromAddFlow: Boolean,
) : Parcelable

class EditShoppingListEntryViewModel(
    private val repository: Repository,
    savedStateHandle: SavedStateHandle,
    initialEditableContent: EditableShoppingListEntry?,
    initialStaticContent: EditShoppingListEntryScreenStaticContent?,
) : ViewModel() {
    val uiContent =
        PersistentUiContent(
            this,
            savedStateHandle,
            // In general EditFooViewModel will use "Foo" as the keySuffix. However, for
            // ShoppingListEntry we have both select and edit screens, so to avoid a possible clash
            // we include "Select" or "Edit" in the keySuffix.
            "EditShoppingListEntry",
            initialEditableContent,
            initialStaticContent,
        )

    val generalEditScreenStateHolder = GeneralEditScreenStateHolder(savedStateHandle)

    fun setUiContentEditableShoppingListEntry(
        newEditableShoppingListEntry: EditableShoppingListEntry
    ) {
        uiContent.update(newEditableShoppingListEntry)
    }

    // ENHANCE: We use an empty list for otherNameListFlow here. It's possible that later on we
    // might want to try to prevent or at least discourage the user from having multiple shopping
    // list entries with the same name. However, shopping list entries are ephemeral, the user is
    // less likely to benefit from strong data integrity and is more likely to get annoyed. ("OK, I
    // already had sausages on the list, but I've just written this new entry with a long note on
    // it, and now it won't let me save it, I would have been happy to see both and maybe delete the
    // other one afterwards but the app knows best.") If we did implement this it wouldn't
    // necessarily be done via otherNameListFlow anyway, but this felt like a reasonable point for
    // this comment. We might instead prefer to show a supportingText (which we'd need to avoid
    // looking like an actual error, e.g. by not using error colour) saying "By the way, there's
    // another entry for sausages, but feel free to use sausages here too if you really want to,
    // just saying."
    val customNameValidationRules = nameValidationRulesFlow(flowOf(emptyList()), viewModelScope)

    enum class EditableField {
        CUSTOM_NAME
    }

    private val _saveValidationEvents = MutableSharedFlow<EditableField>()
    val saveValidationEvents = _saveValidationEvents.asSharedFlow()

    suspend fun validateForSave(): Boolean {
        val customNameValidationRules = customNameValidationRules.value.value ?: return false
        val editableShoppingListEntry = uiContent.editableContent.value
        if (
            editableShoppingListEntry.itemId == null &&
                !validationRulesOk(
                    customNameValidationRules,
                    editableShoppingListEntry.customName!!,
                )
        ) {
            _saveValidationEvents.emit(EditableField.CUSTOM_NAME)
            return false
        }
        return true
    }

    suspend fun performSave(): Long {
        val shoppingListEntry = uiContent.editableContent.value.toDomain()
        debugDelay()
        // updateOrInsertShoppingListEntry() returns -1 if it's an update or the new ID if it was an
        // insert. This screen is used both to edit an existing entry and to add a new one (when the
        // "edit items when adding" setting is enabled), so both cases are expected here.
        val newId = repository.updateOrInsertShoppingListEntry(shoppingListEntry)
        return if (newId == -1L) shoppingListEntry.id else newId
    }
}
