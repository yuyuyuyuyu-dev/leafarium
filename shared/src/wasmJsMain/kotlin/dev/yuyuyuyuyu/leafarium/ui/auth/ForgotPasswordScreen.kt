package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ForgotPasswordScreen(
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val email = rememberTextFieldState()
    var linkSent by remember { mutableStateOf(false) }
    AuthPage(
        modifier = modifier,
        cardAlignment = if (linkSent) Alignment.CenterHorizontally else Alignment.Start,
        footer = { AuthFooter(action = "Back to sign in", onAction = { onOpen(AuthScreen.SignIn) }) },
    ) {
        if (linkSent) {
            MailBadge()
            AuthHeading(
                title = "Check your email",
                description =
                    AnnotatedString(
                        "If an account uses that email, a reset link is on its way. The link works for a limited time.",
                    ),
                textAlign = TextAlign.Center,
            )
            AuthSecondaryButton(text = "Use a different email", onClick = { linkSent = false })
        } else {
            AuthHeading(
                title = "Reset your password",
                description = AnnotatedString("Enter the email you signed up with. We’ll send you a link to set a new password."),
            )
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                AuthField(label = "Email") {
                    AuthTextInput(state = email, description = "Email", kind = AuthInputKind.Email)
                }
                AuthPrimaryButton(text = "Send reset link", onClick = { linkSent = true })
            }
        }
    }
}
