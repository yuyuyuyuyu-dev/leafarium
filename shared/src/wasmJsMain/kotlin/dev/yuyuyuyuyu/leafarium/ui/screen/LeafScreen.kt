package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.data.Leaf
import dev.yuyuyuyuyu.leafarium.data.LeafEntry
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.Lookup
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.editor.ReplyComposer
import dev.yuyuyuyuyu.leafarium.ui.editor.ReplyDraft
import dev.yuyuyuyuyu.leafarium.ui.editor.SignInToReply
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafActions
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafBody
import dev.yuyuyuyuyu.leafarium.ui.leaf.LeafItem
import dev.yuyuyuyuyu.leafarium.ui.leaf.RepliedLeafLine
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import dev.yuyuyuyuyu.leafarium.ui.tree.Avatar
import dev.yuyuyuyuyu.leafarium.ui.tree.FollowButton
import kotlinx.coroutines.launch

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
    val replies = rememberLookup(key = leafId, viewer = leafarium.myAccount.email) { leafarium.trees.repliesTo(leafId = it) }
    val draft = remember(leafId, leafarium.myAccount.email) { ReplyDraft() }
    val composerFocus = remember(leafId) { FocusRequester() }
    val listState = remember(leafId) { LazyListState() }
    val scope = rememberCoroutineScope()
    LazyColumn(modifier, listState) {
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
                        leafarium = leafarium,
                        navigator = navigator,
                        onReply = {
                            if (leafarium.myReplies.signedIn) {
                                scope.launch { listState.focusReplyComposer(composerFocus) }
                            } else {
                                navigator.signIn()
                            }
                        },
                    )
                }
                item(key = REPLY_COMPOSER_KEY) {
                    ReplyArea(
                        leaf = lookup.value,
                        me = me,
                        draft = draft,
                        composerFocus = composerFocus,
                        leafarium = leafarium,
                        navigator = navigator,
                        onPost = {
                            scope.launch { draft.post { body -> leafarium.myReplies.reply(to = lookup.value, body = body) } }
                        },
                    )
                }
                repliesTo(leaf = lookup.value, loadedReplies = replies, leafarium = leafarium, navigator = navigator)
            }
        }
    }
}

private const val REPLY_COMPOSER_KEY = "reply-composer"
private const val REPLY_COMPOSER_INDEX = 2

private suspend fun LazyListState.focusReplyComposer(composerFocus: FocusRequester) {
    if (layoutInfo.visibleItemsInfo.none { it.key == REPLY_COMPOSER_KEY }) {
        animateScrollToItem(REPLY_COMPOSER_INDEX)
    }
    composerFocus.requestFocus()
}

@Composable
private fun ReplyArea(
    leaf: Leaf,
    me: Tree,
    draft: ReplyDraft,
    composerFocus: FocusRequester,
    leafarium: Leafarium,
    navigator: Navigator,
    onPost: () -> Unit,
) {
    if (leafarium.myReplies.signedIn) {
        ReplyComposer(leaf = leaf, me = me, draft = draft, focusRequester = composerFocus, onPost = onPost)
    } else {
        SignInToReply(me = me, onSignIn = navigator.signIn)
    }
}

private fun LazyListScope.repliesTo(
    leaf: Leaf,
    loadedReplies: Lookup<List<Leaf>>,
    leafarium: Leafarium,
    navigator: Navigator,
) {
    val loaded = (loadedReplies as? Lookup.Found)?.value.orEmpty()
    val shown = (leafarium.myReplies.grownSinceOpenedTo(leaf) + loaded).distinctBy { it.id }
    items(shown, key = { it.id }) { reply ->
        LeafItem(entry = LeafEntry(leaf = reply), leafarium = leafarium, navigator = navigator, belowRepliedLeaf = true)
    }
    if (loadedReplies == Lookup.Failed) {
        item { EmptyState("Replies could not be loaded. Try again later.") }
    }
}

@Composable
private fun LeafDetail(
    leaf: Leaf,
    me: Tree,
    leafarium: Leafarium,
    navigator: Navigator,
    onReply: () -> Unit,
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
                FollowButton(tree = leaf.tree, myFollows = leafarium.myFollows, navigator = navigator)
            }
        }
        leaf.repliedLeaf?.let { RepliedLeafLine(repliedLeaf = it, navigator = navigator) }
        LeafBody(leaf.body, textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 29.sp))
        Text(leaf.grownAtLabel, style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
        HorizontalDivider(color = LeafariumColors.Line)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LeafStat(leafarium.myShares.shareCountOf(leaf), "Shares")
            LeafStat(leafarium.myLikes.likeCountOf(leaf), "Likes")
        }
        HorizontalDivider(color = LeafariumColors.Line)
        LeafActions(leaf = leaf, leafarium = leafarium, navigator = navigator, onReply = onReply)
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
