package dev.yuyuyuyuyu.leafarium.ui.editor

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun PostFailure(modifier: Modifier = Modifier) {
    Text(
        text = "Your Leaf could not be posted. Try again.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier,
    )
}
