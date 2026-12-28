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
    private val sharedLeaves: SharedLeaves,
) {
    val entries: List<LeafEntry> by derivedStateOf {
        val grown = myLeaves.leaves + followedLeaves.filter { myFollows.isFollowing(it.tree) == true }
        val shared = leavesSharedByFollowed.filter { entry -> entry.share?.let { myFollows.isFollowing(it.sharedBy) } == true }
        (shared + grown.map { LeafEntry(leaf = it) }).newestOfEachLeaf()
    }

    private var followedLeaves by mutableStateOf(emptyList<Leaf>())

    private var leavesSharedByFollowed by mutableStateOf(emptyList<LeafEntry>())

    suspend fun loadFromFollowedTrees() {
        val followedTrees = myFollows.followedTrees.orEmpty()
        if (followedTrees.isEmpty()) return
        reaching { loadFollowedLeaves(followedTreesById = followedTrees.associateBy { it.id }) }
        reaching { leavesSharedByFollowed = sharedLeaves.sharedByFollowed(followedTrees = followedTrees) }
    }

    private suspend fun loadFollowedLeaves(followedTreesById: Map<String, Tree>) {
        followedLeaves =
            supabase
                .from("followed_leaves")
                .select(leafColumns) {
                    filter { keepViewerLikesAndSharesOf(viewerId = supabase.auth.currentUserOrNull()?.id) }
                    order("grown_at", Order.DESCENDING)
                }.decodeList<LeafRow>()
                .mapNotNull { row ->
                    followedTreesById[row.treeId]?.let { tree -> row.toLeaf(now = Clock.System.now(), tree = tree) }
                }
    }
}
