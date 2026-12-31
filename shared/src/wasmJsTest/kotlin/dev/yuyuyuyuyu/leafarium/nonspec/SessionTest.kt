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
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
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
    private val pushDevice = FakePushDevice()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
        replaceUrl("")
    }

    @AfterTest
    fun forgetSessionAndLink() {
        clearLocalStorage()
        replaceUrl("")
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
            waitUntil(hasContentDescription("Account"))
            onNodeWithContentDescription("Account").performClick()
            waitUntil(hasText("Sign out"))

            // Act
            onNodeWithText("Sign out").performClick()

            // Assert
            waitUntil(hasText("Sign in"))
            onNodeWithContentDescription("Account").assertDoesNotExist()
        }

    @Test
    fun shouldAskForTheEmailAgainWhenTheSignInLinkHasExpired() =
        runComposeUiTest {
            // Arrange
            replaceUrl("?sign_in=used-token-hash")

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("That link has expired or was already used. Enter your email to get a new one."))
            onNodeWithText("Sign out").assertDoesNotExist()
        }

    private suspend fun visitWithoutSigningIn() {
        FakeSupabase().client.auth.signInAnonymously()
    }

    private fun followEmailedLink(email: String) {
        supabase.accountEmail = email
        supabase.plantAccountTree(name = "Tree", handle = "tree")
        replaceUrl("?sign_in=" + FakeSupabase.SIGN_IN_TOKEN_HASH)
    }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            Box(Modifier.requiredSize(size)) {
                App(supabase = supabase.client, pushDevice = pushDevice)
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

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
