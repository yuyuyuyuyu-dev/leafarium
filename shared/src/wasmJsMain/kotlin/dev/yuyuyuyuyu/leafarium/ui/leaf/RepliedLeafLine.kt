package dev.yuyuyuyuyu.leafarium.ui.leaf

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.yuyuyuyuyu.leafarium.data.RepliedLeaf
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator

@Composable
fun RepliedLeafLine(
    repliedLeaf: RepliedLeaf,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "In reply to @${repliedLeaf.tree.handle}",
        style = MaterialTheme.typography.bodySmall,
        color = LeafariumColors.Muted,
        modifier = modifier.clickable(onClickLabel = "Open the replied Leaf") { navigator.openLeaf(repliedLeaf.id) },
    )
}
