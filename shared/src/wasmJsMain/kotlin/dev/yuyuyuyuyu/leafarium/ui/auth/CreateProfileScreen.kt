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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.data.ProfileCreation
import kotlinx.coroutines.launch

private const val LONGEST_NAME = 50
private val handlePattern = Regex("^[A-Za-z0-9_]{1,30}$")

@Composable
fun CreateProfileScreen(
    myAccount: MyAccount,
    modifier: Modifier = Modifier,
) {
    val name = rememberTextFieldState()
    val handle = rememberTextFieldState()
    var saving by remember { mutableStateOf(false) }
    var nameFailure by remember { mutableStateOf<String?>(null) }
    var handleFailure by remember { mutableStateOf<String?>(null) }
    var saveFailure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val save: () -> Unit = save@{
        val chosenName = name.text.toString().trim()
        val chosenHandle =
            handle.text
                .toString()
                .trim()
                .removePrefix("@")
        nameFailure = nameFailureOf(chosenName)
        handleFailure = if (handlePattern.matches(chosenHandle)) null else "Use up to 30 letters, numbers, or underscores."
        saveFailure = null
        if (nameFailure != null || handleFailure != null || saving) return@save
        saving = true
        scope.launch {
            when (myAccount.createProfile(name = chosenName, handle = chosenHandle)) {
                ProfileCreation.Created -> Unit
                ProfileCreation.HandleTaken -> handleFailure = "That handle is taken. Try another one."
                ProfileCreation.Failed -> saveFailure = "Your Tree could not be planted. Wait a minute and try again."
            }
            saving = false
        }
    }
    AuthPage(modifier = modifier) {
        AuthHeading(
            title = "Plant your Tree",
            description = AnnotatedString("Choose the name and handle other Trees will see."),
        )
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            AuthField(label = "Name", supportingText = { nameFailure?.let { FieldError(text = it) } }) {
                AuthInput(kind = AuthInputKind.Name, state = name, isError = nameFailure != null)
            }
            AuthField(label = "Handle", supportingText = { handleFailure?.let { FieldError(text = it) } }) {
                AuthInput(kind = AuthInputKind.Handle, state = handle, onSubmit = save, isError = handleFailure != null)
            }
            saveFailure?.let { FieldError(text = it) }
            AuthPrimaryButton(text = "Plant my Tree", onClick = save, enabled = !saving)
        }
    }
}

private fun nameFailureOf(name: String): String? =
    when {
        name.isEmpty() -> "Enter your name."
        name.length > LONGEST_NAME -> "Use $LONGEST_NAME characters or fewer."
        else -> null
    }
