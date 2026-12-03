package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

@Composable
fun SignUpScreen(
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = rememberTextFieldState()
    val handle = rememberTextFieldState()
    val email = rememberTextFieldState()
    val password = rememberTextFieldState()
    AuthPage(
        modifier = modifier,
        footer = {
            AuthFooter(
                question = "Already have an account?",
                action = "Sign in",
                onAction = { onOpen(AuthScreen.SignIn) },
            )
        },
    ) {
        AuthHeading(title = "Create your account", description = AnnotatedString("Grow your Tree and post your first Leaf."))
        SignInProviders(emailDividerText = "or sign up with email")
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            AuthField(label = "Name") {
                AuthTextInput(state = name, description = "Name", kind = AuthInputKind.Name)
            }
            AuthField(
                label = "Handle",
                supportingText = { FieldHint(text = "Letters, numbers and underscores. Others find you by it.") },
            ) {
                AuthTextInput(state = handle, description = "Handle", kind = AuthInputKind.Handle)
            }
            AuthField(label = "Email") {
                AuthTextInput(state = email, description = "Email", kind = AuthInputKind.Email)
            }
            AuthField(
                label = "Password",
                supportingText = { FieldHint(text = "At least 8 characters.") },
            ) {
                AuthPasswordInput(state = password, description = "Password")
            }
            AuthPrimaryButton(
                text = "Create account",
                onClick = { onOpen(AuthScreen.CheckEmail(email = email.text.toString())) },
            )
        }
    }
}
