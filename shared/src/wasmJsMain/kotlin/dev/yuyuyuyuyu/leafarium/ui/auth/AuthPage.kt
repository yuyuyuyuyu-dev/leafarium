package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors

@Composable
fun AuthPage(
    modifier: Modifier = Modifier,
    cardAlignment: Alignment.Horizontal = Alignment.Start,
    footer: @Composable () -> Unit = {},
    card: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.widthIn(max = 440.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = LeafariumColors.Surface,
            border = BorderStroke(1.dp, LeafariumColors.Line),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 36.dp, vertical = 40.dp),
                horizontalAlignment = cardAlignment,
                verticalArrangement = Arrangement.spacedBy(24.dp),
                content = card,
            )
        }
        footer()
    }
}

@Composable
fun AuthHeading(
    title: String,
    description: AnnotatedString,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = LeafariumColors.Muted,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(onClick = onClick, modifier = modifier.fillMaxWidth().height(52.dp), enabled = enabled) {
        Text(text, fontSize = 16.sp)
    }
}

@Composable
fun AuthSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(52.dp),
        enabled = enabled,
        border = BorderStroke(1.dp, LeafariumColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = LeafariumColors.PrimaryDeep),
    ) {
        Text(text, fontSize = 16.sp)
    }
}

@Composable
fun AuthFooter(
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    question: String? = null,
) {
    FlowRow(modifier, itemVerticalAlignment = Alignment.CenterVertically) {
        if (question != null) {
            Text(question, style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Subtle)
        }
        TextButton(onClick = onAction) {
            Text(action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun MailBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(64.dp).background(LeafariumColors.PrimarySoft, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Email, contentDescription = null, tint = LeafariumColors.PrimaryDeep, modifier = Modifier.size(28.dp))
    }
}
