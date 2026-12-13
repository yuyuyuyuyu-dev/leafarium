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
import kotlinx.coroutines.launch

private const val LONGEST_NAME = 50
private val handlePattern = Regex("^[A-Za-z0-9_]{1,30}$")

data class ChosenTree(
    val name: String,
    val handle: String,
)

enum class TreeChoice {
    Accepted,
    HandleTaken,
    Failed,
}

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
        val chosen =
            ChosenTree(
                name = name.text.toString().trim(),
                handle =
                    handle.text
                        .toString()
                        .trim()
                        .removePrefix("@"),
            )
        nameFailure = nameFailureOf(chosen.name)
        handleFailure = if (handlePattern.matches(chosen.handle)) null else "Use up to 30 letters, numbers, or underscores."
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
        AuthField(label = "Name", supportingText = { nameFailure?.let { FieldError(text = it) } }) {
            AuthInput(kind = AuthInputKind.Name, state = name, isError = nameFailure != null)
        }
        AuthField(label = "Handle", supportingText = { handleFailure?.let { FieldError(text = it) } }) {
            AuthInput(kind = AuthInputKind.Handle, state = handle, onSubmit = submit, isError = handleFailure != null)
        }
        submitFailure?.let { FieldError(text = it) }
        AuthPrimaryButton(text = submitText, onClick = submit, enabled = !submitting)
    }
}

private fun nameFailureOf(name: String): String? =
    when {
        name.isEmpty() -> "Enter your name."
        name.length > LONGEST_NAME -> "Use $LONGEST_NAME characters or fewer."
        else -> null
    }
