package app.zornslemma.mypricelog.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.zornslemma.mypricelog.R

@Composable
fun ItemSelector(
    itemName: String,
    enabled: Boolean,
    visuallyEnabled: Boolean = enabled,
    onClick: () -> Unit,
    supportingText: @Composable (() -> Unit)? = null,
) {
    val clickableModifier =
        if (enabled) {
            Modifier.clickable { onClick() }
        } else {
            Modifier
        }

    TextField(
        value = itemName,
        onValueChange = { /* No-op, read-only */ },
        label = { Text(stringResource(R.string.label_item)) },
        enabled = false, // so Modifier.clickable() works
        modifier = Modifier.fillMaxWidth().then(clickableModifier),
        readOnly = true,
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.content_description_search_products),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        // There might be an argument that this should "sometimes" get the focused colours,
        // but since clicking on it immediately opens a full screen dialog, I think it's
        // probably reasonable to hard-code false here.
        colors = if (visuallyEnabled) myTextFieldColors(false) else TextFieldDefaults.colors(),
        supportingText = supportingText,
    )
}
