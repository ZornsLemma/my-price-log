package app.zornslemma.mypricelog.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.ui.maxNotesLength

// ENHANCE: Can/should I do something to scroll the screen when focus enters this and the
// caret is half-hidden?
@Composable
fun NotesTextField(modelState: String, onValueChange: (TextFieldValue) -> Unit, enabled: Boolean) {
    var notes by rememberSyncedTextFieldValue(modelState)
    FilteredTextField(
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.label_notes)) },
        keyboardOptions =
            KeyboardOptions(keyboardCapitalization(R.string.keyboard_capitalization_notes)),
        value = notes,
        onCandidateValueChange = createOnCandidateValueChangeMaxLength(maxNotesLength),
        onValueChange = {
            notes = it
            onValueChange(it)
        },
        enabled = enabled,
    )
}
