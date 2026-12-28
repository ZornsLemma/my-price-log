package app.zornslemma.mypricelog.data

import android.os.Parcelable
import androidx.annotation.StringRes
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.debug.myCheck
import java.time.Instant
import kotlinx.parcelize.Parcelize

// The numeric values don't really matter very much. We use higher numbers for higher priorities
// just in case it's ever tempting to write code which tries to do things like "priority >= MEDIUM".
// The physical order of the entries here controls the order of the segmented buttons in the edit
// shopping list entry screen but is otherwise irrelevant.
enum class Priority(
    val id: Long,
    @field:StringRes val nameResource: Int,
    @field:StringRes val headerResource: Int,
) {
    LOW(10, R.string.button_low_priority, R.string.title_low_priority),
    MEDIUM(20, R.string.button_medium_priority, R.string.title_medium_priority),
    HIGH(30, R.string.button_high_priority, R.string.title_high_priority);

    companion object {
        fun fromValue(value: Long): Priority =
            entries.firstOrNull { it.id == value } ?: error("Unexpected priority: $value")
    }
}

@Entity(
    tableName = "shopping_list_entry",
    foreignKeys =
        [
            ForeignKey(
                entity = DataSet::class,
                parentColumns = ["id"],
                childColumns = ["data_set_id"],
                onDelete = ForeignKey.CASCADE,
            ),
            ForeignKey(
                entity = Item::class,
                parentColumns = ["id"],
                childColumns = ["item_id"],
                onDelete = ForeignKey.CASCADE,
            ),
        ],
    indices =
        [Index(value = ["data_set_id"], unique = false), Index(value = ["item_id"], unique = false)],
)
@Parcelize
data class ShoppingListEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "data_set_id") val dataSetId: Long,
    @ColumnInfo(name = "item_id") val itemId: Long?,
    @ColumnInfo(name = "custom_name") val customName: String?,
    @ColumnInfo(name = "notes") val notes: String,
    @ColumnInfo(name = "done") val done: Boolean,
    @ColumnInfo(name = "priority") val priority: Priority,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "modified_at") val modifiedAt: Instant,
) : Parcelable

fun ShoppingListEntry?.toEditable(dataSetId: Long): EditableShoppingListEntry {
    if (this == null) {
        return EditableShoppingListEntry.forNew(dataSetId, null, null)
    } else {
        myCheck(this.dataSetId == dataSetId) {
            "Expected identical dataSetIds but have this.dataSetId ${this.dataSetId} and dataSetId $dataSetId"
        }
        return EditableShoppingListEntry(
            id,
            dataSetId,
            itemId,
            customName,
            notes,
            done,
            priority,
            createdAt,
        )
    }
}

@Parcelize
data class EditableShoppingListEntry(
    val id: Long,
    val dataSetId: Long,
    val itemId: Long?,
    val customName: String?,
    val notes: String,
    val done: Boolean,
    val priority: Priority,
    val createdAt: Instant?,
) : Parcelable {
    companion object {
        fun forNew(dataSetId: Long, itemId: Long?, customName: String?): EditableShoppingListEntry =
            EditableShoppingListEntry(
                0,
                dataSetId,
                itemId,
                customName,
                "",
                false,
                Priority.MEDIUM,
                null,
            )
    }
}

fun EditableShoppingListEntry.toDomain(): ShoppingListEntry {
    val trimmedCustomName = customName?.trim()
    val now = Instant.now()
    return ShoppingListEntry(
        id = id,
        dataSetId = dataSetId,
        itemId = itemId,
        customName = trimmedCustomName,
        notes = notes,
        done = done,
        priority = priority,
        createdAt = createdAt ?: now,
        modifiedAt = now,
    )
}
