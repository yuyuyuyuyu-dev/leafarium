package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import kotlin.time.Clock

class MyLeaves(
    private val supabase: SupabaseClient,
    private val myAccount: MyAccount,
) {
    var leaves by mutableStateOf(emptyList<Leaf>())
        private set

    val tree: Tree
        get() = myAccount.me

    suspend fun load(): Boolean =
        reaching {
            val tree = signIn()
            leaves =
                supabase
                    .from("leaves")
                    .select(leafColumns) {
                        filter {
                            eq("tree_id", tree)
                            exact("replied_leaf_id", null)
                            keepViewerReactionsOf(viewerId = tree)
                        }
                        order("grown_at", Order.DESCENDING)
                    }.decodeList<LeafRow>()
                    .map { it.toLeaf(now = Clock.System.now(), tree = myAccount.me) }
        }

    suspend fun post(body: String): Boolean =
        reaching {
            signIn()
            val grown =
                supabase
                    .from("leaves")
                    .insert(NewLeaf(body)) { select() }
                    .decodeSingle<LeafRow>()
            leaves = listOf(grown.toLeaf(now = Clock.System.now(), tree = myAccount.me)) + leaves
        }

    private suspend fun signIn(): String {
        supabase.auth.awaitInitialization()
        myAccount.awaitLinkFollowed()
        if (supabase.auth.currentSessionOrNull() == null) {
            supabase.auth.signInAnonymously()
        }
        return checkNotNull(supabase.auth.currentUserOrNull()).id
    }
}

@Serializable
private data class NewLeaf(
    val body: String,
)
