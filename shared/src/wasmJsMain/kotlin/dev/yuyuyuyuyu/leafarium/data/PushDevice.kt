package dev.yuyuyuyuyu.leafarium.data

import kotlinx.serialization.Serializable

interface PushDevice {
    val supportsPush: Boolean
    val blocksNotifications: Boolean

    suspend fun askToAllowNotifications(): Boolean

    suspend fun currentSubscription(): PushSubscription?

    suspend fun subscribe(): PushSubscription?

    suspend fun unsubscribe()
}

@Serializable
data class PushSubscription(
    val endpoint: String,
    val keys: Keys,
) {
    @Serializable
    data class Keys(
        val p256dh: String,
        val auth: String,
    )
}
