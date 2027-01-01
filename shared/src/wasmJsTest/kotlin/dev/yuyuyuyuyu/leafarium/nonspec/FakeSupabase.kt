package dev.yuyuyuyuyu.leafarium.nonspec

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.io.encoding.Base64
import kotlin.time.Clock

class FakeSupabase {
    val leaves: List<String>
        get() =
            database.leaves
                .filter { it.getValue("tree_id").jsonPrimitive.content == TREE_ID }
                .map(::bodyOf)
    val linksSentTo = mutableListOf<String>()
    val handlesFollowedByAccount: List<String>
        get() = database.handlesFollowedByAccount
    val leavesLikedByAccount: List<String>
        get() = database.likes.leavesLikedByAccount(leaves = database.leaves).map(::bodyOf)
    val leavesSharedByAccount: List<String>
        get() = database.shares.leavesSharedBy(treeId = ACCOUNT_ID, leaves = database.leaves).map(::bodyOf)
    val repliesGrownByAccount: List<String>
        get() = database.repliesGrownBy(treeId = ACCOUNT_ID).map(::bodyOf)
    val endpointsSubscribedByAccount: List<String>
        get() = database.pushNotifications.endpointsSubscribedByAccount
    var accountEmail: String? = null
    var reachable = true
    var signUpLinksExpired = false

    val client: SupabaseClient by lazy {
        createSupabaseClient("https://leafarium.test", "fake-publishable-key") {
            httpEngine = MockEngine { request -> handle(request) }
            install(Auth)
            install(Postgrest) { maxRetries = 0 }
            install(Functions)
        }
    }

    private val database = FakeDatabase()

    fun grow(body: String) {
        database.grow(body = body, treeId = TREE_ID)
    }

    fun growOnAnotherTree(
        body: String,
        likesOfOthers: Int = 0,
        likedByAccount: Boolean = false,
        sharesOfOthers: Int = 0,
        sharedByAccount: Boolean = false,
    ) {
        val leaf = database.grow(body = body, treeId = ANOTHER_ID)
        database.likes.start(leaf = leaf, likesOfOthers = likesOfOthers, likedByAccount = likedByAccount)
        database.shares.start(leaf = leaf, sharesOfOthers = sharesOfOthers, sharedByAccount = sharedByAccount)
    }

    fun replyFromAnotherTree(
        body: String,
        to: String,
    ) {
        database.grow(body = body, treeId = ANOTHER_ID, repliedLeafId = idOf(database.leaves.first { bodyOf(it) == to }))
    }

    fun shareFromFollowedTree(
        body: String,
        handle: String,
    ) {
        database.profiles.plantSharingTree(id = SHARING_ID, handle = handle)
        database.follows.follow(followerId = ACCOUNT_ID, followedId = SHARING_ID)
        database.shares.share(treeId = SHARING_ID, leaf = database.leaves.first { bodyOf(it) == body })
    }

    fun plantAccountTree(
        name: String,
        handle: String,
    ) {
        database.profiles.plantAccountTree(name = name, handle = handle)
    }

    fun plantAnotherTree(
        handle: String,
        followedByAccount: Boolean = false,
        followingAccount: Boolean = false,
    ) {
        database.profiles.plantAnotherTree(handle = handle)
        if (followedByAccount) {
            database.follows.follow(followerId = ACCOUNT_ID, followedId = ANOTHER_ID)
        }
        if (followingAccount) {
            database.follows.follow(followerId = ANOTHER_ID, followedId = ACCOUNT_ID)
        }
    }

    fun signUpTokenFor(email: String): String {
        val payload = buildJsonObject { put("email", email) }.toString().encodeToByteArray()
        return Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(payload) + ".fake-signature"
    }

