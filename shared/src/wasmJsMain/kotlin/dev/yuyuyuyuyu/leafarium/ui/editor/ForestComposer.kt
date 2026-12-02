package dev.yuyuyuyuyu.leafarium.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.sample.SampleForest
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.tree.Avatar
import kotlinx.coroutines.launch

@Composable
fun ForestComposer(
    onPost: suspend (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf(TextFieldValue()) }
    var mode by remember { mutableStateOf(EditorMode.Write) }
    var posting by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(SampleForest.me)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ForestEditor(mode = mode, draft = draft, onDraftChange = { draft = it })
                FlowRow(
                    verticalArrangement = Arrangement.Center,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    MarkdownToolbar(
                        syntaxes = MarkdownSyntax.entries - MarkdownSyntax.Heading,
                        onApply = { draft = draft.applying(it) },
                    )
                    MarkdownBadge("Markdown", Modifier.padding(start = 8.dp))
                    Spacer(Modifier.weight(1f))
                    EditorModeSwitch(mode = mode, onModeChange = { mode = it }, modifier = Modifier.padding(end = 12.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                posting = true
                                failed = !onPost(draft.text.trim())
                                if (!failed) {
                                    draft = TextFieldValue()
                                    mode = EditorMode.Write
                                }
                                posting = false
                            }
                        },
                        enabled = draft.text.isNotBlank() && !posting,
                    ) {
                        Text("Post Leaf")
                    }
                }
                if (failed) {
                    PostFailure()
                }
            }
        }
        HorizontalDivider(color = LeafariumColors.Line)
    }
}

@Composable
private fun ForestEditor(
    mode: EditorMode,
    draft: TextFieldValue,
    onDraftChange: (TextFieldValue) -> Unit,
) {
    val textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp)
    when (mode) {
        EditorMode.Write -> {
            LeafTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = "What is growing on your Tree?",
                textStyle = textStyle,
                modifier = Modifier.heightIn(min = 56.dp),
            )
        }

        EditorMode.Preview -> {
            LeafPreview(draft = draft.text, textStyle = textStyle, modifier = Modifier.heightIn(min = 56.dp))
        }
    }
}
