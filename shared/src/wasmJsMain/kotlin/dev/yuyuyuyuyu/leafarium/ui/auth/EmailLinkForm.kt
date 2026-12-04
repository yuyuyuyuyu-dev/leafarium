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
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import kotlinx.coroutines.launch

@Composable
fun EmailLinkForm(
    sendText: String,
    myAccount: MyAccount,
    onSent: (email: String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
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
                val sent = myAccount.emailSignInLink(to = address)
                sending = false
                if (sent) {
                    onSent(address)
                } else {
                    failure = "The link could not be sent. Wait a minute and try again."
                }
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        AuthField(
            label = "Email",
            supportingText = {
                val shownFailure = failure
                when {
                    shownFailure != null -> FieldError(text = shownFailure)
                    hint != null -> FieldHint(text = hint)
                }
            },
        ) {
            AuthEmailInput(state = email, onSubmit = send, isError = failure != null)
        }
        AuthPrimaryButton(text = sendText, onClick = send, enabled = !sending)
    }
}
