package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SignInScreen(
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val email = rememberTextFieldState()
    val password = rememberTextFieldState()
    AuthPage(
        modifier = modifier,
        footer = {
            AuthFooter(
                question = "New to Leafarium?",
                action = "Create an account",
                onAction = { onOpen(AuthScreen.SignUp) },
            )
        },
    ) {
        AuthHeading(title = "Sign in", description = AnnotatedString("Welcome back to the forest."))
        SignInProviders(emailDividerText = "or sign in with email")
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            AuthField(label = "Email") {
                AuthTextInput(state = email, description = "Email", kind = AuthInputKind.Email)
            }
            AuthField(
                label = "Password",
                labelAction = {
                    TextButton(
                        onClick = { onOpen(AuthScreen.ForgotPassword) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text("Forgot password?", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                },
            ) {
                AuthPasswordInput(state = password, description = "Password")
            }
            AuthPrimaryButton(text = "Sign in", onClick = {})
        }
    }
}
