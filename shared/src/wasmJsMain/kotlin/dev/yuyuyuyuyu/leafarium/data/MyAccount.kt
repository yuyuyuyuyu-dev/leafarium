package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.yuyuyuyuyu.leafarium.sample.Tree
import dev.yuyuyuyuyu.leafarium.theme.AvatarTone
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.browser.window
import kotlinx.coroutines.CompletableDeferred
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
import kotlinx.serialization.json.Json
import org.w3c.dom.url.URL
import kotlin.io.encoding.Base64
import kotlin.time.Instant

class MyAccount(
    private val supabase: SupabaseClient,
) {
    var email by mutableStateOf<String?>(null)
        private set

    var profile by mutableStateOf<Tree?>(null)
        private set

    var signUpLink by mutableStateOf<SignUpLink?>(null)
        private set

    var followedLinkExpired by mutableStateOf(false)
        private set

    val me: Tree
        get() = profile ?: guest

    private val linkFollowed = CompletableDeferred<Unit>()

    suspend fun followSession() {
        val followed = takeFollowedLink()
        signUpLink = followed.signUpLink
        supabase.auth.awaitInitialization()
        followed.signInTokenHash?.let { tokenHash -> signIn(tokenHash = tokenHash) }
        linkFollowed.complete(Unit)
        supabase.auth.sessionStatus
            .map { status -> status.signedInAccount() }
            .distinctUntilChangedBy { account -> account?.id to account?.email }
            .collectLatest { account -> follow(account) }
    }

    suspend fun emailLink(to: String): LinkSending =
        try {
            supabase.functions("send-link", body = EmailedAddress(email = to), headers = jsonHeaders)
            followedLinkExpired = false
            LinkSending.Sent
        } catch (ignored: RestException) {
            LinkSending.Failed
        } catch (ignored: HttpRequestException) {
            LinkSending.Failed
        }

    suspend fun createAccount(
        name: String,
        handle: String,
    ): AccountCreation {
        val token = signUpLink?.token ?: return AccountCreation.Failed
        return try {
            val response =
                supabase.functions(
                    "create-account",
                    body = NewAccount(token = token, name = name, handle = handle),
                    headers = jsonHeaders,
                )
            val created = json.decodeFromString<CreatedAccount>(response.bodyAsText())
            supabase.auth.verifyEmailOtp(type = OtpType.Email.MAGIC_LINK, tokenHash = created.tokenHash)
            signUpLink = null
            AccountCreation.Created
        } catch (rejected: RestException) {
            refusalOf(rejected)
        } catch (ignored: HttpRequestException) {
            AccountCreation.Failed
        }
    }

    suspend fun awaitLinkFollowed() {
        linkFollowed.await()
    }

    fun forgetFollowedLink() {
        signUpLink = null
        followedLinkExpired = false
    }

    suspend fun signOut() {
        reaching { supabase.auth.signOut() }
    }

    private suspend fun signIn(tokenHash: String) {
        try {
            supabase.auth.verifyEmailOtp(type = OtpType.Email.MAGIC_LINK, tokenHash = tokenHash)
        } catch (ignored: RestException) {
            followedLinkExpired = true
        } catch (ignored: HttpRequestException) {
            followedLinkExpired = true
        }
    }

    private fun refusalOf(rejected: RestException): AccountCreation =
        when (rejected.statusCode) {
            HttpStatusCode.Conflict.value -> {
                AccountCreation.HandleTaken
            }

            HttpStatusCode.Gone.value -> {
                signUpLink = null
                followedLinkExpired = true
                AccountCreation.LinkExpired
            }

            else -> {
                AccountCreation.Failed
            }
        }

    private suspend fun follow(account: Account?) {
        email = account?.email
        profile = null
        if (account == null) return
        reaching {
            profile =
                supabase
                    .from("profiles")
                    .select { filter { eq("id", account.id) } }
                    .decodeSingleOrNull<ProfileRow>()
                    ?.toTree()
        }
    }
}

data class SignUpLink(
    val token: String,
    val email: String,
)

enum class LinkSending {
    Sent,
    Failed,
}

enum class AccountCreation {
    Created,
    HandleTaken,
    LinkExpired,
    Failed,
}

private const val SIGN_IN = "sign_in"
private const val SIGN_UP = "sign_up"

private val json = Json { ignoreUnknownKeys = true }

private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

private data class Account(
    val id: String,
    val email: String?,
)

private data class FollowedLink(
    val signInTokenHash: String?,
    val signUpLink: SignUpLink?,
)

private fun SessionStatus.signedInAccount(): Account? {
    val user = (this as? SessionStatus.Authenticated)?.session?.user?.takeUnless { it.isAnonymous == true }
    return user?.let { Account(id = it.id, email = it.email) }
}

private fun takeFollowedLink(): FollowedLink {
    val page = URL(window.location.href)
    val followed =
        FollowedLink(
            signInTokenHash = page.searchParams.get(SIGN_IN),
            signUpLink = page.searchParams.get(SIGN_UP)?.let { token -> signUpLinkOf(token = token) },
        )
    if (page.searchParams.has(SIGN_IN) || page.searchParams.has(SIGN_UP)) {
        page.searchParams.delete(SIGN_IN)
        page.searchParams.delete(SIGN_UP)
        window.history.replaceState(null, "", page.pathname + page.search + page.hash)
    }
    return followed
}

private fun signUpLinkOf(token: String): SignUpLink? =
    runCatching {
        val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(token.substringBefore("."))
        SignUpLink(token = token, email = json.decodeFromString<SignUpPayload>(payload.decodeToString()).email)
    }.getOrNull()

@Serializable
private data class SignUpPayload(
    val email: String,
)

@Serializable
private data class EmailedAddress(
    val email: String,
)

@Serializable
private data class NewAccount(
    val token: String,
    val name: String,
    val handle: String,
)

@Serializable
private data class CreatedAccount(
    @SerialName("token_hash") val tokenHash: String,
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
