package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlin.time.Clock

class Forest(
    private val supabase: SupabaseClient,
    private val myLeaves: MyLeaves,
    private val myFollows: MyFollows,
) {
    val leaves: List<Leaf> by derivedStateOf {
        (myLeaves.leaves + followedLeaves.filter { myFollows.isFollowing(it.tree) == true })
            .sortedByDescending { it.grownAt }
    }

    private var followedLeaves by mutableStateOf(emptyList<Leaf>())

    suspend fun loadFollowedLeaves() {
        val followedTreesById = myFollows.followedTrees.orEmpty().associateBy { it.id }
        if (followedTreesById.isEmpty()) return
        reaching {
            followedLeaves =
                supabase
                    .from("followed_leaves")
                    .select(leafColumns) {
                        filter { keepViewerLikesOf(viewerId = supabase.auth.currentUserOrNull()?.id) }
                        order("grown_at", Order.DESCENDING)
                    }.decodeList<LeafRow>()
                    .mapNotNull { row ->
                        followedTreesById[row.treeId]?.let { tree -> row.toLeaf(now = Clock.System.now(), tree = tree) }
                    }
        }
    }
}
