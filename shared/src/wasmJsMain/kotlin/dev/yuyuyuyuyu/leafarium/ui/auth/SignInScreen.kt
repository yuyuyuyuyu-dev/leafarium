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
    AuthPage(modifier = modifier) {
        AuthHeading(
            title = "Sign in",
            description =
                AnnotatedString(
                    "Enter your email and we’ll send you a link. No password needed. If you’re new, the link creates your account.",
                ),
        )
        EmailLinkForm(
            sendText = "Email me a sign-in link",
            myAccount = myAccount,
            onSent = { email -> onOpen(AuthScreen.CheckEmail(email = email)) },
        )
    }
}
