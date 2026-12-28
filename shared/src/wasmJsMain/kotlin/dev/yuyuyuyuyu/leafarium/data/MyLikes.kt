package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.mutableStateMapOf
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class MyLikes(
    private val supabase: SupabaseClient,
    private val myAccount: MyAccount,
) {
    val signedIn: Boolean
        get() = myAccount.email != null

    private val likedSinceLoaded = mutableStateMapOf<LeafSeenByAccount, Boolean>()

    fun isLiked(leaf: Leaf): Boolean = likedSinceLoaded[leaf.seenByMe()] ?: leaf.liked

    fun likeCountOf(leaf: Leaf): Int {
        val likesOfOthers = if (leaf.liked) leaf.likeCount - 1 else leaf.likeCount
        return if (isLiked(leaf)) likesOfOthers + 1 else likesOfOthers
    }

    suspend fun like(leaf: Leaf): Boolean =
        withContext(NonCancellable) {
            val seenByMe = leaf.seenByMe()
            val saved =
                reaching {
                    supabase.from("likes").upsert(NewLike(leafId = leaf.id)) {
                        onConflict = "tree_id,leaf_id"
                        ignoreDuplicates = true
                    }
                }
            if (saved) {
                likedSinceLoaded[seenByMe] = true
            }
            saved
        }

    suspend fun unlike(leaf: Leaf): Boolean =
        withContext(NonCancellable) {
            val seenByMe = leaf.seenByMe()
            val saved =
                reaching {
                    val myId = checkNotNull(supabase.auth.currentUserOrNull()).id
                    supabase.from("likes").delete {
                        filter {
                            eq("tree_id", myId)
                            eq("leaf_id", leaf.id)
                        }
                    }
                }
            if (saved) {
                likedSinceLoaded[seenByMe] = false
            }
            saved
        }

    private fun Leaf.seenByMe(): LeafSeenByAccount = LeafSeenByAccount(leafId = id, email = myAccount.email)
}

private data class LeafSeenByAccount(
    val leafId: String,
    val email: String?,
)

@Serializable
private data class NewLike(
    @SerialName("leaf_id") val leafId: String,
)
