package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import kotlin.time.Clock

class Trees(
    private val supabase: SupabaseClient,
) {
    suspend fun visit(handle: String): Lookup<VisitedTree> =
        lookUp {
            profileWhere(column = "handle", value = handle)?.toTree()?.let { tree ->
                VisitedTree(tree = tree, leaves = leavesOf(tree))
            }
        }

    suspend fun leaf(id: String): Lookup<Leaf> =
        lookUp {
            val row =
                supabase
                    .from("leaves")
                    .select { filter { eq("id", id) } }
                    .decodeSingleOrNull<LeafRow>()
            val tree = row?.let { profileWhere(column = "id", value = it.treeId) }?.toTree()
            tree?.let { row.toLeaf(now = Clock.System.now(), tree = it) }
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

    private suspend fun leavesOf(tree: Tree): List<Leaf> =
        supabase
            .from("leaves")
            .select {
                filter { eq("tree_id", tree.id) }
                order("grown_at", Order.DESCENDING)
            }.decodeList<LeafRow>()
            .map { it.toLeaf(now = Clock.System.now(), tree = tree) }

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
)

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
private data class CountRow(
    val count: Int,
)

private fun FollowCountsRow.toFollowCounts(): FollowCounts =
    FollowCounts(following = following.sumOf { it.count }, followers = followers.sumOf { it.count })
