package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.PushNotificationSettings
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors

@Composable
fun SettingsScreen(
    leafarium: Leafarium,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val myPushNotifications = leafarium.myPushNotifications
    Column(modifier.verticalScroll(rememberScrollState())) {
        if (!compact) {
            ScreenHeader(title = "Settings")
        }
        if (leafarium.myAccount.email == null) {
            EmptyState("Sign in to choose your notifications.")
        } else {
            PushNotificationSection(
                settings = myPushNotifications.settings,
                onChange = { myPushNotifications.change(to = it) },
                rowPadding = if (compact) 16.dp else 20.dp,
                modifier = Modifier.padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 20.dp),
            )
        }
    }
}

@Composable
private fun PushNotificationSection(
    settings: PushNotificationSettings,
    onChange: (PushNotificationSettings) -> Unit,
    rowPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AllPushNotificationsSwitch(
            checked = settings.enabled,
            onCheckedChange = { onChange(settings.copy(enabled = it)) },
            horizontalPadding = rowPadding,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Notify me about",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = LeafariumColors.Muted,
                modifier = Modifier.padding(start = rowPadding, end = rowPadding, bottom = 4.dp).semantics { heading() },
            )
            NotificationSwitch(
                label = "Replies",
                checked = settings.replies,
                onCheckedChange = { onChange(settings.copy(replies = it)) },
                enabled = settings.enabled,
                horizontalPadding = rowPadding,
            )
            NotificationSwitch(
                label = "Likes and shares",
                checked = settings.likesAndShares,
                onCheckedChange = { onChange(settings.copy(likesAndShares = it)) },
                enabled = settings.enabled,
                horizontalPadding = rowPadding,
            )
            NotificationSwitch(
                label = "New followers",
                checked = settings.newFollowers,
                onCheckedChange = { onChange(settings.copy(newFollowers = it)) },
                enabled = settings.enabled,
                horizontalPadding = rowPadding,
            )
            NotificationSwitch(
                label = "New Leaves from Trees you follow",
                checked = settings.newLeavesFromFollowedTrees,
                onCheckedChange = { onChange(settings.copy(newLeavesFromFollowedTrees = it)) },
                enabled = settings.enabled,
                horizontalPadding = rowPadding,
            )
        }
    }
}

@Composable
private fun AllPushNotificationsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    horizontalPadding: Dp,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) LeafariumColors.PrimarySoft else LeafariumColors.Chip)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .heightIn(min = 72.dp)
                .padding(horizontal = horizontalPadding, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Push notifications",
            style = MaterialTheme.typography.titleMedium,
            color = if (checked) LeafariumColors.PrimaryDeep else LeafariumColors.Ink,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null, colors = settingSwitchColors())
    }
}

@Composable
private fun NotificationSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean,
    horizontalPadding: Dp,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                .heightIn(min = 56.dp)
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (enabled) LeafariumColors.Ink else LeafariumColors.Muted,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null, enabled = enabled, colors = settingSwitchColors())
    }
}

@Composable
private fun settingSwitchColors(): SwitchColors =
    SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = LeafariumColors.Primary,
        uncheckedThumbColor = LeafariumColors.Muted,
        uncheckedTrackColor = LeafariumColors.Surface,
        uncheckedBorderColor = LeafariumColors.Muted,
        disabledCheckedThumbColor = LeafariumColors.Surface,
        disabledCheckedTrackColor = LeafariumColors.Outline,
        disabledUncheckedThumbColor = LeafariumColors.Outline,
        disabledUncheckedTrackColor = LeafariumColors.Surface,
        disabledUncheckedBorderColor = LeafariumColors.Outline,
    )
