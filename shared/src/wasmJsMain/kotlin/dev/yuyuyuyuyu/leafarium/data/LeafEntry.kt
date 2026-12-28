package dev.yuyuyuyuyu.leafarium.data

import kotlin.time.Instant

data class LeafEntry(
    val leaf: Leaf,
    val share: Share? = null,
) {
    val appearedAt: Instant
        get() = share?.sharedAt ?: leaf.grownAt
}

data class Share(
    val sharedBy: Tree,
    val sharedAt: Instant,
)

internal fun List<LeafEntry>.newestOfEachLeaf(): List<LeafEntry> = sortedByDescending { it.appearedAt }.distinctBy { it.leaf.id }
