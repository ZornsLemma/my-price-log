package app.zornslemma.mypricelog.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.zornslemma.mypricelog.R

@Composable
fun ConfirmDialog(
    icon: @Composable (() -> Unit)? = null,
    title: String,
    text: String,
    dismissButtonLabel: String = stringResource(R.string.button_cancel),
    confirmButtonLabel: String,
    onDismissRequest: () -> Unit,
    onConfirmRequest: () -> Unit,
) {
    AlertDialog(
        icon = icon,
        title = { Text(title) },
        text = { Text(text) },
        onDismissRequest = onDismissRequest,
        dismissButton = { TextButton(onClick = onDismissRequest) { Text(dismissButtonLabel) } },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismissRequest()
                    onConfirmRequest()
                }
            ) {
                Text(confirmButtonLabel)
            }
        },
    )
}