    private fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
        val path = request.url.encodedPath
        return when {
            !reachable -> {
                json(HttpStatusCode.ServiceUnavailable, buildJsonObject { put("message", "Supabase is unreachable") })
            }

            path.startsWith("/auth/v1/") -> {
                handleAuth(request, path.removePrefix("/auth/v1/"))
            }

            path.startsWith("/rest/v1/") -> {
                with(database) { respondTo(request = request, table = path.removePrefix("/rest/v1/")) }
            }

            path == "/functions/v1/send-link" -> {
                linksSentTo.add(jsonBody(request).getValue("email").jsonPrimitive.content)
                json(HttpStatusCode.OK, buildJsonObject {})
            }

            path == "/functions/v1/create-account" -> {
                createAccount(request)
            }

            else -> {
                notFound(path)
            }
        }
    }

    private fun MockRequestHandleScope.handleAuth(
        request: HttpRequestData,
        endpoint: String,
    ): HttpResponseData =
        when (request.method to endpoint) {
            HttpMethod.Post to "signup" -> {
                json(HttpStatusCode.OK, session())
            }

            HttpMethod.Post to "verify" -> {
                verify(jsonBody(request).getValue("token_hash").jsonPrimitive.content)
            }

            HttpMethod.Get to "user" -> {
                json(HttpStatusCode.OK, account(checkNotNull(accountEmail)))
            }

            HttpMethod.Post to "logout" -> {
                respond(content = "", status = HttpStatusCode.NoContent)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun MockRequestHandleScope.createAccount(request: HttpRequestData): HttpResponseData {
        val asked = jsonBody(request)
        val handle = asked.getValue("handle").jsonPrimitive.content
        return when {
            signUpLinksExpired -> {
                json(HttpStatusCode.Gone, buildJsonObject { put("error", "link_expired") })
            }

            !database.profiles.isFree(handle) -> {
                json(HttpStatusCode.Conflict, buildJsonObject { put("error", "handle_taken") })
            }

            else -> {
                accountEmail = emailIn(asked.getValue("token").jsonPrimitive.content)
                plantAccountTree(name = asked.getValue("name").jsonPrimitive.content, handle = handle)
                json(HttpStatusCode.OK, buildJsonObject { put("token_hash", SIGN_UP_TOKEN_HASH) })
            }
        }
    }

    private fun MockRequestHandleScope.verify(tokenHash: String): HttpResponseData {
        val email = accountEmail
        return if (email != null && tokenHash in listOf(SIGN_IN_TOKEN_HASH, SIGN_UP_TOKEN_HASH)) {
            json(HttpStatusCode.OK, accountSession(email))
        } else {
            json(
                HttpStatusCode.Forbidden,
                buildJsonObject {
                    put("error_code", "otp_expired")
                    put("msg", "Email link is invalid or has expired")
                },
            )
        }
    }

    companion object {
        const val SIGN_IN_TOKEN_HASH = "fake-sign-in-token-hash"
    }
}

private const val SIGN_UP_TOKEN_HASH = "fake-sign-up-token-hash"
private const val TREE_ID = "11111111-1111-1111-1111-111111111111"
private const val ACCOUNT_ID = "22222222-2222-2222-2222-222222222222"
private const val ANOTHER_ID = "33333333-3333-3333-3333-333333333333"
private const val SHARING_ID = "44444444-4444-4444-4444-444444444444"
private const val ACCOUNT_TOKEN = "fake-account-token"
private const val SESSION_SECONDS = 3600

private class FakeDatabase {
    val leaves = mutableListOf<JsonObject>()
    val follows = FakeFollows(accountId = ACCOUNT_ID)
    val profiles = FakeProfiles(accountId = ACCOUNT_ID, anotherId = ANOTHER_ID, follows = follows)
    val likes = FakeLikes(accountId = ACCOUNT_ID)
    val shares = FakeShares(accountId = ACCOUNT_ID)
    val pushNotifications = FakePushNotifications()

    val handlesFollowedByAccount: List<String>
        get() =
            follows.idsFollowedByAccount.map {
                profiles
                    .withId(it)
                    .getValue("handle")
                    .jsonPrimitive.content
            }

    fun grow(
        body: String,
        treeId: String,
        repliedLeafId: String? = null,
    ): JsonObject {
        val leaf =
            buildJsonObject {
                put("id", "leaf-${leaves.size + 1}")
                put("tree_id", treeId)
                put("replied_leaf_id", repliedLeafId)
                put("body", body)
                put(
                    "grown_at",
                    Clock.System
                        .now()
                        .toString()
                        .replace("Z", "+00:00"),
                )
            }
        leaves.add(0, leaf)
        return leaf
    }

    fun repliesGrownBy(treeId: String): List<JsonObject> =
        leaves.filter { it.getValue("tree_id").jsonPrimitive.content == treeId && repliedLeafIdOf(it) != null }

    fun MockRequestHandleScope.respondTo(
        request: HttpRequestData,
        table: String,
    ): HttpResponseData =
        when (table) {
            "leaves" -> {
                respondToLeaves(request)
            }

            "followed_leaves" -> {
                val followed = follows.leavesFollowedByAccount(leaves = leaves.filter { repliedLeafIdOf(it) == null })
                json(HttpStatusCode.OK, JsonArray(followed.map { withReactions(leaf = it, request = request) }))
            }

            "likes" -> {
                with(likes) { respondTo(request = request, leaves = leaves, embedded = ::embeddedLeaf) }
            }

            "shares" -> {
                with(shares) { respondTo(request = request, leaves = leaves, embedded = ::embeddedLeaf) }
            }

            "followed_shares" -> {
                val followed = shares.sharesOf(treeIds = follows.idsFollowedByAccount)
                json(HttpStatusCode.OK, shares.sharesWithLeaves(shares = followed, leaves = leaves) { embeddedLeaf(it, request) })
            }

            "profiles" -> {
                with(profiles) { respondTo(request) }
            }

            "follows" -> {
                with(follows) { respondTo(request = request, profileWithId = profiles::withId) }
            }

            else -> {
                with(pushNotifications) { respondTo(request = request, table = table) }
            }
        }

    private fun MockRequestHandleScope.respondToLeaves(request: HttpRequestData): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                val found = leaves.filter { leaf -> listOf("id", "tree_id", "replied_leaf_id").all { leaf.matches(request, it) } }
                json(HttpStatusCode.OK, JsonArray(found.map { withReactions(leaf = it, request = request) }))
            }

            HttpMethod.Post -> {
                val asked = jsonBody(request)
                val grown =
                    grow(
                        body = asked.getValue("body").jsonPrimitive.content,
                        treeId = if (request.headers[HttpHeaders.Authorization] == "Bearer $ACCOUNT_TOKEN") ACCOUNT_ID else TREE_ID,
                        repliedLeafId = repliedLeafIdOf(asked),
                    )
                json(HttpStatusCode.Created, JsonArray(listOf(grown)))
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun withReactions(
        leaf: JsonObject,
        request: HttpRequestData,
        path: String = "",
    ): JsonObject =
        withReplies(
            leaf =
                shares.withShares(
                    leaf = likes.withLikes(leaf = leaf, request = request, viewerCondition = "${path}viewer_likes.tree_id"),
                    request = request,
                    viewerCondition = "${path}viewer_shares.tree_id",
                ),
            viewerId = request.url.parameters["${path}viewer_replies.tree_id"]?.removePrefix("eq."),
        )

    private fun withReplies(
        leaf: JsonObject,
        viewerId: String?,
    ): JsonObject {
        val replies = leaves.filter { repliedLeafIdOf(it) == idOf(leaf) }
        val repliedLeaf = leaves.firstOrNull { idOf(it) == repliedLeafIdOf(leaf) }
        return buildJsonObject {
            leaf.forEach { (column, value) -> put(column, value) }
            putJsonArray("reply_counts") {
                add(buildJsonObject { put("count", replies.size) })
            }
            putJsonArray("viewer_replies") {
                replies.filter { it.getValue("tree_id").jsonPrimitive.content == viewerId }.forEach { reply ->
                    add(buildJsonObject { put("id", idOf(reply)) })
                }
            }
            if (repliedLeaf != null) {
                putJsonObject("replied_leaf") {
                    put("id", idOf(repliedLeaf))
                    put("tree_id", repliedLeaf.getValue("tree_id"))
                }
            }
        }
    }

    private fun embeddedLeaf(
        leaf: JsonObject,
        request: HttpRequestData,
    ): JsonObject = withReactions(leaf = leaf, request = request, path = "leaf.")
}

private fun emailIn(token: String): String {
    val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).decode(token.substringBefore("."))
    return Json
        .parseToJsonElement(payload.decodeToString())
        .jsonObject
        .getValue("email")
        .jsonPrimitive.content
}

