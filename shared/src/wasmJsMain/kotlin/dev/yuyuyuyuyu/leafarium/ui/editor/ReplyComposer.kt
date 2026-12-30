package dev.yuyuyuyuyu.leafarium.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yuyuyuyuyu.leafarium.data.Leaf
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.tree.Avatar

@Composable
fun ReplyComposer(
    leaf: Leaf,
    me: Tree,
    draft: ReplyDraft,
    focusRequester: FocusRequester,
    onPost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(me, size = 40.dp)
            Column(Modifier.weight(1f)) {
                val replyingTo = if (leaf.tree.handle.isEmpty()) leaf.tree.name else "@${leaf.tree.handle}"
                Text("Replying to $replyingTo", style = MaterialTheme.typography.bodySmall, color = LeafariumColors.Muted)
                LeafTextField(
                    value = draft.text,
                    onValueChange = { draft.text = it },
                    onPost = onPost,
                    placeholder = "Grow a reply",
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                    modifier = Modifier.focusRequester(focusRequester),
                )
                if (draft.failed) {
                    Text(
                        text = "Your reply could not be posted. Try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Button(onClick = onPost, enabled = draft.canPost) {
                Text("Reply")
            }
        }
        HorizontalDivider(color = LeafariumColors.Line)
    }
}

@Composable
fun SignInToReply(
    me: Tree,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(me, size = 40.dp)
            OutlinedButton(onClick = onSignIn) {
                Text("Sign in to reply", color = LeafariumColors.Ink)
            }
        }
        HorizontalDivider(color = LeafariumColors.Line)
    }
}
