package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import dev.yuyuyuyuyu.leafarium.data.MyAccount

@Composable
fun SignInScreen(
    myAccount: MyAccount,
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        SignInProviders(emailDividerText = "or sign in with email", myAccount = myAccount)
        EmailLinkForm(
            sendText = "Email me a sign-in link",
            myAccount = myAccount,
            onSent = { email -> onOpen(AuthScreen.CheckEmail(email = email)) },
        )
    }
}
