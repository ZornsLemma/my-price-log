@file:OptIn(ExperimentalMaterial3Api::class)

package app.zornslemma.mypricelog.ui.components.generaledit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.debug.debugDelay
import app.zornslemma.mypricelog.debug.debugThrow
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatusManager
import app.zornslemma.mypricelog.ui.common.isNotBusy
import app.zornslemma.mypricelog.ui.common.runAsyncOperation
import app.zornslemma.mypricelog.ui.components.AsyncOperationErrorAlertDialog
import app.zornslemma.mypricelog.ui.components.ConfirmDialog
import app.zornslemma.mypricelog.ui.components.SmallCircularProgressIndicator
import app.zornslemma.mypricelog.ui.fullScreenDialogHorizontalBorder
import app.zornslemma.mypricelog.ui.fullScreenDialogVerticalBorder
import kotlinx.coroutines.CoroutineScope

private const val TAG = "GeneralEditScreen"

@Composable
fun GeneralEditScreen(
    stateHolder: GeneralEditScreenStateHolder,
    title: @Composable () -> Unit,
    isDirty: () -> Boolean,
    validateForSave: suspend () -> Boolean,
    performSave: suspend () -> Long,
    onIdle: () -> Unit,
    requestClose: (Long?) -> Unit,
    useBackNavigationIcon: Boolean = false,
    useVerticalScroll: Boolean = true,
    showSave: Boolean = true,
    horizontalPadding: Dp = fullScreenDialogHorizontalBorder,
    verticalPadding: Dp = fullScreenDialogVerticalBorder,
    content: @Composable ((() -> Unit)) -> Unit,
) {
    val saveStatus by stateHolder.asyncOperationStatus.collectAsStateWithLifecycle()
    val isNotBusy = saveStatus.isNotBusy()
    var showConfirmDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var showErrorDialogMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showBusySnackbar by rememberSaveable { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var saving by rememberSaveable { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // We can't use dropUnlessResumed here as we have a parameter, so pseudo-inline it.
    val localLifecycleOwner = LocalLifecycleOwner.current
    fun requestCloseDebounced(id: Long?) {
        if (
            localLifecycleOwner.lifecycle.currentState.isAtLeast(
                androidx.lifecycle.Lifecycle.State.RESUMED
            )
        ) {
            requestClose(id)
        }
    }

    fun requestDismiss() {
        if (isDirty()) {
            showConfirmDiscardDialog = true
        } else {
            requestCloseDebounced(null)
        }
    }

    BackHandler {
        if (isNotBusy) {
            requestDismiss()
        } else {
            // I've discussed this with LLMs and it's not clear if - from a UI perspective - we
            // should do this or not, but I'll go with it for now.
            showBusySnackbar = true
        }
    }

    AsyncOperationStatusManager(
        stateHolder.asyncOperationStatus,
        onIdle = {
            saving = false
            onIdle()
        },
        onSuccess = {
            // We don't update asyncOperationStatus to Idle, because we're going to leave the screen
            // and we don't want to re-enable the controls for a few milliseconds first.
            id ->
            requestCloseDebounced(id)
        },
        onError = { message -> showErrorDialogMessage = message },
    )

    val verticalScrollModifier =
        if (useVerticalScroll) Modifier.verticalScroll(scrollState) else Modifier

    fun requestSave() {
        // We could check isDirty here and just dismiss without saving if
        // there's nothing to save, but it's probably best (given there's no
        // history table which would get bloated) just to save regardless.
        stateHolder.saveAttempted = true
        runGeneralEditScreenOperation(
            stateHolder = stateHolder,
            coroutineScope = coroutineScope,
            isSafeToPerform = validateForSave,
            perform = {
                saving = true
                debugDelay()
                performSave()
            },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(enabled = isNotBusy, onClick = { requestDismiss() }) {
                        Icon(
                            if (useBackNavigationIcon) Icons.AutoMirrored.Default.ArrowBack
                            else Icons.Default.Close,
                            contentDescription =
                                if (useBackNavigationIcon)
                                    stringResource(R.string.content_description_back)
                                else stringResource(R.string.content_description_close),
                        )
                    }
                },
                title = title,
                actions = {
                    if (showSave) {
                        TextButton(enabled = isNotBusy, onClick = { requestSave() }) {
                            // We do get rid of the spinner when we reach "success"; this might
                            // cause a small but legitimate visual glitch as the disabled "Save"
                            // button re-enables, but it feels confusing to close while showing the
                            // spinner, since it might suggest to the user we *haven't* finished
                            // but are for some reason closing anyway.
                            if (saving && saveStatus == AsyncOperationStatus.BusyForAWhile) {
                                SmallCircularProgressIndicator()
                            } else {
                                Text(stringResource(R.string.button_save))
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier.background(
                        MaterialTheme.colorScheme.surface
                    ) // because this is a full-screen dialog
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(horizontal = horizontalPadding)
                    .then(verticalScrollModifier)
                    .imePadding()
        ) {
            // The two vertical spacers here are to create a vertical border which we *can* draw
            // over using ErrorHighlightBox. (If we add "vertical = fullScreenDialogVerticalBorder"
            // to the parent Column's .padding(), we can't draw over it.) I have been unable to find
            // a really clear answer if we should have a vertical space between the top app bar and
            // the first "real" thing (e.g. a TextField) in the content, so I am going to let the
            // need to be able to draw an ErrorHighlightBox around the first thing in the content
            // make the decision for me. We apply this here for consistency across all dialogs. (In
            // practice the top app bar's background and the content's background are the same, so
            // it isn't normally that noticeable either way. You can see the difference more easily
            // by using a non-standard background for the dialog.)
            Spacer(modifier = Modifier.height(verticalPadding))
            content(::requestSave)
            Spacer(modifier = Modifier.height(verticalPadding))
        }
    }

    if (showConfirmDiscardDialog) {
        // I copied the wording of this dialog directly from a screenshot in the M3 documentation.
        ConfirmDialog(
            title = stringResource(R.string.title_discard_unsaved_changes),
            text = stringResource(R.string.message_unsaved_changes),
            dismissButtonLabel = stringResource(R.string.button_keep_editing),
            confirmButtonLabel = stringResource(R.string.button_discard),
            onDismissRequest = { showConfirmDiscardDialog = false },
            onConfirmRequest = { requestCloseDebounced(null) },
        )
    }

    if (showErrorDialogMessage != null) {
        AsyncOperationErrorAlertDialog(
            onDismissRequest = { showErrorDialogMessage = null },
            message = showErrorDialogMessage!!,
        )
    }

    val messageBusyPleaseWait = stringResource(R.string.message_busy_please_wait)
    LaunchedEffect(showBusySnackbar, messageBusyPleaseWait) {
        if (showBusySnackbar) {
            snackbarHostState.showSnackbar(messageBusyPleaseWait)
            showBusySnackbar = false
        }
    }
}

fun runGeneralEditScreenOperation(
    stateHolder: GeneralEditScreenStateHolder,
    coroutineScope: CoroutineScope,
    isSafeToPerform: suspend () -> Boolean,
    perform: suspend () -> Long?,
) {
    coroutineScope.runAsyncOperation(
        TAG,
        "runGeneralEditScreenOperation",
        stateHolder.asyncOperationStatus,
        isSafeToPerform,
    ) {
        debugThrow()
        val id = perform()
        debugDelay()
        AsyncOperationStatus.Success(id)
    }
}
