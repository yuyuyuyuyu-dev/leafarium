package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlin.time.Clock
import kotlin.time.Instant

class SharedLeaves(
    private val supabase: SupabaseClient,
) {
    suspend fun sharedBy(tree: Tree): List<LeafEntry> {
        val viewerId = supabase.viewerId()
        val rows =
            supabase
                .from("shares")
                .select(sharedLeafColumns) {
                    filter {
                        eq("tree_id", tree.id)
                        keepViewerReactionsOnEmbeddedLeavesOf(viewerId = viewerId)
                    }
                    order("shared_at", Order.DESCENDING)
                }.decodeList<SharedLeafRow>()
        return entriesOf(rows = rows, sharersById = mapOf(tree.id to tree))
    }

    suspend fun sharedByFollowed(followedTrees: List<Tree>): List<LeafEntry> {
        val viewerId = supabase.viewerId()
        val rows =
            supabase
                .from("followed_shares")
                .select(sharedLeafColumns) {
                    filter { keepViewerReactionsOnEmbeddedLeavesOf(viewerId = viewerId) }
                    order("shared_at", Order.DESCENDING)
                }.decodeList<SharedLeafRow>()
        return entriesOf(rows = rows, sharersById = followedTrees.associateBy { it.id })
    }

    private suspend fun entriesOf(
        rows: List<SharedLeafRow>,
        sharersById: Map<String, Tree>,
    ): List<LeafEntry> {
        val growersById = supabase.growersOfLeavesAndRepliedLeaves(rows.map { it.leaf })
        return rows.mapNotNull { row ->
            val sharer = sharersById[row.sharerId]
            val grower = growersById[row.leaf.treeId]
            if (sharer == null || grower == null) {
                null
            } else {
                LeafEntry(
                    leaf =
                        row.leaf.toLeaf(
                            now = Clock.System.now(),
                            tree = grower,
                            repliedTree = growersById[row.leaf.repliedLeaf?.treeId],
                        ),
                    share = Share(sharedBy = sharer, sharedAt = Instant.parse(row.sharedAt)),
                )
            }
        }
    }
}
