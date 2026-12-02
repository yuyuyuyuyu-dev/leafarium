package dev.yuyuyuyuyu.leafarium.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafBody

enum class EditorMode(
    val label: String,
) {
    Write("Write"),
    Preview("Preview"),
}

@Composable
fun EditorModeSwitch(
    mode: EditorMode,
    onModeChange: (EditorMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(CircleShape)
                .background(LeafariumColors.Chip)
                .padding(4.dp)
                .selectableGroup(),
    ) {
        EditorMode.entries.forEach { entry ->
            val selected = entry == mode
            Text(
                text = entry.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) LeafariumColors.Ink else LeafariumColors.Subtle,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(if (selected) LeafariumColors.Surface else LeafariumColors.Chip)
                        .selectable(selected = selected, role = Role.Tab) { onModeChange(entry) }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
fun LeafPreview(
    draft: String,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    if (draft.isBlank()) {
        Text("Nothing to preview yet", color = LeafariumColors.Muted, modifier = modifier.padding(vertical = 8.dp))
    } else {
        LeafBody(markdown = draft, modifier = modifier.padding(vertical = 8.dp), textStyle = textStyle)
    }
}
