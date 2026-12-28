package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import kotlin.time.Clock

class Trees(
    private val supabase: SupabaseClient,
    private val sharedLeaves: SharedLeaves,
) {
    suspend fun visit(handle: String): Lookup<VisitedTree> =
        lookUp {
            profileWhere(column = "handle", value = handle)?.toTree()?.let { tree ->
                VisitedTree(tree = tree, leaves = leavesOf(tree), sharedLeaves = sharedLeaves.sharedBy(tree))
            }
        }

    suspend fun leaf(id: String): Lookup<Leaf> =
        lookUp {
            val viewerId = supabase.viewerId()
            val row =
                supabase
                    .from("leaves")
                    .select(leafColumns) {
                        filter {
                            eq("id", id)
                            keepViewerLikesAndSharesOf(viewerId = viewerId)
                        }
                    }.decodeSingleOrNull<LeafRow>()
            val tree = row?.let { profileWhere(column = "id", value = it.treeId) }?.toTree()
            tree?.let { row.toLeaf(now = Clock.System.now(), tree = it) }
        }

    suspend fun leavesLikedBy(tree: Tree): Lookup<List<LeafEntry>> =
        lookUp {
            val viewerId = supabase.viewerId()
            val rows =
                supabase
                    .from("likes")
                    .select(likedLeafColumns) {
                        filter {
                            eq("tree_id", tree.id)
                            keepViewerLikesAndSharesOnEmbeddedLeavesOf(viewerId = viewerId)
                        }
                        order("liked_at", Order.DESCENDING)
                    }.decodeList<LikedLeafRow>()
                    .map { it.leaf }
            val growersById = supabase.growersOf(rows)
            rows.mapNotNull { row ->
                growersById[row.treeId]?.let { grower -> LeafEntry(leaf = row.toLeaf(now = Clock.System.now(), tree = grower)) }
            }
        }

    suspend fun followCountsOf(tree: Tree): FollowCounts? {
        var counts: FollowCounts? = null
        reaching {
            counts =
                supabase
                    .from("profiles")
                    .select(followCountColumns) { filter { eq("id", tree.id) } }
                    .decodeSingleOrNull<FollowCountsRow>()
                    ?.toFollowCounts()
        }
        return counts
    }

    private suspend fun profileWhere(
        column: String,
        value: String,
    ): ProfileRow? =
        supabase
            .from("profiles")
            .select { filter { eq(column, value) } }
            .decodeSingleOrNull<ProfileRow>()

    private suspend fun leavesOf(tree: Tree): List<Leaf> {
        val viewerId = supabase.viewerId()
        return supabase
            .from("leaves")
            .select(leafColumns) {
                filter {
                    eq("tree_id", tree.id)
                    keepViewerLikesAndSharesOf(viewerId = viewerId)
                }
                order("grown_at", Order.DESCENDING)
            }.decodeList<LeafRow>()
            .map { it.toLeaf(now = Clock.System.now(), tree = tree) }
    }

    private suspend fun <T : Any> lookUp(find: suspend () -> T?): Lookup<T> {
        var found: T? = null
        val reached = reaching { found = find() }
        return when {
            !reached -> Lookup.Failed
            else -> found?.let { Lookup.Found(it) } ?: Lookup.Missing
        }
    }
}

data class VisitedTree(
    val tree: Tree,
    val leaves: List<Leaf>,
    val sharedLeaves: List<LeafEntry>,
) {
    val entries: List<LeafEntry>
        get() = (sharedLeaves + leaves.map { LeafEntry(leaf = it) }).newestOfEachLeaf()
}

data class FollowCounts(
    val following: Int,
    val followers: Int,
)

private val followCountColumns =
    Columns.raw(
        "following:follows!follows_follower_id_fkey(count),followers:follows!follows_followed_id_fkey(count)",
    )

@Serializable
private data class FollowCountsRow(
    val following: List<CountRow>,
    val followers: List<CountRow>,
)

@Serializable
private data class LikedLeafRow(
    val leaf: LeafRow,
)

private fun FollowCountsRow.toFollowCounts(): FollowCounts =
    FollowCounts(following = following.sumOf { it.count }, followers = followers.sumOf { it.count })
