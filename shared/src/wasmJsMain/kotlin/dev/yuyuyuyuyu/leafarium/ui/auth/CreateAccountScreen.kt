package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.data.SignUpLink
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors

@Composable
fun CreateAccountScreen(
    email: String,
    myAccount: MyAccount,
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthPage(
        modifier = modifier,
        footer = { AuthFooter(action = "Use a different email", onAction = { onOpen(AuthScreen.SignIn) }) },
    ) {
        AuthHeading(
            title = "Create your account",
            description =
                buildAnnotatedString {
                    append("No account uses ")
                    withStyle(SpanStyle(color = LeafariumColors.Ink, fontWeight = FontWeight.SemiBold)) {
                        append(email)
                    }
                    append(" yet. Choose the name and handle other Trees will see.")
                },
        )
        ChosenTreeForm(
            submitText = "Create account",
            failedText = "The link could not be sent. Wait a minute and try again.",
            onSubmit = { chosen ->
                when (myAccount.emailSignUpLink(to = email, tree = chosen)) {
                    SignUpLink.Sent -> {
                        onOpen(AuthScreen.CheckEmail(email = email, chosenTree = chosen))
                        TreeChoice.Accepted
                    }

                    SignUpLink.HandleTaken -> {
                        TreeChoice.HandleTaken
                    }

                    SignUpLink.Failed -> {
                        TreeChoice.Failed
                    }
                }
            },
        )
    }
}
