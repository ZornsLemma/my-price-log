package app.zornslemma.mypricelog.ui.common

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import app.zornslemma.mypricelog.app.AppScope
import app.zornslemma.mypricelog.domain.Repository
import app.zornslemma.mypricelog.domain.SettingsRepository
import app.zornslemma.mypricelog.domain.dataStore
import com.google.protobuf.InvalidProtocolBufferException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object CurrentSelectionsSerializer : Serializer<UserPrefs.CurrentSelections> {
    override val defaultValue: UserPrefs.CurrentSelections =
        UserPrefs.CurrentSelections.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): UserPrefs.CurrentSelections {
        try {
            return UserPrefs.CurrentSelections.parseFrom(input)
        } catch (exception: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read proto.", exception)
        }
    }

    override suspend fun writeTo(t: UserPrefs.CurrentSelections, output: OutputStream) {
        t.writeTo(output)
    }
}

val Context.userPreferencesStore: DataStore<UserPrefs.CurrentSelections> by
    dataStore(fileName = "user_prefs.pb", serializer = CurrentSelectionsSerializer)

suspend fun setSelectedDataSetId(context: Context, dataSetId: Long) {
    updateCurrentSelections(context) { builder -> builder.setSelectedDataSetId(dataSetId) }
}

suspend fun setSelectedItemId(context: Context, dataSetId: Long, itemId: Long) {
    updateCurrentSelections(context) { builder ->
        builder.putSelectedItemIdForDataSetId(dataSetId, itemId)
    }
}

suspend fun setSelectedSourceId(context: Context, dataSetId: Long, sourceId: Long) {
    updateCurrentSelections(context) { builder ->
        builder.putSelectedSourceIdForDataSetId(dataSetId, sourceId)
    }
}

suspend fun setSelectedHomeScreenTabIndex(context: Context, selectedTabIndex: Long) {
    updateCurrentSelections(context) { builder ->
        builder.setSelectedHomeScreenTabIndex(selectedTabIndex)
    }
}

suspend fun updateCurrentSelections(
    context: Context,
    update: (UserPrefs.CurrentSelections.Builder) -> Unit,
) {
    context.userPreferencesStore.updateData { prefs -> prefs.toBuilder().apply(update).build() }
}

// Switch data set, and if the user has opted in, carry the current source across to the new data
// set when it has a source whose name matches (under normalizedForSearch(), the same definition
// used for name uniqueness). We only ever update the incoming data set: the user can only see the
// current data set's source, so a source left stale in a data set they haven't visited yet is
// invisible and gets corrected the next time they switch into it.
suspend fun setSelectedDataSetIdKeepingSource(
    context: Context,
    newDataSetId: Long,
    repository: Repository,
) {
    val sourceSelectionEnabled =
        SettingsRepository(context.dataStore).settingsFlow.first().sourceSelectionAcrossDataSets
    val current = context.userPreferencesStore.data.first()
    val outgoingDataSetId = current.selectedDataSetId
    val outgoingSourceId = current.selectedSourceIdForDataSetIdMap[outgoingDataSetId]
    val matchedSourceId =
        if (sourceSelectionEnabled && outgoingDataSetId != 0L) {
            val outgoingName =
                repository
                    .getAllSources(outgoingDataSetId)
                    .first()
                    .find { it.id == outgoingSourceId }
                    ?.name
            outgoingName?.let { name ->
                val normalizedName = name.normalizedForSearch()
                repository
                    .getAllSources(newDataSetId)
                    .first()
                    .singleOrNull { it.name.normalizedForSearch() == normalizedName }
                    ?.id
            }
        } else {
            null
        }
    updateCurrentSelections(context) { builder ->
        builder.setSelectedDataSetId(newDataSetId)
        if (matchedSourceId != null) {
            builder.putSelectedSourceIdForDataSetId(newDataSetId, matchedSourceId)
        }
    }
}

fun setSelectedDataSetIdKeepingSourceAsync(
    context: Context,
    newDataSetId: Long,
    repository: Repository,
) {
    AppScope.io.launch { setSelectedDataSetIdKeepingSource(context, newDataSetId, repository) }
}

fun setSelectedItemIdAsync(context: Context, dataSetId: Long, itemId: Long) {
    AppScope.io.launch { setSelectedItemId(context, dataSetId, itemId) }
}

fun setSelectedSourceIdAsync(context: Context, dataSetId: Long, sourceId: Long) {
    AppScope.io.launch { setSelectedSourceId(context, dataSetId, sourceId) }
}

fun setSelectedHomeScreenTabIndexAsync(context: Context, tabIndex: Long) {
    AppScope.io.launch { setSelectedHomeScreenTabIndex(context, tabIndex) }
}
