package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.yuyuyuyuyu.leafarium.sample.Tree
import dev.yuyuyuyuyu.leafarium.theme.AvatarTone
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.parseSessionFromUrl
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import kotlinx.browser.window
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

class MyAccount(
    private val supabase: SupabaseClient,
) {
    var email by mutableStateOf<String?>(null)
        private set

    var profile by mutableStateOf<Tree?>(null)
        private set

    var needsProfile by mutableStateOf(false)
        private set

    val me: Tree
        get() = profile ?: guest

    suspend fun followSession() {
        supabase.auth.awaitInitialization()
        takeSessionFromFollowedLink()
        supabase.auth.sessionStatus
            .map { status -> (status as? SessionStatus.Authenticated)?.session?.user }
            .map { user -> user?.takeUnless { it.isAnonymous == true }?.let { Account(id = it.id, email = it.email) } }
            .distinctUntilChanged()
            .collectLatest { account -> follow(account) }
    }

    suspend fun emailSignInLink(to: String): Boolean =
        reaching {
            supabase.auth.signInWith(OTP, redirectUrl = thisPage()) { this.email = to }
        }

    suspend fun createProfile(
        name: String,
        handle: String,
    ): ProfileCreation =
        try {
            profile =
                supabase
                    .from("profiles")
                    .insert(NewProfile(handle = handle, name = name)) { select() }
                    .decodeSingle<ProfileRow>()
                    .toTree()
            needsProfile = false
            ProfileCreation.Created
        } catch (rejected: PostgrestRestException) {
            if (rejected.code == UNIQUE_VIOLATION) ProfileCreation.HandleTaken else ProfileCreation.Failed
        } catch (ignored: HttpRequestException) {
            ProfileCreation.Failed
        }

    suspend fun signOut() {
        reaching { supabase.auth.signOut() }
    }

    private suspend fun follow(account: Account?) {
        email = account?.email
        profile = null
        needsProfile = false
        if (account == null) return
        reaching {
            profile =
                supabase
                    .from("profiles")
                    .select { filter { eq("id", account.id) } }
                    .decodeSingleOrNull<ProfileRow>()
                    ?.toTree()
            needsProfile = profile == null
        }
    }

    private suspend fun takeSessionFromFollowedLink() {
        val link = window.location.href
        if ("access_token=" !in window.location.hash) return
        window.history.replaceState(null, "", window.location.pathname + window.location.search)
        val session = runCatching { supabase.auth.parseSessionFromUrl(link) }.getOrNull() ?: return
        reaching {
            val user = supabase.auth.retrieveUser(session.accessToken)
            supabase.auth.importSession(session.copy(user = user), source = SessionSource.External)
        }
    }
}

enum class ProfileCreation {
    Created,
    HandleTaken,
    Failed,
}

private const val UNIQUE_VIOLATION = "23505"

private data class Account(
    val id: String,
    val email: String?,
)

@Serializable
private data class NewProfile(
    val handle: String,
    val name: String,
)

@Serializable
private data class ProfileRow(
    val handle: String,
    val name: String,
    @SerialName("planted_at") val plantedAt: String,
)

private val guest =
    Tree(
        handle = "",
        name = "Guest",
        initials = "?",
        tone = AvatarTone.Sky,
        bio = "",
        plantedIn = "",
        leafCount = 0,
        followingCount = 0,
        followerCount = 0,
    )

private fun ProfileRow.toTree(): Tree =
    Tree(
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
        leafCount = 0,
        followingCount = 0,
        followerCount = 0,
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

private fun thisPage(): String = window.location.origin + window.location.pathname
