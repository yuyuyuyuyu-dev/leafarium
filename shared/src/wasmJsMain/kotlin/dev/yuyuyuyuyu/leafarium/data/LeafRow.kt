package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.filter.PostgrestFilterBuilder
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@Serializable
internal data class LeafRow(
    val id: String,
    @SerialName("tree_id") val treeId: String,
    val body: String,
    @SerialName("grown_at") val grownAt: String,
    @SerialName("like_counts") val likeCounts: List<CountRow> = emptyList(),
    @SerialName("viewer_likes") val viewerLikes: List<ViewerLikeRow> = emptyList(),
    @SerialName("share_counts") val shareCounts: List<CountRow> = emptyList(),
    @SerialName("viewer_shares") val viewerShares: List<ViewerShareRow> = emptyList(),
)

@Serializable
internal data class ViewerLikeRow(
    @SerialName("leaf_id") val leafId: String,
)

@Serializable
internal data class ViewerShareRow(
    @SerialName("leaf_id") val leafId: String,
)

@Serializable
internal data class SharedLeafRow(
    @SerialName("tree_id") val sharerId: String,
    @SerialName("shared_at") val sharedAt: String,
    val leaf: LeafRow,
)

private const val LEAF_WITH_LIKES_AND_SHARES =
    "*,like_counts:likes(count),viewer_likes:likes(leaf_id),share_counts:shares(count),viewer_shares:shares(leaf_id)"

internal val leafColumns = Columns.raw(LEAF_WITH_LIKES_AND_SHARES)

internal val likedLeafColumns = Columns.raw("leaf:leaves($LEAF_WITH_LIKES_AND_SHARES)")

internal val sharedLeafColumns = Columns.raw("tree_id,shared_at,leaf:leaves($LEAF_WITH_LIKES_AND_SHARES)")

internal fun PostgrestFilterBuilder.keepViewerLikesAndSharesOf(viewerId: String?) {
    keepRowsOf(viewerId = viewerId, relation = "viewer_likes")
    keepRowsOf(viewerId = viewerId, relation = "viewer_shares")
}

internal fun PostgrestFilterBuilder.keepViewerLikesAndSharesOnEmbeddedLeavesOf(viewerId: String?) {
    keepRowsOf(viewerId = viewerId, relation = "leaf.viewer_likes")
    keepRowsOf(viewerId = viewerId, relation = "leaf.viewer_shares")
}

private fun PostgrestFilterBuilder.keepRowsOf(
    viewerId: String?,
    relation: String,
) {
    if (viewerId == null) {
        exact("$relation.tree_id", null)
    } else {
        eq("$relation.tree_id", viewerId)
    }
}

internal fun LeafRow.toLeaf(
    now: Instant,
    tree: Tree,
): Leaf {
    val grown = Instant.parse(grownAt)
    return Leaf(
        id = id,
        tree = tree,
        grownAgo = (now - grown).ago(),
        grownAt = grown,
        grownAtLabel = grown.toLocalDateTime(TimeZone.currentSystemDefault()).format(grownAtLabelFormat),
        body = body,
        replyCount = 0,
        shareCount = shareCounts.sumOf { it.count },
        likeCount = likeCounts.sumOf { it.count },
        liked = viewerLikes.isNotEmpty(),
        shared = viewerShares.isNotEmpty(),
    )
}

private fun Duration.ago(): String =
    when {
        this < 1.minutes -> "now"
        this < 1.hours -> "${inWholeMinutes}m"
        this < 1.days -> "${inWholeHours}h"
        else -> "${inWholeDays}d"
    }

private val grownAtLabelFormat =
    LocalDateTime.Format {
        amPmHour(Padding.NONE)
        char(':')
        minute()
        char(' ')
        amPmMarker("AM", "PM")
        chars(" · ")
        monthName(MonthNames.ENGLISH_ABBREVIATED)
        char(' ')
        day(Padding.NONE)
        chars(", ")
        year()
    }
