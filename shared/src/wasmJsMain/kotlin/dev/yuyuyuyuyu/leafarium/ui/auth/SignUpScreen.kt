package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import dev.yuyuyuyuyu.leafarium.data.MyAccount

@Composable
fun SignUpScreen(
    myAccount: MyAccount,
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        SignInProviders(emailDividerText = "or sign up with email", myAccount = myAccount)
        EmailLinkForm(
            sendText = "Create account",
            myAccount = myAccount,
            onSent = { email -> onOpen(AuthScreen.CheckEmail(email = email)) },
            hint = "No password needed. We’ll email you a link to finish.",
        )
    }
}
