package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.ui.form.FieldError
import dev.yuyuyuyuyu.leafarium.ui.form.FormField
import dev.yuyuyuyuyu.leafarium.ui.form.FormInput
import dev.yuyuyuyuyu.leafarium.ui.form.FormInputKind
import dev.yuyuyuyuyu.leafarium.ui.tree.ChosenTree
import dev.yuyuyuyuyu.leafarium.ui.tree.chosenTreeFrom
import kotlinx.coroutines.launch

@Composable
fun ChosenTreeForm(
    submitText: String,
    failedText: String,
    onSubmit: suspend (ChosenTree) -> TreeChoice,
    modifier: Modifier = Modifier,
) {
    val name = rememberTextFieldState()
    val handle = rememberTextFieldState()
    var submitting by remember { mutableStateOf(false) }
    var nameFailure by remember { mutableStateOf<String?>(null) }
    var handleFailure by remember { mutableStateOf<String?>(null) }
    var submitFailure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val submit: () -> Unit = submit@{
        val chosen = chosenTreeFrom(typedName = name.text, typedHandle = handle.text)
        nameFailure = chosen.nameFailure
        handleFailure = chosen.handleFailure
        submitFailure = null
        if (nameFailure != null || handleFailure != null || submitting) return@submit
        submitting = true
        scope.launch {
            when (onSubmit(chosen)) {
                TreeChoice.Accepted -> Unit
                TreeChoice.HandleTaken -> handleFailure = "That handle is taken. Try another one."
                TreeChoice.Failed -> submitFailure = failedText
            }
            submitting = false
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FormField(label = "Name", supportingText = { nameFailure?.let { FieldError(text = it) } }) {
            FormInput(kind = FormInputKind.Name, state = name, isError = nameFailure != null)
        }
        FormField(label = "Handle", supportingText = { handleFailure?.let { FieldError(text = it) } }) {
            FormInput(kind = FormInputKind.Handle, state = handle, onSubmit = submit, isError = handleFailure != null)
        }
        submitFailure?.let { FieldError(text = it) }
        AuthPrimaryButton(text = submitText, onClick = submit, enabled = !submitting)
    }
}
