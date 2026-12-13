package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import dev.yuyuyuyuyu.leafarium.data.AccountCreation
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors

@Composable
fun CreateAccountScreen(
    myAccount: MyAccount,
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthPage(
        modifier = modifier,
        footer = {
            AuthFooter(
                action = "Use a different email",
                onAction = {
                    myAccount.forgetFollowedLink()
                    onOpen(AuthScreen.SignIn)
                },
            )
        },
    ) {
        AuthHeading(
            title = "Create your account",
            description =
                buildAnnotatedString {
                    append("Choose the name and handle other Trees will see. Your account will use ")
                    withStyle(SpanStyle(color = LeafariumColors.Ink, fontWeight = FontWeight.SemiBold)) {
                        append(myAccount.signUpLink?.email.orEmpty())
                    }
                    append(".")
                },
        )
        ChosenTreeForm(
            submitText = "Create account",
            failedText = "Your account could not be created. Wait a minute and try again.",
            onSubmit = { chosen ->
                when (myAccount.createAccount(name = chosen.name, handle = chosen.handle)) {
                    AccountCreation.Created, AccountCreation.LinkExpired -> TreeChoice.Accepted
                    AccountCreation.HandleTaken -> TreeChoice.HandleTaken
                    AccountCreation.Failed -> TreeChoice.Failed
                }
            },
        )
    }
}
