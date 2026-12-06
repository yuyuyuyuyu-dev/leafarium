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
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.browser.window
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.w3c.dom.url.URL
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

    private var treeChosenInLink: ChosenTree? = null

    suspend fun followSession() {
        treeChosenInLink = takeTreeChosenInLink()
        supabase.auth.awaitInitialization()
        takeSessionFromFollowedLink()
        supabase.auth.sessionStatus
            .map { status -> status.signedInAccount() }
            .distinctUntilChangedBy { account -> account?.id to account?.email }
            .collectLatest { account -> follow(account) }
    }

    suspend fun emailSignInLink(to: String): SignInLink =
        try {
            if (!accountExists(email = to)) {
                SignInLink.NoAccount
            } else {
                supabase.auth.signInWith(OTP, redirectUrl = thisPage()) {
                    email = to
                    createUser = false
                }
                SignInLink.Sent
            }
        } catch (ignored: RestException) {
            SignInLink.Failed
        } catch (ignored: HttpRequestException) {
            SignInLink.Failed
        }

    suspend fun emailSignUpLink(
        to: String,
        tree: ChosenTree,
    ): SignUpLink =
        try {
            if (!handleIsFree(handle = tree.handle)) {
                SignUpLink.HandleTaken
            } else {
                supabase.auth.signInWith(OTP, redirectUrl = thisPage(choosing = tree)) {
                    email = to
                    createUser = true
                }
                SignUpLink.Sent
            }
        } catch (ignored: RestException) {
            SignUpLink.Failed
        } catch (ignored: HttpRequestException) {
            SignUpLink.Failed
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
        val chosen = treeChosenInLink.takeIf { account.fromLink }
        treeChosenInLink = null
        reaching {
            profile =
                supabase
                    .from("profiles")
                    .select { filter { eq("id", account.id) } }
                    .decodeSingleOrNull<ProfileRow>()
                    ?.toTree()
            if (profile == null && chosen != null) {
                createProfile(name = chosen.name, handle = chosen.handle)
            }
            needsProfile = profile == null
        }
    }

    private suspend fun accountExists(email: String): Boolean =
        supabase.postgrest.rpc("account_exists", EmailQuery(email = email)).decodeAs<Boolean>()

    private suspend fun handleIsFree(handle: String): Boolean =
        supabase.postgrest.rpc("handle_is_free", HandleQuery(handle = handle)).decodeAs<Boolean>()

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

data class ChosenTree(
    val name: String,
    val handle: String,
)

enum class SignInLink {
    Sent,
    NoAccount,
    Failed,
}

enum class SignUpLink {
    Sent,
    HandleTaken,
    Failed,
}

enum class ProfileCreation {
    Created,
    HandleTaken,
    Failed,
}

private const val UNIQUE_VIOLATION = "23505"

private const val CHOSEN_NAME = "name"
private const val CHOSEN_HANDLE = "handle"

private data class Account(
    val id: String,
    val email: String?,
    val fromLink: Boolean,
)

private fun SessionStatus.signedInAccount(): Account? {
    val signedIn = this as? SessionStatus.Authenticated
    val user = signedIn?.session?.user?.takeUnless { it.isAnonymous == true }
    return user?.let { Account(id = it.id, email = it.email, fromLink = signedIn.source is SessionSource.External) }
}

@Serializable
private data class EmailQuery(
    val email: String,
)

@Serializable
private data class HandleQuery(
    val handle: String,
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

private fun thisPage(choosing: ChosenTree? = null): String {
    val page = URL(window.location.origin + window.location.pathname)
    if (choosing != null) {
        page.searchParams.set(CHOSEN_NAME, choosing.name)
        page.searchParams.set(CHOSEN_HANDLE, choosing.handle)
    }
    return page.href
}

private fun takeTreeChosenInLink(): ChosenTree? {
    val page = URL(window.location.href)
    val name = page.searchParams.get(CHOSEN_NAME)
    val handle = page.searchParams.get(CHOSEN_HANDLE)
    if (name == null && handle == null) return null
    page.searchParams.delete(CHOSEN_NAME)
    page.searchParams.delete(CHOSEN_HANDLE)
    window.history.replaceState(null, "", page.pathname + page.search + page.hash)
    return if (name != null && handle != null) ChosenTree(name = name, handle = handle) else null
}
