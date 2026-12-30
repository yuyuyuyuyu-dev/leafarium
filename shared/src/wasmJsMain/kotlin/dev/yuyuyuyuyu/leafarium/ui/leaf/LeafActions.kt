package dev.yuyuyuyuyu.leafarium.ui.leaf

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.Leaf
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.MyLikes
import dev.yuyuyuyuyu.leafarium.data.MyShares
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import kotlinx.coroutines.launch

@Composable
fun LeafActions(
    leaf: Leaf,
    leafarium: Leafarium,
    navigator: Navigator,
    onReply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.offset(x = (-8).dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        LeafAction(
            icon = Icons.Rounded.ChatBubbleOutline,
            label = "Reply",
            count = leafarium.myReplies.replyCountOf(leaf),
            active = false,
            modifier = Modifier.clickable(onClick = onReply),
        )
        ShareAction(leaf = leaf, myShares = leafarium.myShares, navigator = navigator)
        LikeAction(leaf = leaf, myLikes = leafarium.myLikes, navigator = navigator)
    }
}

@Composable
private fun ShareAction(
    leaf: Leaf,
    myShares: MyShares,
    navigator: Navigator,
) {
    val shared = myShares.isShared(leaf)
    val scope = rememberCoroutineScope()
    var changing by remember(leaf.id) { mutableStateOf(false) }
    var failed by remember(leaf.id) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        LeafAction(
            icon = Icons.Rounded.Repeat,
            label = "Share to your Tree",
            count = myShares.shareCountOf(leaf),
            active = shared,
            modifier =
                Modifier.toggleable(value = shared, role = Role.Checkbox) { wanted ->
                    if (!myShares.signedIn) {
                        navigator.signIn()
                    } else if (!changing) {
                        changing = true
                        scope.launch {
                            val changed = if (wanted) myShares.share(leaf) else myShares.unshare(leaf)
                            failed = !changed
                            changing = false
                        }
                    }
                },
        )
        if (failed) {
            Text(
                text = if (shared) "Could not unshare. Try again." else "Could not share. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun LikeAction(
    leaf: Leaf,
    myLikes: MyLikes,
    navigator: Navigator,
) {
    val liked = myLikes.isLiked(leaf)
    val scope = rememberCoroutineScope()
    var changing by remember(leaf.id) { mutableStateOf(false) }
    var failed by remember(leaf.id) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        LeafAction(
            icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            label = "Like",
            count = myLikes.likeCountOf(leaf),
            active = liked,
            modifier =
                Modifier.toggleable(value = liked, role = Role.Checkbox) { wanted ->
                    if (!myLikes.signedIn) {
                        navigator.signIn()
                    } else if (!changing) {
                        changing = true
                        scope.launch {
                            val changed = if (wanted) myLikes.like(leaf) else myLikes.unlike(leaf)
                            failed = !changed
                            changing = false
                        }
                    }
                },
        )
        if (failed) {
            Text(
                text = if (liked) "Could not unlike. Try again." else "Could not like. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun LeafAction(
    icon: ImageVector,
    label: String,
    count: Int,
    active: Boolean,
    modifier: Modifier,
) {
    val color = if (active) LeafariumColors.Primary else LeafariumColors.Muted
    Row(
        modifier =
            Modifier
                .clip(CircleShape)
                .then(modifier)
                .heightIn(min = 36.dp)
                .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = color,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
