package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.data.Leaf
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.Lookup
import dev.yuyuyuyuyu.leafarium.data.MyFollows
import dev.yuyuyuyuyu.leafarium.data.MyLikes
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.editor.LeafTextField
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafActions
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafBody
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import dev.yuyuyuyuyu.leafarium.ui.tree.Avatar
import dev.yuyuyuyuyu.leafarium.ui.tree.FollowButton

@Composable
fun LeafScreen(
    leafId: String,
    leafarium: Leafarium,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val me = leafarium.myLeaves.tree
    val myLeaf = leafarium.myLeaves.leaves.firstOrNull { it.id == leafId }
    val lookup =
        if (myLeaf != null) {
            Lookup.Found(myLeaf)
        } else {
            rememberLookup(key = leafId, viewer = leafarium.myAccount.email) { leafarium.trees.leaf(id = it) }
        }
    LazyColumn(modifier) {
        item { ScreenHeader(title = "Leaf", onBack = navigator.back) }
        when (lookup) {
            Lookup.InProgress -> {}

            Lookup.Missing -> {
                item { EmptyState("This Leaf has fallen.") }
            }

            Lookup.Failed -> {
                item { EmptyState("This Leaf could not be loaded. Try again later.") }
            }

            is Lookup.Found -> {
                item {
                    LeafDetail(
                        leaf = lookup.value,
                        me = me,
                        myFollows = leafarium.myFollows,
                        myLikes = leafarium.myLikes,
                        navigator = navigator,
                    )
                }
                item { ReplyComposer(leaf = lookup.value, me = me) }
            }
        }
    }
}

@Composable
private fun LeafDetail(
    leaf: Leaf,
    me: Tree,
    myFollows: MyFollows,
    myLikes: MyLikes,
    navigator: Navigator,
) {
    Column(
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(
                tree = leaf.tree,
                size = 48.dp,
                modifier = Modifier.clip(CircleShape).clickable { navigator.openTree(leaf.tree.handle) },
            )
            Column(Modifier.weight(1f).clickable { navigator.openTree(leaf.tree.handle) }) {
                Text(leaf.tree.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                if (leaf.tree.handle.isNotEmpty()) {
                    Text("@${leaf.tree.handle}", style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
                }
            }
            if (leaf.tree != me) {
                FollowButton(tree = leaf.tree, myFollows = myFollows, navigator = navigator)
            }
        }
        LeafBody(leaf.body, textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 29.sp))
        Text(leaf.grownAtLabel, style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
        HorizontalDivider(color = LeafariumColors.Line)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LeafStat(leaf.shareCount, "Shares")
            LeafStat(myLikes.likeCountOf(leaf), "Likes")
        }
        HorizontalDivider(color = LeafariumColors.Line)
        LeafActions(leaf = leaf, myLikes = myLikes, navigator = navigator, onReply = {})
    }
    HorizontalDivider(color = LeafariumColors.Line, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun LeafStat(
    count: Int,
    label: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(count.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
    }
}

@Composable
private fun ReplyComposer(
    leaf: Leaf,
    me: Tree,
) {
    var draft by remember(leaf.id) { mutableStateOf(TextFieldValue()) }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(me, size = 40.dp)
            Column(Modifier.weight(1f)) {
                val replyingTo = if (leaf.tree.handle.isEmpty()) leaf.tree.name else "@${leaf.tree.handle}"
                Text("Replying to $replyingTo", style = MaterialTheme.typography.bodySmall, color = LeafariumColors.Muted)
                LeafTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = "Grow a reply",
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                )
            }
            Button(onClick = { draft = TextFieldValue() }, enabled = draft.text.isNotBlank()) {
                Text("Reply")
            }
        }
        HorizontalDivider(color = LeafariumColors.Line)
    }
}
