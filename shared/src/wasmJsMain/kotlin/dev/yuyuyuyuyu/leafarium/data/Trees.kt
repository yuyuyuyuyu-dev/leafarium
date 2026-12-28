package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import kotlin.time.Clock

private const val IDS_THAT_FIT_IN_A_URL = 100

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
            val viewerId = viewerId()
            val row =
                supabase
                    .from("leaves")
                    .select(leafColumns) {
                        filter {
                            eq("id", id)
                            keepViewerLikesOf(viewerId = viewerId)
                        }
                    }.decodeSingleOrNull<LeafRow>()
            val tree = row?.let { profileWhere(column = "id", value = it.treeId) }?.toTree()
            tree?.let { row.toLeaf(now = Clock.System.now(), tree = it) }
        }

    suspend fun leavesLikedBy(tree: Tree): Lookup<List<Leaf>> =
        lookUp {
            val viewerId = viewerId()
            val rows =
                supabase
                    .from("likes")
                    .select(likedLeafColumns) {
                        filter {
                            eq("tree_id", tree.id)
                            keepViewerLikesOnLikedLeavesOf(viewerId = viewerId)
                        }
                        order("liked_at", Order.DESCENDING)
                    }.decodeList<LikedLeafRow>()
                    .map { it.leaf }
            val treesById = treesWithIds(ids = rows.map { it.treeId }.distinct()).associateBy { it.id }
            rows.mapNotNull { row ->
                treesById[row.treeId]?.let { grower -> row.toLeaf(now = Clock.System.now(), tree = grower) }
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

    private suspend fun treesWithIds(ids: List<String>): List<Tree> =
        ids.chunked(IDS_THAT_FIT_IN_A_URL).flatMap { idsInUrl ->
            supabase
                .from("profiles")
                .select { filter { isIn("id", idsInUrl) } }
                .decodeList<ProfileRow>()
                .map { it.toTree() }
        }

    private suspend fun leavesOf(tree: Tree): List<Leaf> {
        val viewerId = viewerId()
        return supabase
            .from("leaves")
            .select(leafColumns) {
                filter {
                    eq("tree_id", tree.id)
                    keepViewerLikesOf(viewerId = viewerId)
                }
                order("grown_at", Order.DESCENDING)
            }.decodeList<LeafRow>()
            .map { it.toLeaf(now = Clock.System.now(), tree = tree) }
    }

    private suspend fun viewerId(): String? {
        supabase.auth.awaitInitialization()
        return supabase.auth.currentUserOrNull()?.id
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
private data class LikedLeafRow(
    val leaf: LeafRow,
)

private fun FollowCountsRow.toFollowCounts(): FollowCounts =
    FollowCounts(following = following.sumOf { it.count }, followers = followers.sumOf { it.count })