private fun session(): JsonObject =
    buildJsonObject {
        put("access_token", "fake-access-token")
        put("refresh_token", "fake-refresh-token")
        put("token_type", "bearer")
        put("expires_in", SESSION_SECONDS)
        putJsonObject("user") {
            put("id", TREE_ID)
            put("aud", "authenticated")
            put("role", "authenticated")
            put("is_anonymous", true)
            putJsonObject("app_metadata") {}
            putJsonObject("user_metadata") {}
            putJsonArray("identities") {}
        }
    }

private fun accountSession(email: String): JsonObject =
    buildJsonObject {
        put("access_token", ACCOUNT_TOKEN)
        put("refresh_token", "fake-account-refresh-token")
        put("token_type", "bearer")
        put("expires_in", SESSION_SECONDS)
        put("user", account(email))
    }

private fun account(email: String): JsonObject =
    buildJsonObject {
        put("id", ACCOUNT_ID)
        put("aud", "authenticated")
        put("role", "authenticated")
        put("email", email)
        put("is_anonymous", false)
        putJsonObject("app_metadata") {}
        putJsonObject("user_metadata") {}
        putJsonArray("identities") {}
    }

private data class FakeFollow(
    val followerId: String,
    val followedId: String,
)

private class FakeFollows(
    private val accountId: String,
) {
    private val follows = mutableListOf<FakeFollow>()

    val idsFollowedByAccount: List<String>
        get() = follows.filter { it.followerId == accountId }.map { it.followedId }

    fun leavesFollowedByAccount(leaves: List<JsonObject>): List<JsonObject> =
        leaves.filter { it.getValue("tree_id").jsonPrimitive.content in idsFollowedByAccount }

    fun follow(
        followerId: String,
        followedId: String,
    ) {
        follows.add(0, FakeFollow(followerId = followerId, followedId = followedId))
    }

    fun countsOf(treeId: String): JsonObject =
        buildJsonObject {
            putJsonArray("following") {
                add(buildJsonObject { put("count", follows.count { it.followerId == treeId }) })
            }
            putJsonArray("followers") {
                add(buildJsonObject { put("count", follows.count { it.followedId == treeId }) })
            }
        }

    fun MockRequestHandleScope.respondTo(
        request: HttpRequestData,
        profileWithId: (String) -> JsonObject,
    ): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                val found =
                    followsAskedFor(request).map { follow ->
                        buildJsonObject {
                            put("follower", profileWithId(follow.followerId))
                            put("followed", profileWithId(follow.followedId))
                        }
                    }
                json(HttpStatusCode.OK, JsonArray(found))
            }

            HttpMethod.Post -> {
                follow(followerId = accountId, followedId = jsonBody(request).getValue("followed_id").jsonPrimitive.content)
                respond(content = "", status = HttpStatusCode.Created)
            }

            HttpMethod.Delete -> {
                follows.removeAll(followsAskedFor(request))
                respond(content = "", status = HttpStatusCode.NoContent)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun followsAskedFor(request: HttpRequestData): List<FakeFollow> {
        val followerId = request.url.parameters["follower_id"]?.removePrefix("eq.")
        val followedId = request.url.parameters["followed_id"]?.removePrefix("eq.")
        return follows.filter { follow ->
            (followerId == null || follow.followerId == followerId) && (followedId == null || follow.followedId == followedId)
        }
    }
}

