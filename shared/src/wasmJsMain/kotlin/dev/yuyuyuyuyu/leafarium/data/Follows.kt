package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable

class Follows(
    private val supabase: SupabaseClient,
) {
    suspend fun treesFollowedBy(tree: Tree): Lookup<List<Tree>> =
        lookUp {
            supabase
                .from("follows")
                .select(Columns.raw("followed:profiles!follows_followed_id_fkey(*)")) {
                    filter { eq("follower_id", tree.id) }
                    order("followed_at", Order.DESCENDING)
                }.decodeList<FollowedRow>()
                .map { it.followed.toTree() }
        }

    suspend fun followersOf(tree: Tree): Lookup<List<Tree>> =
        lookUp {
            supabase
                .from("follows")
                .select(Columns.raw("follower:profiles!follows_follower_id_fkey(*)")) {
                    filter { eq("followed_id", tree.id) }
                    order("followed_at", Order.DESCENDING)
                }.decodeList<FollowerRow>()
                .map { it.follower.toTree() }
        }
}

@Serializable
private data class FollowedRow(
    val followed: ProfileRow,
)

@Serializable
private data class FollowerRow(
    val follower: ProfileRow,
)
