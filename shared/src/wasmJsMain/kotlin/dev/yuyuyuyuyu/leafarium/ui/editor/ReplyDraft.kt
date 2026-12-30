package dev.yuyuyuyuyu.leafarium.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue

class ReplyDraft {
    var text by mutableStateOf(TextFieldValue())

    var failed by mutableStateOf(false)
        private set

    private var posting by mutableStateOf(false)

    val canPost: Boolean
        get() = text.text.isNotBlank() && !posting

    suspend fun post(onPost: suspend (String) -> Boolean) {
        if (canPost) {
            posting = true
            failed = !onPost(text.text.trim())
            if (!failed) {
                text = TextFieldValue()
            }
            posting = false
        }
    }
}
