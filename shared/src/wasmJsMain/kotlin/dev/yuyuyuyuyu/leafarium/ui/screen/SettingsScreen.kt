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
import androidx.compose.runtime.rememberCoroutineScope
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
import dev.yuyuyuyuyu.leafarium.data.MyPushNotifications
import dev.yuyuyuyuyu.leafarium.data.PushNotificationProblem
import dev.yuyuyuyuyu.leafarium.data.PushTopics
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    leafarium: Leafarium,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        if (!compact) {
            ScreenHeader(title = "Settings")
        }
        if (leafarium.myAccount.email == null) {
            EmptyState("Sign in to choose your notifications.")
        } else {
            PushNotificationSection(
                myPushNotifications = leafarium.myPushNotifications,
                rowPadding = if (compact) 16.dp else 20.dp,
                modifier = Modifier.padding(horizontal = if (compact) 16.dp else 24.dp, vertical = 20.dp),
            )
        }
    }
}

@Composable
private fun PushNotificationSection(
    myPushNotifications: MyPushNotifications,
    rowPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val problem = myPushNotifications.problem
    val scope = rememberCoroutineScope()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AllPushNotificationsSwitch(
                checked = myPushNotifications.enabled,
                onCheckedChange = { wanted ->
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        if (wanted) myPushNotifications.turnOn() else myPushNotifications.turnOff()
                    }
                },
                supported = problem != PushNotificationProblem.Unsupported,
                changing = myPushNotifications.changing,
                horizontalPadding = rowPadding,
            )
            if (problem != null) {
                Text(
                    text = problem.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (problem == PushNotificationProblem.NotChanged) MaterialTheme.colorScheme.error else LeafariumColors.Muted,
                    modifier = Modifier.padding(horizontal = rowPadding),
                )
            }
        }
        TopicSwitches(
            topics = myPushNotifications.topics,
            onChoose = { chosen -> scope.launch { myPushNotifications.choose(chosen) } },
            enabled = myPushNotifications.enabled,
            rowPadding = rowPadding,
        )
    }
}

@Composable
private fun TopicSwitches(
    topics: PushTopics,
    onChoose: (PushTopics) -> Unit,
    enabled: Boolean,
    rowPadding: Dp,
) {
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
            checked = topics.replies,
            onCheckedChange = { onChoose(topics.copy(replies = it)) },
            enabled = enabled,
            horizontalPadding = rowPadding,
        )
        NotificationSwitch(
            label = "Likes and shares",
            checked = topics.likesAndShares,
            onCheckedChange = { onChoose(topics.copy(likesAndShares = it)) },
            enabled = enabled,
            horizontalPadding = rowPadding,
        )
        NotificationSwitch(
            label = "New followers",
            checked = topics.newFollowers,
            onCheckedChange = { onChoose(topics.copy(newFollowers = it)) },
            enabled = enabled,
            horizontalPadding = rowPadding,
        )
        NotificationSwitch(
            label = "New Leaves from Trees you follow",
            checked = topics.newLeavesFromFollowedTrees,
            onCheckedChange = { onChoose(topics.copy(newLeavesFromFollowedTrees = it)) },
            enabled = enabled,
            horizontalPadding = rowPadding,
        )
    }
}

private val PushNotificationProblem.explanation: String
    get() =
        when (this) {
            PushNotificationProblem.Unsupported -> {
                "This browser cannot receive push notifications. On iPhone and iPad, add Leafarium to the Home Screen first."
            }

            PushNotificationProblem.Blocked -> {
                "Your browser blocks notifications from Leafarium. Allow them in the browser's settings for this site."
            }

            PushNotificationProblem.NotChanged -> {
                "Could not change your notifications. Try again."
            }
        }

@Composable
private fun AllPushNotificationsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supported: Boolean,
    changing: Boolean,
    horizontalPadding: Dp,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) LeafariumColors.PrimarySoft else LeafariumColors.Chip)
                .toggleable(value = checked, enabled = supported && !changing, role = Role.Switch, onValueChange = onCheckedChange)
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
        Switch(checked = checked, onCheckedChange = null, enabled = supported, colors = settingSwitchColors())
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
