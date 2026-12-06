package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.App
import io.github.jan.supabase.auth.auth
import kotlinx.browser.window
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class SessionTest {
    private val supabase = FakeSupabase()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
        replaceUrlHash("")
    }

    @AfterTest
    fun forgetSessionAndLink() {
        clearLocalStorage()
        replaceUrlHash("")
    }

    @Test
    fun shouldBeSignedInAfterFollowingTheEmailedLink() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("@tree"))
            onNodeWithText("Sign out").assertIsDisplayed()
            onNodeWithText("Sign in").assertDoesNotExist()
        }

    @Test
    fun shouldBeSignedInAfterFollowingTheEmailedLinkInABrowserThatVisitedBefore() =
        runComposeUiTest {
            // Arrange
            visitWithoutSigningIn()
            followEmailedLink(email = "tree@example.com")

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("Sign out"))
            onNodeWithText("Sign in").assertDoesNotExist()
        }

    @Test
    fun shouldOfferToSignInAgainAfterSigningOut() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            waitUntil(hasText("Sign out"))

            // Act
            onNodeWithText("Sign out").performClick()

            // Assert
            waitUntil(hasText("Sign in"))
            onNodeWithText("Sign out").assertDoesNotExist()
        }

    private suspend fun visitWithoutSigningIn() {
        FakeSupabase().client.auth.signInAnonymously()
    }

    private fun followEmailedLink(email: String) {
        supabase.accountEmail = email
        supabase.plantAccountTree(name = "Tree", handle = "tree")
        replaceUrlHash(
            "#access_token=fake-account-token&expires_in=3600&refresh_token=fake-account-refresh-token" +
                "&token_type=bearer&type=magiclink",
        )
    }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            Box(Modifier.requiredSize(size)) {
                App(supabase.client)
            }
        }
    }

    private suspend fun ComposeUiTest.waitUntil(matcher: SemanticsMatcher) {
        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) {
                while (onAllNodes(matcher).fetchSemanticsNodes().isEmpty()) {
                    delay(10.milliseconds)
                    awaitIdle()
                }
            }
        }
        onNode(matcher).assertIsDisplayed()
    }

    private companion object {
        val wide = DpSize(1024.dp, 768.dp)
        val compact = DpSize(400.dp, 768.dp)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrlHash(hash: String) {
    window.history.replaceState(null, "", window.location.pathname + window.location.search + hash)
}
