package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock

class MyReplies(
    private val supabase: SupabaseClient,
    private val myAccount: MyAccount,
) {
    val signedIn: Boolean
        get() = myAccount.email != null

    private var grownSinceOpened by mutableStateOf(emptyList<Leaf>())

    fun grownSinceOpenedTo(leaf: Leaf): List<Leaf> {
        val me = myAccount.profile ?: return emptyList()
        return grownSinceOpened
            .filter { it.repliedLeaf?.id == leaf.id && it.tree.id == me.id }
            .map { it.copy(tree = me) }
    }

    fun replyCountOf(leaf: Leaf): Int = leaf.replyCount + grownSinceOpenedTo(leaf).count { it.id !in leaf.idsOfViewerReplies }

    suspend fun reply(
        to: Leaf,
        body: String,
    ): Boolean {
        val me = myAccount.profile ?: return false
        return withContext(NonCancellable) {
            reaching {
                val grown =
                    supabase
                        .from("leaves")
                        .insert(NewReply(body = body, repliedLeafId = to.id)) { select() }
                        .decodeSingle<LeafRow>()
                        .toLeaf(now = Clock.System.now(), tree = me)
                        .copy(repliedLeaf = RepliedLeaf(id = to.id, tree = to.tree))
                grownSinceOpened = listOf(grown) + grownSinceOpened
            }
        }
    }
}

@Serializable
private data class NewReply(
    val body: String,
    @SerialName("replied_leaf_id") val repliedLeafId: String,
)