private class FakeProfiles(
    private val accountId: String,
    private val anotherId: String,
    private val follows: FakeFollows,
) {
    private val profiles = mutableListOf<JsonObject>()

    fun withId(id: String): JsonObject = profiles.first { idOf(it) == id }

    fun plantAccountTree(
        name: String,
        handle: String,
    ) {
        profiles.add(profile(id = accountId, name = name, handle = handle))
    }

    fun plantAnotherTree(handle: String) {
        profiles.add(profile(id = anotherId, name = handle, handle = handle))
    }

    fun plantSharingTree(
        id: String,
        handle: String,
    ) {
        profiles.add(profile(id = id, name = handle, handle = handle))
    }

    fun isFree(handle: String): Boolean = profiles.none { handleOf(it).equals(handle, ignoreCase = true) }

    fun MockRequestHandleScope.respondTo(request: HttpRequestData): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                val found =
                    profiles
                        .filter { it.matches(request, "id") && it.matches(request, "handle") }
                        .filterNot { "my_follow" in request.url.parameters && idOf(it) in follows.idsFollowedByAccount }
                val asksForCounts = "count" in request.url.parameters["select"].orEmpty()
                json(HttpStatusCode.OK, JsonArray(if (asksForCounts) found.map { follows.countsOf(treeId = idOf(it)) } else found))
            }

            HttpMethod.Patch -> {
                edit(request)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun MockRequestHandleScope.edit(request: HttpRequestData): HttpResponseData {
        val asked = jsonBody(request)
        val edited = profiles.filter { it.matches(request, "id") }
        val others = profiles - edited.toSet()
        val handle = asked.getValue("handle").jsonPrimitive.content
        return if (others.any { handleOf(it).equals(handle, ignoreCase = true) }) {
            json(HttpStatusCode.Conflict, buildJsonObject { put("code", "23505") })
        } else {
            val saved = edited.map { JsonObject(it + asked) }
            profiles.clear()
            profiles.addAll(others + saved)
            json(HttpStatusCode.OK, JsonArray(saved))
        }
    }

    private fun handleOf(profile: JsonObject): String = profile.getValue("handle").jsonPrimitive.content

    private fun profile(
        id: String,
        name: String,
        handle: String,
    ): JsonObject =
        buildJsonObject {
            put("id", id)
            put("handle", handle)
            put("name", name)
            put("planted_at", "2026-12-06T07:00:00+00:00")
        }
}

