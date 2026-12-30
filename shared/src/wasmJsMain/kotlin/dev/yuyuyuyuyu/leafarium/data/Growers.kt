package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from

private const val IDS_THAT_FIT_IN_A_URL = 100

internal suspend fun SupabaseClient.growersOfLeavesAndRepliedLeaves(leaves: List<LeafRow>): Map<String, Tree> =
    leaves
        .flatMap { listOfNotNull(it.treeId, it.repliedLeaf?.treeId) }
        .distinct()
        .chunked(IDS_THAT_FIT_IN_A_URL)
        .flatMap { idsInUrl ->
            from("profiles")
                .select { filter { isIn("id", idsInUrl) } }
                .decodeList<ProfileRow>()
                .map { it.toTree() }
        }.associateBy { it.id }
