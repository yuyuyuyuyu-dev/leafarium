package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.data.ProfileCreation

@Composable
fun CreateProfileScreen(
    myAccount: MyAccount,
    modifier: Modifier = Modifier,
) {
    AuthPage(modifier = modifier) {
        AuthHeading(
            title = "Plant your Tree",
            description = AnnotatedString("Choose the name and handle other Trees will see."),
        )
        ChosenTreeForm(
            submitText = "Plant my Tree",
            failedText = "Your Tree could not be planted. Wait a minute and try again.",
            onSubmit = { chosen ->
                when (myAccount.createProfile(name = chosen.name, handle = chosen.handle)) {
                    ProfileCreation.Created -> TreeChoice.Accepted
                    ProfileCreation.HandleTaken -> TreeChoice.HandleTaken
                    ProfileCreation.Failed -> TreeChoice.Failed
                }
            },
        )
    }
}
