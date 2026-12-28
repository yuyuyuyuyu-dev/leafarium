package dev.yuyuyuyuyu.leafarium.ui.tree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.MyFollows
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import kotlinx.coroutines.launch

@Composable
fun FollowButton(
    tree: Tree,
    myFollows: MyFollows,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val following = myFollows.isFollowing(tree) ?: return
    val scope = rememberCoroutineScope()
    var changing by remember(tree.id) { mutableStateOf(false) }
    var failed by remember(tree.id) { mutableStateOf(false) }
    Column(modifier, horizontalAlignment = Alignment.End) {
        FollowToggle(following = following, enabled = !changing) {
            if (myFollows.signedIn) {
                scope.launch {
                    changing = true
                    val changed = if (following) myFollows.unfollow(tree) else myFollows.follow(tree)
                    failed = !changed
                    changing = false
                }
            } else {
                navigator.signIn()
            }
        }
        if (failed) {
            Text(
                text = if (following) "Could not unfollow. Try again." else "Could not follow. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 120.dp),
            )
        }
    }
}

@Composable
private fun FollowToggle(
    following: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val padding = PaddingValues(horizontal = 16.dp)
    if (following) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.heightIn(min = 36.dp),
            contentPadding = padding,
            border = BorderStroke(1.dp, LeafariumColors.Outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LeafariumColors.Ink),
        ) {
            Text("Following")
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.heightIn(min = 36.dp),
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(containerColor = LeafariumColors.Ink, contentColor = LeafariumColors.Surface),
        ) {
            Text("Follow")
        }
    }
}
