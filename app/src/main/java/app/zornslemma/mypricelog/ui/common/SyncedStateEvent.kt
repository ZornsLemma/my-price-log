package app.zornslemma.mypricelog.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

// Represents a UI state that should be both:
// - Observable via [state] for UI rendering
// - Emitted via [events] for triggering side-effects
class SyncedStateEvent<T>(initialState: T) {
    private val _state = MutableStateFlow(initialState)
    private val _events = MutableSharedFlow<T>(extraBufferCapacity = 1)

    var synchronousState: T = initialState
        private set

    val state: StateFlow<T> = _state
    val events: SharedFlow<T> = _events

    @Composable fun collectAsStateWithLifecycle(): State<T> = _state.collectAsStateWithLifecycle()

    fun synchronousUpdate(value: T) {
        synchronousState = value
    }

    suspend fun update(value: T) {
        synchronousState = value
        _state.value = value
        _events.emit(value)
    }
}
