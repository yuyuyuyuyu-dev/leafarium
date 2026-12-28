package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock

class MyShares(
    private val supabase: SupabaseClient,
    private val myAccount: MyAccount,
    private val allSharedLeaves: SharedLeaves,
) {
    var sharedLeaves by mutableStateOf(emptyList<LeafEntry>())
        private set

    val signedIn: Boolean
        get() = myAccount.email != null

    private val sharedSinceLoaded = mutableStateMapOf<LeafSharedByAccount, Boolean>()

    suspend fun load() {
        sharedLeaves = emptyList()
        val me = myAccount.profile ?: return
        reaching { sharedLeaves = allSharedLeaves.sharedBy(tree = me) }
    }

    fun isShared(leaf: Leaf): Boolean = sharedSinceLoaded[leaf.sharedByMe()] ?: leaf.shared

    fun shareCountOf(leaf: Leaf): Int {
        val sharesOfOthers = if (leaf.shared) leaf.shareCount - 1 else leaf.shareCount
        return if (isShared(leaf)) sharesOfOthers + 1 else sharesOfOthers
    }

    suspend fun share(leaf: Leaf): Boolean =
        withContext(NonCancellable) {
            val me = myAccount.profile
            val sharedByMe = leaf.sharedByMe()
            val saved =
                reaching {
                    supabase.from("shares").upsert(NewShare(leafId = leaf.id)) {
                        onConflict = "tree_id,leaf_id"
                        ignoreDuplicates = true
                    }
                }
            if (saved) {
                sharedSinceLoaded[sharedByMe] = true
                if (me != null && me == myAccount.profile) {
                    val shared = LeafEntry(leaf = leaf, share = Share(sharedBy = me, sharedAt = Clock.System.now()))
                    sharedLeaves = listOf(shared) + sharedLeaves.filter { it.leaf.id != leaf.id }
                }
            }
            saved
        }

    suspend fun unshare(leaf: Leaf): Boolean =
        withContext(NonCancellable) {
            val sharedByMe = leaf.sharedByMe()
            val saved =
                reaching {
                    val myId = checkNotNull(supabase.auth.currentUserOrNull()).id
                    supabase.from("shares").delete {
                        filter {
                            eq("tree_id", myId)
                            eq("leaf_id", leaf.id)
                        }
                    }
                }
            if (saved) {
                sharedSinceLoaded[sharedByMe] = false
                if (sharedByMe.email == myAccount.email) {
                    sharedLeaves = sharedLeaves.filter { it.leaf.id != leaf.id }
                }
            }
            saved
        }

    private fun Leaf.sharedByMe(): LeafSharedByAccount = LeafSharedByAccount(leafId = id, email = myAccount.email)
}

private data class LeafSharedByAccount(
    val leafId: String,
    val email: String?,
)

@Serializable
private data class NewShare(
    @SerialName("leaf_id") val leafId: String,
)
