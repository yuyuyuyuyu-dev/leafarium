package dev.yuyuyuyuyu.leafarium.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.tree.Avatar
import kotlinx.coroutines.launch

@Composable
fun AccountMenu(
    navigator: Navigator,
    myAccount: MyAccount,
    modifier: Modifier = Modifier,
) {
    var opened by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (myAccount.email == null) return
    Box(modifier) {
        IconButton(onClick = { opened = true }, modifier = Modifier.semantics { contentDescription = "Account" }) {
            Avatar(tree = myAccount.me, size = 32.dp, modifier = Modifier.clearAndSetSemantics {})
        }
        DropdownMenu(
            expanded = opened,
            onDismissRequest = { opened = false },
            modifier = Modifier.widthIn(min = 200.dp),
            shape = RoundedCornerShape(16.dp),
            containerColor = LeafariumColors.Surface,
            border = BorderStroke(1.dp, LeafariumColors.Line),
        ) {
            AccountMenuItem(label = Destination.Settings.label, icon = Destination.Settings.icon) {
                opened = false
                navigator.open(Destination.Settings)
            }
            AccountMenuItem(label = "Sign out", icon = Icons.AutoMirrored.Rounded.Logout) {
                opened = false
                scope.launch { myAccount.signOut() }
            }
        }
    }
}

@Composable
private fun AccountMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = LeafariumColors.Subtle) },
        onClick = onClick,
    )
}
