package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class MyPushNotifications(
    private val supabase: SupabaseClient,
    private val myAccount: MyAccount,
    private val device: PushDevice,
) {
    var enabled by mutableStateOf(false)
        private set

    var changing by mutableStateOf(false)
        private set

    var topics by mutableStateOf(PushTopics())
        private set

    var problem by mutableStateOf<PushNotificationProblem?>(null)
        private set

    private var savedTopics = PushTopics()
    private val savingTopics = Mutex()

    suspend fun load() {
        enabled = false
        show(saved = PushTopics())
        problem = problemOfDevice()
        supabase.auth.awaitInitialization()
        myAccount.awaitLinkFollowed()
        when (val status = supabase.auth.sessionStatus.value) {
            is SessionStatus.Authenticated -> {
                if (status.session.user?.isAnonymous == true) {
                    device.unsubscribe()
                } else {
                    loadChoices()
                }
            }

            is SessionStatus.NotAuthenticated -> {
                device.unsubscribe()
            }

            else -> {}
        }
    }

    suspend fun turnOn() {
        change {
            enabled = true
            problem = null
            val allowed = device.askToAllowNotifications()
            enabled = allowed && subscribe()
            problem =
                when {
                    enabled -> null
                    allowed -> PushNotificationProblem.NotChanged
                    device.blocksNotifications -> PushNotificationProblem.Blocked
                    else -> null
                }
        }
    }

    suspend fun turnOff() {
        change {
            enabled = false
            problem = null
            val subscription = device.currentSubscription()
            device.unsubscribe()
            if (subscription != null) {
                reaching {
                    supabase.from("push_subscriptions").delete { filter { eq("endpoint", subscription.endpoint) } }
                }
            }
        }
    }

    suspend fun choose(chosen: PushTopics) {
        topics = chosen
        withContext(NonCancellable) {
            savingTopics.withLock {
                val saving = topics
                val saved = reaching { supabase.from("push_topics").upsert(saving) { onConflict = "tree_id" } }
                if (saved) {
                    savedTopics = saving
                    problem = null
                } else {
                    topics = savedTopics
                    problem = PushNotificationProblem.NotChanged
                }
            }
        }
    }

    private suspend fun loadChoices() {
        reaching {
            show(saved = supabase.from("push_topics").select().decodeSingleOrNull<PushTopics>() ?: PushTopics())
            val subscription = device.currentSubscription()
            if (subscription != null) {
                val endpointsOfMine =
                    supabase
                        .from("push_subscriptions")
                        .select(Columns.list("endpoint"))
                        .decodeList<EndpointRow>()
                        .map { it.endpoint }
                if (subscription.endpoint in endpointsOfMine) {
                    enabled = true
                } else {
                    device.unsubscribe()
                }
            }
        }
    }

    private fun show(saved: PushTopics) {
        savedTopics = saved
        topics = saved
    }

    private suspend fun change(block: suspend () -> Unit) {
        if (changing) return
        changing = true
        withContext(NonCancellable) { block() }
        changing = false
    }

    private suspend fun subscribe(): Boolean {
        val subscription = device.subscribe() ?: return false
        val saved =
            reaching {
                supabase.from("push_subscriptions").insert(
                    NewPushSubscription(
                        endpoint = subscription.endpoint,
                        p256dh = subscription.keys.p256dh,
                        auth = subscription.keys.auth,
                    ),
                )
            }
        if (!saved) {
            device.unsubscribe()
        }
        return saved
    }

    private fun problemOfDevice(): PushNotificationProblem? =
        when {
            !device.supportsPush -> PushNotificationProblem.Unsupported
            device.blocksNotifications -> PushNotificationProblem.Blocked
            else -> null
        }
}

@Serializable
data class PushTopics(
    val replies: Boolean = true,
    @SerialName("likes_and_shares") val likesAndShares: Boolean = true,
    @SerialName("new_followers") val newFollowers: Boolean = true,
    @SerialName("new_leaves_from_followed_trees") val newLeavesFromFollowedTrees: Boolean = true,
)

enum class PushNotificationProblem {
    Unsupported,
    Blocked,
    NotChanged,
}

@Serializable
private data class EndpointRow(
    val endpoint: String,
)

@Serializable
private data class NewPushSubscription(
    val endpoint: String,
    val p256dh: String,
    val auth: String,
)
