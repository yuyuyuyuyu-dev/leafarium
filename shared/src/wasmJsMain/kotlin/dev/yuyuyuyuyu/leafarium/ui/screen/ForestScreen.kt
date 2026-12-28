package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.MyLeaves
import dev.yuyuyuyuyu.leafarium.ui.editor.ForestComposer
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafItem
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator

@Composable
fun ForestScreen(
    navigator: Navigator,
    myLeaves: MyLeaves,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val newest = myLeaves.leaves.firstOrNull()?.id
    LaunchedEffect(newest) {
        if (newest != null) {
            listState.scrollToItem(0)
        }
    }
    LazyColumn(modifier, listState) {
        if (!compact) {
            item { ScreenHeader(title = "Forest", subtitle = "Leaves from the Trees you follow") }
            item { ForestComposer(me = myLeaves.tree, onPost = myLeaves::post) }
        }
        if (myLeaves.leaves.isEmpty()) {
            item { EmptyState("No Leaves here yet.") }
        }
        items(myLeaves.leaves, key = { it.id }) { leaf ->
            LeafItem(leaf, navigator, horizontalPadding = if (compact) 16.dp else 24.dp)
        }
    }
}
