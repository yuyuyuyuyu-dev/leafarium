package dev.yuyuyuyuyu.leafarium.nonspec

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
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
import kotlin.time.Clock

class FakeSupabase {
    val leaves = mutableListOf<String>()
    var reachable = true

    val client: SupabaseClient =
        createSupabaseClient("https://leafarium.test", "fake-publishable-key") {
            httpEngine = MockEngine { request -> handle(request) }
            install(Auth)
            install(Postgrest)
        }

    private val rows = mutableListOf<JsonObject>()

    fun grow(body: String) {
        rows.add(0, row(body))
        leaves.add(body)
    }

    private fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
        val path = request.url.encodedPath
        return when {
            !reachable -> {
                json(HttpStatusCode.ServiceUnavailable, buildJsonObject { put("message", "Supabase is unreachable") })
            }

            path == "/auth/v1/signup" && request.method == HttpMethod.Post -> {
                json(HttpStatusCode.OK, session())
            }

            path == "/rest/v1/leaves" && request.method == HttpMethod.Get -> {
                json(HttpStatusCode.OK, JsonArray(rows))
            }

            path == "/rest/v1/leaves" && request.method == HttpMethod.Post -> {
                val body = newLeafBody(request)
                grow(body)
                json(HttpStatusCode.Created, JsonArray(listOf(rows.first())))
            }

            else -> {
                json(HttpStatusCode.NotFound, buildJsonObject { put("message", "No route for $path") })
            }
        }
    }

    private fun newLeafBody(request: HttpRequestData): String {
        val text = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
        val element = Json.parseToJsonElement(text)
        val leaf = if (element is JsonArray) element.first().jsonObject else element.jsonObject
        return leaf.getValue("body").jsonPrimitive.content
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

    private fun MockRequestHandleScope.json(
        status: HttpStatusCode,
        body: JsonElement,
    ): HttpResponseData =
        respond(
            content = body.toString(),
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )

    private companion object {
        const val TREE_ID = "11111111-1111-1111-1111-111111111111"
        const val SESSION_SECONDS = 3600
    }
}
