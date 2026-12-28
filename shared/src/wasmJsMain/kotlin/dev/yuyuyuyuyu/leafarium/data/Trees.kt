package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import kotlinx.serialization.Serializable
import kotlin.time.Clock

class Trees(
    private val supabase: SupabaseClient,
    private val sharedLeaves: SharedLeaves,
) {
    suspend fun visit(handle: String): Lookup<VisitedTree> =
        lookUp {
            profileOf(handle = handle)?.toTree()?.let { tree ->
                VisitedTree(tree = tree, leaves = leavesOf(tree), sharedLeaves = sharedLeaves.sharedBy(tree))
            }
        }

    suspend fun leaf(id: String): Lookup<Leaf> =
        lookUp {
            val viewerId = supabase.viewerId()
            val row =
                supabase
                    .from("leaves")
                    .select(leafOrReplyColumns) {
                        filter {
                            eq("id", id)
                            keepViewerReactionsOf(viewerId = viewerId)
                        }
                    }.decodeSingleOrNull<LeafRow>()
            row?.let { leavesFrom(rows = listOf(it)).firstOrNull() }
        }

    suspend fun repliesTo(leafId: String): Lookup<List<Leaf>> = lookUp { repliesWhere(column = "replied_leaf_id", value = leafId) }

    suspend fun repliesBy(tree: Tree): Lookup<List<LeafEntry>> =
        lookUp { repliesWhere(column = "tree_id", value = tree.id).map { LeafEntry(leaf = it) } }

    suspend fun leavesLikedBy(tree: Tree): Lookup<List<LeafEntry>> =
        lookUp {
            val viewerId = supabase.viewerId()
            val rows =
                supabase
                    .from("likes")
                    .select(likedLeafColumns) {
                        filter {
                            eq("tree_id", tree.id)
                            keepViewerReactionsOnEmbeddedLeavesOf(viewerId = viewerId)
                        }
                        order("liked_at", Order.DESCENDING)
                    }.decodeList<LikedLeafRow>()
                    .map { it.leaf }
            leavesFrom(rows = rows).map { LeafEntry(leaf = it) }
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

    private suspend fun profileOf(handle: String): ProfileRow? =
        supabase
            .from("profiles")
            .select { filter { eq("handle", handle) } }
            .decodeSingleOrNull<ProfileRow>()

    private suspend fun leavesOf(tree: Tree): List<Leaf> {
        val viewerId = supabase.viewerId()
        return supabase
            .from("leaves")
            .select(leafColumns) {
                filter {
                    eq("tree_id", tree.id)
                    exact("replied_leaf_id", null)
                    keepViewerReactionsOf(viewerId = viewerId)
                }
                order("grown_at", Order.DESCENDING)
            }.decodeList<LeafRow>()
            .map { it.toLeaf(now = Clock.System.now(), tree = tree) }
    }

    private suspend fun repliesWhere(
        column: String,
        value: String,
    ): List<Leaf> {
        val viewerId = supabase.viewerId()
        val rows =
            supabase
                .from("leaves")
                .select(leafOrReplyColumns) {
                    filter {
                        eq(column, value)
                        filterNot("replied_leaf_id", FilterOperator.IS, null)
                        keepViewerReactionsOf(viewerId = viewerId)
                    }
                    order("grown_at", Order.DESCENDING)
                }.decodeList<LeafRow>()
        return leavesFrom(rows = rows)
    }

    private suspend fun leavesFrom(rows: List<LeafRow>): List<Leaf> {
        val growersById = supabase.growersOfLeavesAndRepliedLeaves(rows)
        return rows.mapNotNull { row ->
            growersById[row.treeId]?.let { grower ->
                row.toLeaf(now = Clock.System.now(), tree = grower, repliedTree = growersById[row.repliedLeaf?.treeId])
            }
        }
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
