package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.yuyuyuyuyu.leafarium.sample.Leaf
import dev.yuyuyuyuyu.leafarium.sample.SampleForest
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class MyLeaves(
    private val supabase: SupabaseClient,
) {
    var leaves by mutableStateOf(emptyList<Leaf>())
        private set

    suspend fun load(): Boolean =
        reaching {
            val tree = signIn()
            leaves =
                supabase
                    .from("leaves")
                    .select {
                        filter { eq("tree_id", tree) }
                        order("grown_at", Order.DESCENDING)
                    }.decodeList<LeafRow>()
                    .map { it.toLeaf(Clock.System.now()) }
        }

    suspend fun post(body: String): Boolean =
        reaching {
            signIn()
            val grown =
                supabase
                    .from("leaves")
                    .insert(NewLeaf(body)) { select() }
                    .decodeSingle<LeafRow>()
            leaves = listOf(grown.toLeaf(Clock.System.now())) + leaves
        }

    private suspend fun signIn(): String {
        supabase.auth.awaitInitialization()
        if (supabase.auth.currentSessionOrNull() == null) {
            supabase.auth.signInAnonymously()
        }
        return checkNotNull(supabase.auth.currentUserOrNull()).id
    }

    private suspend fun reaching(block: suspend () -> Unit): Boolean =
        try {
            block()
            true
        } catch (ignored: RestException) {
            false
        } catch (ignored: HttpRequestException) {
            false
        }
}

@Serializable
private data class NewLeaf(
    val body: String,
)

@Serializable
private data class LeafRow(
    val id: String,
    val body: String,
    @SerialName("grown_at") val grownAt: String,
)

private fun LeafRow.toLeaf(now: Instant): Leaf {
    val grown = Instant.parse(grownAt)
    return Leaf(
        id = id,
        tree = SampleForest.me,
        grownAgo = (now - grown).ago(),
        grownAt = grown.toLocalDateTime(TimeZone.currentSystemDefault()).format(grownAtFormat),
        body = body,
        replyCount = 0,
        shareCount = 0,
        likeCount = 0,
    )
}

private fun Duration.ago(): String =
    when {
        this < 1.minutes -> "now"
        this < 1.hours -> "${inWholeMinutes}m"
        this < 1.days -> "${inWholeHours}h"
        else -> "${inWholeDays}d"
    }

private val grownAtFormat =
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
