package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

@Composable
fun NewPasswordScreen(modifier: Modifier = Modifier) {
    val password = rememberTextFieldState()
    val confirmation = rememberTextFieldState()
    val mismatched = confirmation.text.isNotEmpty() && confirmation.text.toString() != password.text.toString()
    AuthPage(modifier = modifier) {
        AuthHeading(
            title = "Set a new password",
            description = AnnotatedString("Choose a password you don’t use anywhere else."),
        )
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            AuthField(
                label = "New password",
                supportingText = { FieldHint(text = "At least 8 characters.") },
            ) {
                AuthPasswordInput(state = password, description = "New password")
            }
            AuthField(
                label = "Confirm new password",
                supportingText = {
                    if (mismatched) {
                        FieldError(text = "The passwords don’t match.")
                    }
                },
            ) {
                AuthPasswordInput(state = confirmation, description = "Confirm new password", isError = mismatched)
            }
            AuthPrimaryButton(text = "Save and sign in", onClick = {})
        }
    }
}
