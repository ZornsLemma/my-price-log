package app.zornslemma.mypricelog.ui.common

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.zornslemma.mypricelog.ui.spinnerDelayMillis
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.launch

sealed class AsyncOperationStatus {
    object Idle : AsyncOperationStatus()

    object Busy : AsyncOperationStatus()

    // After a short time in Busy, we transition to BusyForAWhile. The idea here is that if we are
    // going to show a spinner or similar to indicate to the user that an operation is in progress,
    // we only want to do so if the operation is not effectively instantaneous on a human scale.
    object BusyForAWhile : AsyncOperationStatus()

    data class Success(val id: Long?) : AsyncOperationStatus()

    data class Error(val message: String) : AsyncOperationStatus()
}

fun AsyncOperationStatus.isNotBusy(): Boolean {
    return when (this) {
        is AsyncOperationStatus.Busy,
        is AsyncOperationStatus.BusyForAWhile,
        is AsyncOperationStatus.Success -> false
        else -> true
    }
}

fun CoroutineScope.runAsyncOperation(
    tag: String,
    operationName: String,
    asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>,
    isSafeToPerform: suspend () -> Boolean = { true },
    content: suspend () -> AsyncOperationStatus,
) {
    // Corner cases like very slow devices may result in an async operation being kicked off
    // multiple times if the user is able to click a button multiple times before the recomposition
    // with the button disabled. We can't use asyncOperationStatus.state to detect this reliably
    // because it is set via the asynchronous update() function which may not execute before the
    // second click comes in. We therefore have to maintain a separate synchronous state.
    // (dropUnlessResumed() doesn't solve this, it only debounces navigation-triggering actions.)
    if (asyncOperationStatus.synchronousState != AsyncOperationStatus.Idle) {
        Log.w(tag, "Ignoring runAsyncOperation($operationName) as another operation is in progress")
        return
    }

    asyncOperationStatus.synchronousUpdate(AsyncOperationStatus.Busy)
    try {
        this.launch {
            if (isSafeToPerform()) {
                asyncOperationStatus.update(AsyncOperationStatus.Busy)
                try {
                    asyncOperationStatus.update(content())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(tag, "Unexpected exception", e)
                    asyncOperationStatus.update(
                        AsyncOperationStatus.Error("$operationName failed: $e")
                    )
                }
            } else {
                asyncOperationStatus.synchronousUpdate(AsyncOperationStatus.Idle)
            }
        }
    } catch (e: Exception) {
        // launch() failed.
        asyncOperationStatus.synchronousUpdate(AsyncOperationStatus.Idle)
        throw e
    }
}

@Composable
fun AsyncOperationStatusManager(
    asyncOperationStatus: SyncedStateEvent<AsyncOperationStatus>,
    onIdle: () -> Unit = {},
    onSuccess: suspend (Long?) -> Unit = { asyncOperationStatus.update(AsyncOperationStatus.Idle) },
    onError: (String) -> Unit,
) {
    LaunchedEffect(Unit) {
        // We use buffer() here because we want to update() while we are already collecting; we
        // might get a deadlock otherwise.
        asyncOperationStatus.events.buffer().collect { event ->
            when (event) {
                AsyncOperationStatus.Idle -> {
                    onIdle()
                }

                AsyncOperationStatus.Busy -> {
                    delay(spinnerDelayMillis)
                    // The state might not be busy anymore, so check first before updating to avoid
                    // a race condition.
                    if (asyncOperationStatus.state.value == AsyncOperationStatus.Busy) {
                        asyncOperationStatus.update(AsyncOperationStatus.BusyForAWhile)
                    }
                }

                is AsyncOperationStatus.Success -> {
                    onSuccess(event.id)
                }

                is AsyncOperationStatus.Error -> {
                    asyncOperationStatus.update(AsyncOperationStatus.Idle)
                    onError(event.message)
                }

                else -> {}
            }
        }
    }
}
