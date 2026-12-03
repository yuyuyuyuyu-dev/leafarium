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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    labelAction: @Composable () -> Unit = {},
    supportingText: @Composable () -> Unit = {},
    input: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            labelAction()
        }
        input()
        supportingText()
    }
}

@Composable
fun AuthTextInput(
    state: TextFieldState,
    description: String,
    kind: AuthInputKind,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        textStyle = inputTextStyle(),
        keyboardOptions = KeyboardOptions(keyboardType = kind.keyboardType, imeAction = ImeAction.Next),
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(LeafariumColors.Primary),
        decorator =
            TextFieldDecorator { innerTextField ->
                InputFrame(focused = focused, isError = false) {
                    if (kind.prefix != null) {
                        Text(kind.prefix, style = inputTextStyle(), color = LeafariumColors.Muted)
                    }
                    Box(Modifier.weight(1f).padding(end = 14.dp)) {
                        if (kind.placeholder != null && state.text.isEmpty()) {
                            Text(kind.placeholder, style = inputTextStyle(), color = LeafariumColors.Muted)
                        }
                        innerTextField()
                    }
                }
            },
    )
}

@Composable
fun AuthPasswordInput(
    state: TextFieldState,
    description: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    var revealed by remember { mutableStateOf(false) }
    BasicSecureTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        textStyle = inputTextStyle(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        interactionSource = interactionSource,
        cursorBrush = SolidColor(LeafariumColors.Primary),
        textObfuscationMode = if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
        decorator =
            TextFieldDecorator { innerTextField ->
                InputFrame(focused = focused, isError = isError) {
                    Box(Modifier.weight(1f)) { innerTextField() }
                    IconButton(onClick = { revealed = !revealed }) {
                        Icon(
                            imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (revealed) "Hide password" else "Show password",
                            tint = LeafariumColors.Subtle,
                        )
                    }
                }
            },
    )
}

@Composable
fun FieldHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = MaterialTheme.typography.bodySmall, fontSize = 13.sp, color = LeafariumColors.Muted, modifier = modifier)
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
