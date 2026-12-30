package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.LinkSending
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.ui.form.FieldError
import dev.yuyuyuyuyu.leafarium.ui.form.FormField
import dev.yuyuyuyuyu.leafarium.ui.form.FormInput
import dev.yuyuyuyuyu.leafarium.ui.form.FormInputKind
import kotlinx.coroutines.launch

@Composable
fun EmailLinkForm(
    myAccount: MyAccount,
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val email = rememberTextFieldState()
    var sending by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val send = {
        val address = email.text.toString().trim()
        if (address.isEmpty()) {
            failure = "Enter your email address."
        } else if (!sending) {
            failure = null
            sending = true
            scope.launch {
                when (myAccount.emailLink(to = address)) {
                    LinkSending.Sent -> onOpen(AuthScreen.CheckEmail(email = address))
                    LinkSending.Failed -> failure = "The link could not be sent. Wait a minute and try again."
                }
                sending = false
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FormField(
            label = "Email",
            supportingText = {
                val shownFailure = failure
                if (shownFailure != null) {
                    FieldError(text = shownFailure)
                }
            },
        ) {
            FormInput(kind = FormInputKind.Email, state = email, onSubmit = send, isError = failure != null)
        }
        AuthPrimaryButton(text = "Continue", onClick = send, enabled = !sending)
    }
}