private class FakeLikes(
    private val accountId: String,
) {
    private val idsLikedByAccount = mutableListOf<String>()
    private val likesOfOthersByLeafId = mutableMapOf<String, Int>()

    fun start(
        leaf: JsonObject,
        likesOfOthers: Int,
        likedByAccount: Boolean,
    ) {
        likesOfOthersByLeafId[idOf(leaf)] = likesOfOthers
        if (likedByAccount) {
            idsLikedByAccount.add(0, idOf(leaf))
        }
    }

    fun leavesLikedByAccount(leaves: List<JsonObject>): List<JsonObject> =
        idsLikedByAccount.map { likedId -> leaves.first { idOf(it) == likedId } }

    fun withLikes(
        leaf: JsonObject,
        request: HttpRequestData,
        viewerCondition: String,
    ): JsonObject {
        val id = idOf(leaf)
        val likedByAccount = id in idsLikedByAccount
        val viewedByAccount = request.url.parameters[viewerCondition] == "eq.$accountId"
        return buildJsonObject {
            leaf.forEach { (column, value) -> put(column, value) }
            putJsonArray("like_counts") {
                add(buildJsonObject { put("count", (likesOfOthersByLeafId[id] ?: 0) + (if (likedByAccount) 1 else 0)) })
            }
            putJsonArray("viewer_likes") {
                if (likedByAccount && viewedByAccount) {
                    add(buildJsonObject { put("leaf_id", id) })
                }
            }
        }
    }

    fun MockRequestHandleScope.respondTo(
        request: HttpRequestData,
        leaves: List<JsonObject>,
        embedded: (JsonObject, HttpRequestData) -> JsonObject,
    ): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                val askedForAccount = request.url.parameters["tree_id"] == "eq.$accountId"
                val liked = if (askedForAccount) leavesLikedByAccount(leaves) else emptyList()
                json(
                    HttpStatusCode.OK,
                    JsonArray(
                        liked.map { leaf ->
                            buildJsonObject {
                                put("leaf", embedded(leaf, request))
                            }
                        },
                    ),
                )
            }

            HttpMethod.Post -> {
                idsLikedByAccount.add(0, jsonBody(request).getValue("leaf_id").jsonPrimitive.content)
                respond(content = "", status = HttpStatusCode.Created)
            }

            HttpMethod.Delete -> {
                idsLikedByAccount.remove(request.url.parameters["leaf_id"]?.removePrefix("eq."))
                respond(content = "", status = HttpStatusCode.NoContent)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }
}

