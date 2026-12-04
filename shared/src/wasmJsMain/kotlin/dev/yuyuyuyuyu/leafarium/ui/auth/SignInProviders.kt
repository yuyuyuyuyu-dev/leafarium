package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import kotlinx.coroutines.launch
import leafarium.shared.generated.resources.Res
import leafarium.shared.generated.resources.google_sans_medium
import leafarium.shared.generated.resources.logo_google
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource

@Composable
fun SignInProviders(
    emailDividerText: String,
    myAccount: MyAccount,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        GoogleSignInButton(onClick = { scope.launch { myAccount.continueWithGoogle() } })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(Modifier.weight(1f), color = LeafariumColors.Line)
            Text(emailDividerText, style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, color = LeafariumColors.Muted)
            HorizontalDivider(Modifier.weight(1f), color = LeafariumColors.Line)
        }
    }
}

@Composable
private fun GoogleSignInButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        border = BorderStroke(1.dp, GoogleSignInButtonColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = GoogleSignInButtonColors.Text),
        contentPadding = PaddingValues(horizontal = 14.4.dp),
    ) {
        Image(painterResource(Res.drawable.logo_google), contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Continue with Google",
            fontFamily = FontFamily(Font(Res.font.google_sans_medium, weight = FontWeight.Medium)),
            fontWeight = FontWeight.Medium,
            fontSize = 16.8.sp,
            lineHeight = 24.sp,
        )
    }
}

@Suppress("MagicNumber")
private object GoogleSignInButtonColors {
    val Outline = Color(0xFF747775)
    val Text = Color(0xFF1F1F1F)
}
