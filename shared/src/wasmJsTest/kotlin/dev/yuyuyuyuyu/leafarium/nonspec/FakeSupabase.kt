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
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.io.encoding.Base64
import kotlin.time.Clock

class FakeSupabase {
    val leaves = mutableListOf<String>()
    val linksSentTo = mutableListOf<String>()
    var accountEmail: String? = null
    var reachable = true
    var signUpLinksExpired = false

    val client: SupabaseClient by lazy {
        createSupabaseClient("https://leafarium.test", "fake-publishable-key") {
            httpEngine = MockEngine { request -> handle(request) }
            install(Auth)
            install(Postgrest)
            install(Functions)
        }
    }

    private val rows = mutableListOf<JsonObject>()
    private val profiles = FakeProfiles(accountId = ACCOUNT_ID, anotherId = ANOTHER_ID)

    fun grow(body: String) {
        rows.add(0, row(body))
        leaves.add(body)
    }

    fun plantAccountTree(
        name: String,
        handle: String,
    ) {
        profiles.plantAccountTree(name = name, handle = handle)
    }

    fun plantAnotherTree(handle: String) {
        profiles.plantAnotherTree(handle = handle)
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

            path == "/rest/v1/leaves" -> {
                handleLeaves(request)
            }

            path == "/rest/v1/profiles" -> {
                with(profiles) { respondTo(request) }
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

            !profiles.isFree(handle) -> {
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

    private fun MockRequestHandleScope.handleLeaves(request: HttpRequestData): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                json(HttpStatusCode.OK, JsonArray(rows))
            }

            HttpMethod.Post -> {
                grow(jsonBody(request).getValue("body").jsonPrimitive.content)
                json(HttpStatusCode.Created, JsonArray(listOf(rows.first())))
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

    private fun row(body: String): JsonObject =
        buildJsonObject {
            put("id", "leaf-${rows.size + 1}")
            put("tree_id", TREE_ID)
            put("body", body)
            put(
                "grown_at",
                Clock.System
                    .now()
                    .toString()
                    .replace("Z", "+00:00"),
            )
        }

    companion object {
        const val SIGN_IN_TOKEN_HASH = "fake-sign-in-token-hash"
    }
}

private const val SIGN_UP_TOKEN_HASH = "fake-sign-up-token-hash"
private const val TREE_ID = "11111111-1111-1111-1111-111111111111"
private const val ACCOUNT_ID = "22222222-2222-2222-2222-222222222222"
private const val ANOTHER_ID = "33333333-3333-3333-3333-333333333333"
private const val SESSION_SECONDS = 3600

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
        put("access_token", "fake-account-token")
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

private class FakeProfiles(
    private val accountId: String,
    private val anotherId: String,
) {
    private val profiles = mutableListOf<JsonObject>()

    fun plantAccountTree(
        name: String,
        handle: String,
    ) {
        profiles.add(profile(id = accountId, name = name, handle = handle))
    }

    fun plantAnotherTree(handle: String) {
        profiles.add(profile(id = anotherId, name = handle, handle = handle))
    }

    fun isFree(handle: String): Boolean =
        profiles.none {
            it
                .getValue("handle")
                .jsonPrimitive.content
                .equals(handle, ignoreCase = true)
        }

    fun MockRequestHandleScope.respondTo(request: HttpRequestData): HttpResponseData =
        when (request.method) {
            HttpMethod.Get -> {
                val id = request.url.parameters["id"]?.removePrefix("eq.")
                json(HttpStatusCode.OK, JsonArray(profiles.filter { it.getValue("id").jsonPrimitive.content == id }))
            }

            else -> {
                notFound(request.url.encodedPath)
            }
        }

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
