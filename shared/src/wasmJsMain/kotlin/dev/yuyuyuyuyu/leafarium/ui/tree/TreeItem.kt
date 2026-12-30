package dev.yuyuyuyuyu.leafarium.ui.tree

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator

@Composable
fun TreeItem(
    tree: Tree,
    leafarium: Leafarium,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "Open ${tree.name}'s Tree", role = Role.Button) { navigator.openTree(tree.handle) }
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(tree = tree)
            Column(Modifier.weight(1f)) {
                Text(tree.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text("@${tree.handle}", style = MaterialTheme.typography.bodyMedium, color = LeafariumColors.Muted)
            }
            if (tree.id != leafarium.myAccount.me.id) {
                FollowButton(tree = tree, myFollows = leafarium.myFollows, navigator = navigator)
            }
        }
        HorizontalDivider(color = LeafariumColors.Line)
    }
}
