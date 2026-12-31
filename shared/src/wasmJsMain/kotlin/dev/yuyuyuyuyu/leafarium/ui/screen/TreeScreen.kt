package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.data.FollowCounts
import dev.yuyuyuyuyu.leafarium.data.LeafEntry
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.Lookup
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.data.VisitedTree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafBody
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafItem
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import dev.yuyuyuyuyu.leafarium.ui.tree.Avatar
import dev.yuyuyuyuyu.leafarium.ui.tree.FollowButton

private enum class TreeSection(
    val title: String,
) {
    Leaves("Leaves"),
    Replies("Replies"),
    Likes("Likes"),
}

@Composable
fun TreeScreen(
    handle: String,
    leafarium: Leafarium,
    navigator: Navigator,
    modifier: Modifier = Modifier,
    headerAction: @Composable () -> Unit = {},
) {
    val myLeaves = leafarium.myLeaves
    val mine = handle == myLeaves.tree.handle
    val lookup =
        if (mine) {
            Lookup.Found(
                VisitedTree(tree = myLeaves.tree, leaves = myLeaves.leaves, sharedLeaves = leafarium.myShares.sharedLeaves),
            )
        } else {
            rememberLookup(key = handle, viewer = leafarium.myAccount.email) { leafarium.trees.visit(handle = it) }
        }
    val visited = (lookup as? Lookup.Found)?.value
    val followCounts = visited?.let { rememberFollowCounts(tree = it.tree, leafarium = leafarium) }
    var section by remember(handle) { mutableStateOf(TreeSection.Leaves) }
    val sectionEntries = visited?.let { rememberEntriesIn(section = section, visited = it, leafarium = leafarium) }
    LazyColumn(modifier) {
        item {
            ScreenHeader(
                title = visited?.tree?.name ?: "Tree",
                subtitle = visited?.let { "${it.leaves.size} Leaves" },
                onBack = navigator.back,
                divider = false,
                action = headerAction,
            )
        }
        when (lookup) {
            Lookup.InProgress -> {}

            Lookup.Missing -> {
                item { EmptyState("This Tree has not been planted.") }
            }

            Lookup.Failed -> {
                item { EmptyState("This Tree could not be loaded. Try again later.") }
            }

            is Lookup.Found -> {
                item {
                    TreeProfile(tree = lookup.value.tree, followCounts = followCounts, navigator = navigator) {
                        if (!mine) {
                            FollowButton(tree = lookup.value.tree, myFollows = leafarium.myFollows, navigator = navigator)
                        } else if (lookup.value.tree.handle
                                .isNotEmpty()
                        ) {
                            OutlinedButton(
                                onClick = { navigator.editTree(lookup.value.tree) },
                            ) { Text("Edit Tree", color = LeafariumColors.Ink) }
                        }
                    }
                }
                item { TreeSectionTabs(selected = section, onSelect = { section = it }) }
                sectionEntries?.let {
                    entriesIn(section = section, lookup = it, leafarium = leafarium, navigator = navigator)
                }
            }
        }
    }
}

@Composable
private fun rememberEntriesIn(
    section: TreeSection,
    visited: VisitedTree,
    leafarium: Leafarium,
): Lookup<List<LeafEntry>> =
    when (section) {
        TreeSection.Leaves -> {
            Lookup.Found(visited.entries)
        }

        TreeSection.Replies -> {
            rememberEntriesOf(tree = visited.tree, leafarium = leafarium) { leafarium.trees.repliesBy(tree = it) }
        }

        TreeSection.Likes -> {
            rememberEntriesOf(tree = visited.tree, leafarium = leafarium) { leafarium.trees.leavesLikedBy(tree = it) }
        }
    }

@Composable
private fun rememberEntriesOf(
    tree: Tree,
    leafarium: Leafarium,
    find: suspend (Tree) -> Lookup<List<LeafEntry>>,
): Lookup<List<LeafEntry>> =
    if (tree.id.isEmpty()) {
        Lookup.Found(emptyList())
    } else {
        rememberLookup(key = tree, viewer = leafarium.myAccount.email) { find(it) }
    }

private fun LazyListScope.entriesIn(
    section: TreeSection,
    lookup: Lookup<List<LeafEntry>>,
    leafarium: Leafarium,
    navigator: Navigator,
) {
    when (lookup) {
        Lookup.InProgress -> {}

        Lookup.Missing, Lookup.Failed -> {
            item { EmptyState("${section.title} could not be loaded. Try again later.") }
        }

        is Lookup.Found -> {
            if (lookup.value.isEmpty()) {
                item { EmptyState("No ${section.title.lowercase()} here yet.") }
            }
            items(lookup.value, key = { it.leaf.id }) { entry ->
                LeafItem(entry = entry, leafarium = leafarium, navigator = navigator)
            }
        }
    }
}

@Composable
private fun rememberFollowCounts(
    tree: Tree,
    leafarium: Leafarium,
): FollowCounts? {
    var followCounts by remember(tree.id) { mutableStateOf<FollowCounts?>(null) }
    LaunchedEffect(tree.id, leafarium.myFollows.followedTrees) {
        if (tree.id.isNotEmpty()) {
            leafarium.trees.followCountsOf(tree)?.let { followCounts = it }
        }
    }
    return followCounts
}

@Composable
private fun TreeSectionTabs(
    selected: TreeSection,
    onSelect: (TreeSection) -> Unit,
) {
    PrimaryTabRow(selectedTabIndex = selected.ordinal, containerColor = LeafariumColors.Surface, contentColor = LeafariumColors.Ink) {
        TreeSection.entries.forEach { section ->
            Tab(
                selected = selected == section,
                onClick = { onSelect(section) },
                text = { Text(section.title, fontWeight = if (selected == section) FontWeight.Bold else FontWeight.Medium) },
                unselectedContentColor = LeafariumColors.Muted,
            )
        }
    }
}

@Composable
private fun TreeProfile(
    tree: Tree,
    followCounts: FollowCounts?,
    navigator: Navigator,
    action: @Composable () -> Unit,
) {
    Column {
        Box(Modifier.fillMaxWidth().height(160.dp).background(LeafariumColors.Banner)) {
            Avatar(
                tree = tree,
                size = 104.dp,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp)
                        .offset(y = 52.dp)
                        .border(4.dp, LeafariumColors.Surface, CircleShape),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            action()
        }
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TreeIdentity(tree = tree, followCounts = followCounts, navigator = navigator)
        }
    }
}

@Composable
private fun TreeIdentity(
    tree: Tree,
    followCounts: FollowCounts?,
    navigator: Navigator,
) {
    Column {
        Text(tree.name, style = MaterialTheme.typography.headlineSmall)
        if (tree.handle.isNotEmpty()) {
            Text("@${tree.handle}", style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
        }
    }
    if (tree.bio.isNotBlank()) {
        LeafBody(tree.bio)
    }
    if (tree.plantedIn.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.Yard, contentDescription = null, tint = LeafariumColors.Muted)
            Text("Planted in ${tree.plantedIn}", style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
        }
    }
    if (followCounts != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            TreeCount(count = followCounts.following, label = "Following", onClick = { navigator.openFollowing(tree) })
            TreeCount(count = followCounts.followers, label = "Followers", onClick = { navigator.openFollowers(tree) })
        }
    }
}

@Composable
private fun TreeCount(
    count: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.clickable(onClickLabel = "Open $label", role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(count.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
    }
}