private data class FakeShare(
    val treeId: String,
    val leafId: String,
    val sharedAt: String,
)

private class FakeShares(
    private val accountId: String,
) {
    private val shares = mutableListOf<FakeShare>()
    private val uncountedSharesByLeafId = mutableMapOf<String, Int>()

    fun start(
        leaf: JsonObject,
        sharesOfOthers: Int,
        sharedByAccount: Boolean,
    ) {
        uncountedSharesByLeafId[idOf(leaf)] = sharesOfOthers
        if (sharedByAccount) {
            share(treeId = accountId, leaf = leaf)
        }
    }

    fun share(
        treeId: String,
        leaf: JsonObject,
    ) {
        add(treeId = treeId, leafId = idOf(leaf))
    }

    fun sharesOf(treeIds: List<String>): List<FakeShare> = shares.filter { it.treeId in treeIds }

    fun leavesSharedBy(
        treeId: String,
        leaves: List<JsonObject>,
    ): List<JsonObject> = sharesOf(treeIds = listOf(treeId)).map { share -> leaves.first { idOf(it) == share.leafId } }

    fun withShares(
        leaf: JsonObject,
        request: HttpRequestData,
        viewerCondition: String,
    ): JsonObject {
        val id = idOf(leaf)
        val sharesOfLeaf = shares.filter { it.leafId == id }
        val viewerId = request.url.parameters[viewerCondition]?.removePrefix("eq.")
        return buildJsonObject {
            leaf.forEach { (column, value) -> put(column, value) }
            putJsonArray("share_counts") {
                add(buildJsonObject { put("count", (uncountedSharesByLeafId[id] ?: 0) + sharesOfLeaf.size) })
            }
            putJsonArray("viewer_shares") {
                if (sharesOfLeaf.any { it.treeId == viewerId }) {
                    add(buildJsonObject { put("leaf_id", id) })
                }
            }
        }
    }

    fun sharesWithLeaves(
        shares: List<FakeShare>,
        leaves: List<JsonObject>,
        embedded: (JsonObject) -> JsonObject,
    ): JsonArray =
        JsonArray(
            shares.map { share ->
                buildJsonObject {
                    put("tree_id", share.treeId)
                    put("shared_at", share.sharedAt)
                    put("leaf", embedded(leaves.first { idOf(it) == share.leafId }))
                }
            },
        )

    fun MockRequestHandleScope.respondTo(
        request: HttpRequestData,
        leaves: List<JsonObject>,
        embedded: (JsonObject, HttpRequestData) -> JsonObject,
    ): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                val asked = sharesOf(treeIds = listOfNotNull(request.url.parameters["tree_id"]?.removePrefix("eq.")))
                json(HttpStatusCode.OK, sharesWithLeaves(shares = asked, leaves = leaves) { embedded(it, request) })
            }

            HttpMethod.Post -> {
                add(treeId = accountId, leafId = jsonBody(request).getValue("leaf_id").jsonPrimitive.content)
                respond(content = "", status = HttpStatusCode.Created)
            }

            HttpMethod.Delete -> {
                val leafId = request.url.parameters["leaf_id"]?.removePrefix("eq.")
                shares.removeAll { it.treeId == accountId && it.leafId == leafId }
                respond(content = "", status = HttpStatusCode.NoContent)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun add(
        treeId: String,
        leafId: String,
    ) {
        shares.add(0, FakeShare(treeId = treeId, leafId = leafId, sharedAt = Clock.System.now().toString()))
    }
}

