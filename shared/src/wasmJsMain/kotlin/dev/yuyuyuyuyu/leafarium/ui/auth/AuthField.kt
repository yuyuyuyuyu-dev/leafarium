package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors

@Composable
fun AuthField(
    label: String,
    modifier: Modifier = Modifier,
    supportingText: @Composable () -> Unit = {},
    input: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
        input()
        supportingText()
    }
}

enum class AuthInputKind(
    val description: String,
    val placeholder: String,
    val keyboardOptions: KeyboardOptions,
    val prefix: String? = null,
) {
    Email(
        description = "Email",
        placeholder = "you@example.com",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
    ),
    Name(
        description = "Name",
        placeholder = "Your name",
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    ),
    Handle(
        description = "Handle",
        placeholder = "your_handle",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
        prefix = "@",
    ),
}

@Composable
fun AuthInput(
    kind: AuthInputKind,
    state: TextFieldState,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,
    isError: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = kind.description },
        textStyle = inputTextStyle(),
        keyboardOptions = kind.keyboardOptions,
        onKeyboardAction = onSubmit?.let { submit -> KeyboardActionHandler { submit() } },
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(LeafariumColors.Primary),
        decorator =
            TextFieldDecorator { innerTextField ->
                InputFrame(focused = focused, isError = isError) {
                    if (kind.prefix != null) {
                        Text(kind.prefix, style = inputTextStyle(), color = LeafariumColors.Muted)
                    }
                    Box(Modifier.weight(1f).padding(end = 14.dp)) {
                        if (state.text.isEmpty()) {
                            Text(kind.placeholder, style = inputTextStyle(), color = LeafariumColors.Muted)
                        }
                        innerTextField()
                    }
                }
            },
    )
}

@Composable
fun FieldError(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun inputTextStyle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(color = LeafariumColors.Ink, fontSize = 16.sp)

@Composable
private fun InputFrame(
    focused: Boolean,
    isError: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor =
        when {
            isError -> MaterialTheme.colorScheme.error
            focused -> LeafariumColors.Primary
            else -> LeafariumColors.Outline
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(Color.White, shape)
                .border(if (focused || isError) 2.dp else 1.dp, borderColor, shape)
                .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
