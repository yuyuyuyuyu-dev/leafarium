package dev.yuyuyuyuyu.leafarium.data

import dev.yuyuyuyuyu.leafarium.theme.AvatarTone
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
internal data class ProfileRow(
    val id: String,
    val handle: String,
    val name: String,
    @SerialName("planted_at") val plantedAt: String,
)

internal fun ProfileRow.toTree(): Tree =
    Tree(
        id = id,
        handle = handle,
        name = name,
        initials = initialsOf(name),
        tone = AvatarTone.Moss,
        bio = "",
        plantedIn =
            Instant
                .parse(plantedAt)
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .format(plantedInFormat),
    )

private fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("\\s+"))
    val initials = if (words.size >= 2) words.take(2).joinToString("") { it.take(1) } else name.trim().take(2)
    return initials.uppercase()
}

private val plantedInFormat =
    LocalDateTime.Format {
        monthName(MonthNames.ENGLISH_FULL)
        char(' ')
        year()
    }
