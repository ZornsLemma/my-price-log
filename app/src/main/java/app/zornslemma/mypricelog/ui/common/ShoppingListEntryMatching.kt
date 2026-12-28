package app.zornslemma.mypricelog.ui.common

import app.zornslemma.mypricelog.data.Item
import app.zornslemma.mypricelog.data.ShoppingListEntry

/**
 * Finds an existing, not-done shopping list entry whose item name matches the given item ID or
 * custom name. Matching is by normalised name, so case, diacritics, punctuation and whitespace
 * differences are ignored. Returns null if there is no match.
 *
 * This is a best-effort attempt to "recycle" an existing entry rather than let the user add
 * duplicates. It is not enforced rigorously; the user can still create duplicates by editing names.
 */
fun findExistingShoppingListEntry(
    itemList: List<Item>,
    shoppingListEntryList: List<ShoppingListEntry>,
    itemId: Long?,
    customName: String?,
): ShoppingListEntry? {
    val normalizedNewItemName =
        (if (itemId != null) itemList.singleOrNull { it.id == itemId }?.name else customName)
            ?.normalizedForSearch()
    return shoppingListEntryList.firstOrNull { shoppingListEntry ->
        val normalizedExistingItemName =
            (if (shoppingListEntry.itemId != null) {
                    itemList.singleOrNull { it.id == shoppingListEntry.itemId }?.name
                } else {
                    shoppingListEntry.customName
                })
                ?.normalizedForSearch()
        !shoppingListEntry.done && normalizedExistingItemName == normalizedNewItemName
    }
}
