package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import org.jetbrains.compose.resources.painterResource

@Composable
fun SignInProviders(
    emailDividerText: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SignInProvider.entries.forEach { provider ->
                SignInProviderButton(provider = provider)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(Modifier.weight(1f), color = LeafariumColors.Line)
            Text(emailDividerText, style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, color = LeafariumColors.Muted)
            HorizontalDivider(Modifier.weight(1f), color = LeafariumColors.Line)
        }
    }
}

@Composable
private fun SignInProviderButton(provider: SignInProvider) {
    OutlinedButton(
        onClick = {},
        modifier = Modifier.fillMaxWidth().height(48.dp),
        border = BorderStroke(1.dp, LeafariumColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = LeafariumColors.Ink),
    ) {
        Image(painterResource(provider.logo), contentDescription = null, modifier = Modifier.padding(end = 10.dp).size(18.dp))
        Text("Continue with ${provider.label}", fontSize = 15.sp)
    }
}
