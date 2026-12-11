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
            description = AnnotatedString("Enter your email. No password needed. If you’re new, you’ll create an account next."),
        )
        EmailLinkForm(myAccount = myAccount, onOpen = onOpen)
    }
}
