package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.Lookup
import dev.yuyuyuyuyu.leafarium.data.MyFollows
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import dev.yuyuyuyuyu.leafarium.ui.tree.TreeItem

@Composable
fun FollowingScreen(
    tree: Tree,
    leafarium: Leafarium,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    FollowList(
        title = "Following",
        owner = tree,
        lookup = rememberFollowList(owner = tree, myFollows = leafarium.myFollows) { leafarium.follows.treesFollowedBy(tree = it) },
        emptyMessage = "Not following any Trees yet.",
        leafarium = leafarium,
        navigator = navigator,
        modifier = modifier,
    )
}

@Composable
fun FollowersScreen(
    tree: Tree,
    leafarium: Leafarium,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    FollowList(
        title = "Followers",
        owner = tree,
        lookup = rememberFollowList(owner = tree, myFollows = leafarium.myFollows) { leafarium.follows.followersOf(tree = it) },
        emptyMessage = "No followers yet.",
        leafarium = leafarium,
        navigator = navigator,
        modifier = modifier,
    )
}

@Composable
private fun FollowList(
    title: String,
    owner: Tree,
    lookup: Lookup<List<Tree>>,
    emptyMessage: String,
    leafarium: Leafarium,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier) {
        item { ScreenHeader(title = title, subtitle = "@${owner.handle}", onBack = navigator.back) }
        when (lookup) {
            Lookup.InProgress -> {}

            Lookup.Missing, Lookup.Failed -> {
                item { EmptyState("$title could not be loaded. Try again later.") }
            }

            is Lookup.Found -> {
                if (lookup.value.isEmpty()) {
                    item { EmptyState(emptyMessage) }
                }
                items(lookup.value, key = { it.id }) { tree ->
                    TreeItem(tree = tree, leafarium = leafarium, navigator = navigator)
                }
            }
        }
    }
}

@Composable
private fun rememberFollowList(
    owner: Tree,
    myFollows: MyFollows,
    find: suspend (Tree) -> Lookup<List<Tree>>,
): Lookup<List<Tree>> {
    var lookup by remember(owner.id) { mutableStateOf<Lookup<List<Tree>>>(Lookup.InProgress) }
    LaunchedEffect(owner.id, myFollows.followedTrees) {
        val latest = find(owner)
        if (latest is Lookup.Found || lookup !is Lookup.Found) {
            lookup = latest
        }
    }
    return lookup
}
