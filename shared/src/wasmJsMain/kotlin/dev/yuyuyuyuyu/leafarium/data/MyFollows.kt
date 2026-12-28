package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val SUGGESTED_TREE_COUNT = 5L

class MyFollows(
    private val supabase: SupabaseClient,
    private val myAccount: MyAccount,
) {
    var followedTrees by mutableStateOf<List<Tree>?>(null)
        private set

    var suggestedTrees by mutableStateOf(emptyList<Tree>())
        private set

    private var shownToTreeId: String? = null

    val signedIn: Boolean
        get() = myAccount.email != null

    fun isFollowing(tree: Tree): Boolean? = followedTrees?.any { it.id == tree.id }

    suspend fun load() {
        reaching {
            val myId = signedInTreeId()
            if (myId != shownToTreeId) {
                followedTrees = null
                suggestedTrees = emptyList()
                shownToTreeId = myId
            }
            followedTrees = myId?.let { treesFollowedBy(treeId = it) }.orEmpty()
            suggestedTrees = treesToSuggestTo(treeId = myId)
        }
    }

    suspend fun follow(tree: Tree): Boolean =
        withContext(NonCancellable) {
            val followed =
                reaching {
                    supabase.from("follows").upsert(NewFollow(followedId = tree.id)) {
                        onConflict = "follower_id,followed_id"
                        ignoreDuplicates = true
                    }
                }
            if (followed) {
                followedTrees = listOf(tree) + followedTrees.orEmpty().filter { it.id != tree.id }
                suggestedTrees = suggestedTrees.filter { it.id != tree.id }
                refreshSuggestedTrees()
            }
            followed
        }

    suspend fun unfollow(tree: Tree): Boolean =
        withContext(NonCancellable) {
            val unfollowed =
                reaching {
                    val myId = checkNotNull(signedInTreeId())
                    supabase.from("follows").delete {
                        filter {
                            eq("follower_id", myId)
                            eq("followed_id", tree.id)
                        }
                    }
                }
            if (unfollowed) {
                followedTrees = followedTrees.orEmpty().filter { it.id != tree.id }
                refreshSuggestedTrees()
            }
            unfollowed
        }

    private suspend fun refreshSuggestedTrees() {
        reaching { suggestedTrees = treesToSuggestTo(treeId = signedInTreeId()) }
    }

    private suspend fun signedInTreeId(): String? {
        supabase.auth.awaitInitialization()
        myAccount.awaitLinkFollowed()
        return supabase.auth
            .currentUserOrNull()
            ?.takeUnless { it.isAnonymous == true }
            ?.id
    }

    private suspend fun treesFollowedBy(treeId: String): List<Tree> =
        supabase
            .from("follows")
            .select(Columns.raw("followed:profiles!follows_followed_id_fkey(*)")) {
                filter { eq("follower_id", treeId) }
                order("followed_at", Order.DESCENDING)
            }.decodeList<FollowRow>()
            .map { it.followed.toTree() }

    private suspend fun treesToSuggestTo(treeId: String?): List<Tree> =
        supabase
            .from("profiles")
            .select(if (treeId == null) Columns.ALL else Columns.raw("*,my_follow:follows!follows_followed_id_fkey()")) {
                if (treeId != null) {
                    filter {
                        neq("id", treeId)
                        eq("my_follow.follower_id", treeId)
                        exact("my_follow", null)
                    }
                }
                order("planted_at", Order.DESCENDING)
                limit(SUGGESTED_TREE_COUNT)
            }.decodeList<ProfileRow>()
            .map { it.toTree() }
}

@Serializable
private data class NewFollow(
    @SerialName("followed_id") val followedId: String,
)

@Serializable
private data class FollowRow(
    val followed: ProfileRow,
)
