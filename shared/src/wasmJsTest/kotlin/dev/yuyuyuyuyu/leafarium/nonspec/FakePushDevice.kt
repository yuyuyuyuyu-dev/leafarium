package dev.yuyuyuyuyu.leafarium.nonspec

import dev.yuyuyuyuyu.leafarium.data.PushDevice
import dev.yuyuyuyuyu.leafarium.data.PushSubscription
import kotlinx.coroutines.CompletableDeferred

class FakePushDevice : PushDevice {
    override var supportsPush = true
    override var blocksNotifications = false
        private set
    var answerToQuestion = AnswerToQuestion.Allow
    var subscribingFinished = CompletableDeferred(Unit)
    var subscription: PushSubscription? = null
        private set
    private var subscribedTimes = 0

    override suspend fun askToAllowNotifications(): Boolean {
        blocksNotifications = answerToQuestion == AnswerToQuestion.Block
        return answerToQuestion == AnswerToQuestion.Allow
    }

    override suspend fun currentSubscription(): PushSubscription? = subscription

    override suspend fun subscribe(): PushSubscription {
        subscribingFinished.await()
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

    enum class AnswerToQuestion {
        Allow,
        Block,
        Dismiss,
    }
}
