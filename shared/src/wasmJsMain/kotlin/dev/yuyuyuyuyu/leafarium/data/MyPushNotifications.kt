package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MyPushNotifications {
    var settings by mutableStateOf(PushNotificationSettings())
        private set

    fun change(to: PushNotificationSettings) {
        settings = to
    }

    fun reset() {
        settings = PushNotificationSettings()
    }
}

data class PushNotificationSettings(
    val enabled: Boolean = false,
    val replies: Boolean = true,
    val likesAndShares: Boolean = true,
    val newFollowers: Boolean = true,
    val newLeavesFromFollowedTrees: Boolean = true,
)
