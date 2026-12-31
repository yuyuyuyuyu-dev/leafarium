@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.yuyuyuyuyu.leafarium.data

import kotlinx.coroutines.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlin.js.Promise
import kotlin.time.Duration.Companion.seconds

class BrowserPushDevice(
    private val publicKey: String,
) : PushDevice {
    override val supportsPush: Boolean
        get() = browserSupportsPush()

    override val blocksNotifications: Boolean
        get() = supportsPush && notificationPermission() == "denied"

    override suspend fun askToAllowNotifications(): Boolean = requestNotificationPermission().await<JsString>().toString() == "granted"

    override suspend fun currentSubscription(): PushSubscription? =
        if (supportsPush) subscriptionIn(currentSubscriptionJson().await()) else null

    override suspend fun subscribe(): PushSubscription? =
        withTimeoutOrNull(subscribingTimeout) { subscriptionIn(newSubscriptionJson(publicKey = publicKey).await()) }

    override suspend fun unsubscribe() {
        if (supportsPush) {
            endSubscription().await<JsAny?>()
        }
    }
}

private val subscribingTimeout = 20.seconds

private val json = Json { ignoreUnknownKeys = true }

private fun subscriptionIn(subscriptionJson: JsString?): PushSubscription? =
    subscriptionJson?.let { json.decodeFromString<PushSubscription>(it.toString()) }

private fun browserSupportsPush(): Boolean = js("'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window")

private fun notificationPermission(): String = js("Notification.permission")

private fun requestNotificationPermission(): Promise<JsString> = js("Notification.requestPermission()")

private fun currentSubscriptionJson(): Promise<JsString?> =
    js(
        """
        navigator.serviceWorker.getRegistration()
            .then((registration) => registration ? registration.pushManager.getSubscription() : null)
            .then((subscription) => subscription ? JSON.stringify(subscription) : null)
            .catch(() => null)
        """,
    )

@Suppress("UnusedParameter")
private fun newSubscriptionJson(publicKey: String): Promise<JsString?> =
    js(
        """
        navigator.serviceWorker.ready
            .then(({ pushManager }) =>
                pushManager.getSubscription()
                    .then((oldSubscription) => oldSubscription ? oldSubscription.unsubscribe() : null)
                    .then(() => pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: publicKey })))
            .then((subscription) => JSON.stringify(subscription))
            .catch(() => null)
        """,
    )

private fun endSubscription(): Promise<JsAny?> =
    js(
        """
        navigator.serviceWorker.getRegistration()
            .then((registration) => registration ? registration.pushManager.getSubscription() : null)
            .then((subscription) => subscription ? subscription.unsubscribe() : null)
            .catch(() => null)
        """,
    )