private class FakePushNotifications {
    private val subscriptions = mutableListOf<JsonObject>()
    private var topics: JsonObject? = null

    val endpointsSubscribedByAccount: List<String>
        get() = subscriptions.map { it.getValue("endpoint").jsonPrimitive.content }

    fun MockRequestHandleScope.respondTo(
        request: HttpRequestData,
        table: String,
    ): HttpResponseData =
        when (table) {
            "push_subscriptions" -> respondToSubscriptions(request)
            "push_topics" -> respondToTopics(request)
            else -> notFound(request.url.encodedPath)
        }

    private fun MockRequestHandleScope.respondToSubscriptions(request: HttpRequestData): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                json(HttpStatusCode.OK, JsonArray(subscriptions))
            }

            HttpMethod.Post -> {
                subscriptions.add(jsonBody(request))
                respond(content = "", status = HttpStatusCode.Created)
            }

            HttpMethod.Delete -> {
                subscriptions.removeAll { it.matches(request, "endpoint") }
                respond(content = "", status = HttpStatusCode.NoContent)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun MockRequestHandleScope.respondToTopics(request: HttpRequestData): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                json(HttpStatusCode.OK, JsonArray(listOfNotNull(topics)))
            }

            HttpMethod.Post -> {
                topics = jsonBody(request)
                respond(content = "", status = HttpStatusCode.Created)
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }
}

private fun bodyOf(leaf: JsonObject): String = leaf.getValue("body").jsonPrimitive.content

private fun idOf(row: JsonObject): String = row.getValue("id").jsonPrimitive.content

private fun repliedLeafIdOf(leaf: JsonObject): String? = leaf["replied_leaf_id"]?.jsonPrimitive?.contentOrNull

private fun JsonObject.matches(
    request: HttpRequestData,
    column: String,
): Boolean {
    val value = getValue(column).jsonPrimitive.content
    return request.url.parameters.getAll(column).orEmpty().all { condition ->
        when (condition.substringBefore(".")) {
            "eq" -> value == condition.substringAfter(".")
            "neq" -> value != condition.substringAfter(".")
            "is" -> value == condition.substringAfter(".")
            "not" -> value != condition.substringAfter("not.is.")
            "in" -> value in condition.substringAfter("(").substringBefore(")").split(",")
            else -> error("The fake does not know the condition $condition")
        }
    }
}

private fun MockRequestHandleScope.notFound(path: String): HttpResponseData =
    json(HttpStatusCode.NotFound, buildJsonObject { put("message", "No route for $path") })

private fun jsonBody(request: HttpRequestData): JsonObject {
    val text = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
    val element = Json.parseToJsonElement(text)
    return if (element is JsonArray) element.first().jsonObject else element.jsonObject
}

private fun MockRequestHandleScope.json(
    status: HttpStatusCode,
    body: JsonElement,
): HttpResponseData =
    respond(
        content = body.toString(),
        status = status,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )
