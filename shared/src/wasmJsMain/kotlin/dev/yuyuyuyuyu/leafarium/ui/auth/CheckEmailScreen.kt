package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors

@Composable
fun CheckEmailScreen(
    email: String,
    onOpen: (AuthScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    var resent by remember { mutableStateOf(false) }
    AuthPage(
        modifier = modifier,
        cardAlignment = Alignment.CenterHorizontally,
        footer = { AuthFooter(action = "Back to sign in", onAction = { onOpen(AuthScreen.SignIn) }) },
    ) {
        MailBadge()
        AuthHeading(
            title = "Check your email",
            description =
                buildAnnotatedString {
                    append("We sent a confirmation link to ")
                    withStyle(SpanStyle(color = LeafariumColors.Ink, fontWeight = FontWeight.SemiBold)) {
                        append(email.ifBlank { "your email" })
                    }
                    append(". Open it to finish creating your account.")
                },
            textAlign = TextAlign.Center,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AuthSecondaryButton(text = "Resend email", onClick = { resent = true })
            if (resent) {
                ResentNotice()
            }
            Text(
                text = "Can’t find it? Look in your spam folder.",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = LeafariumColors.Muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ResentNotice() {
    Row(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = LeafariumColors.PrimaryDeep, modifier = Modifier.size(16.dp))
        Text("Sent again. It can take a minute to arrive.", style = MaterialTheme.typography.bodySmall, color = LeafariumColors.PrimaryDeep)
    }
}
