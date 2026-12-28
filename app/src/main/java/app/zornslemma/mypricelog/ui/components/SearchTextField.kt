package app.zornslemma.mypricelog.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.ui.maxSearchLength
import app.zornslemma.mypricelog.ui.screenHorizontalBorder

@Composable
fun SearchTextField(
    label: String = stringResource(R.string.label_search),
    value: TextFieldValue,
    maxLength: Int = maxSearchLength,
    onValueChange: (TextFieldValue) -> Unit,
    enabled: Boolean = true,
    onClearClick: () -> Unit,
) {
    FilteredTextField(
        value = value,
        onCandidateValueChange = createOnCandidateValueChangeMaxLength(maxLength),
        onValueChange = onValueChange,
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = {
            // ENHANCE: This icon does have a large-ish touch area, but the visible highlight when
            // touched is pretty small and tightly fits "around" the icon. Can/should this visual
            // highlight box be larger?
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.content_description_search),
                // tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.content_description_clear_search_text),
                modifier = Modifier.clickable { onClearClick() },
            )
        },
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = screenHorizontalBorder)
                .padding(bottom = 8.dp),
        singleLine = true,
    )
}
