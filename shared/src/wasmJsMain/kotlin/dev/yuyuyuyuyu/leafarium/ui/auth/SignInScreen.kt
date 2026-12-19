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
                    if (myAccount.followedLinkExpired) {
                        "That link has expired or was already used. Enter your email to get a new one."
                    } else {
                        "Enter your email. No password needed. We’ll send you a link to sign in, or to create your account if you’re new."
                    },
                ),
        )
        EmailLinkForm(myAccount = myAccount, onOpen = onOpen)
    }
}
