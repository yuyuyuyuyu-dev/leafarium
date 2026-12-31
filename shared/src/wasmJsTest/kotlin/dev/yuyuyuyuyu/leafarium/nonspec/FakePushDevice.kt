package dev.yuyuyuyuyu.leafarium.nonspec

import dev.yuyuyuyuyu.leafarium.data.PushDevice
import dev.yuyuyuyuyu.leafarium.data.PushSubscription

class FakePushDevice : PushDevice {
    override var supportsPush = true
    override var blocksNotifications = false
        private set
    var allowsNotifications = true
    var subscription: PushSubscription? = null
        private set
    private var subscribedTimes = 0

    override suspend fun askToAllowNotifications(): Boolean {
        blocksNotifications = !allowsNotifications
        return allowsNotifications
    }

    override suspend fun currentSubscription(): PushSubscription? = subscription

    override suspend fun subscribe(): PushSubscription {
        subscribedTimes++
        val started =
            PushSubscription(
                endpoint = "https://push.test/$subscribedTimes",
                keys = PushSubscription.Keys(p256dh = "fake-key", auth = "fake-auth"),
            )
        subscription = started
        return started
    }

    override suspend fun unsubscribe() {
        subscription = null
    }
}
