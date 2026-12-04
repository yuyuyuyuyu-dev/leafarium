package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.ui.text.input.KeyboardType

enum class AuthInputKind(
    val keyboardType: KeyboardType,
    val prefix: String?,
    val placeholder: String?,
) {
    Name(keyboardType = KeyboardType.Text, prefix = null, placeholder = null),
    Handle(keyboardType = KeyboardType.Ascii, prefix = "@", placeholder = null),
    Email(keyboardType = KeyboardType.Email, prefix = null, placeholder = "you@example.com"),
}
