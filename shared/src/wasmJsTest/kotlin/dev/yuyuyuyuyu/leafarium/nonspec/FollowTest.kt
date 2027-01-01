package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.App
import kotlinx.browser.window
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class FollowTest {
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
    fun shouldFollowATreeFromTheTreesToFollow() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Sign out"))
            waitUntil(hasText("Follow"))

            // Act
            onNodeWithText("Follow").performClick()

            // Assert
            waitUntil(hasText("Trees you follow"))
            onNodeWithText("Following").assertIsDisplayed()
            onNodeWithText("Trees to follow").assertDoesNotExist()
            assertEquals(expected = listOf("mina"), actual = supabase.handlesFollowedByAccount)
        }

    @Test
    fun shouldUnfollowATreeFollowedBeforeTheAppOpened() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Trees you follow"))

            // Act
            onNodeWithText("Following").performClick()

            // Assert
            waitUntil(hasText("Trees to follow"))
            onNodeWithText("Follow").assertIsDisplayed()
            onNodeWithText("Trees you follow").assertDoesNotExist()
            assertEquals(expected = emptyList(), actual = supabase.handlesFollowedByAccount)
        }

    @Test
    fun shouldCountAFollowerOnTheTreeThatWasFollowed() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Sign out"))
            waitUntil(hasText("@mina"))
            onNodeWithText("@mina").performClick()
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("1").assertDoesNotExist()

            // Act
            onAllNodesWithText("Follow").onFirst().performClick()

            // Assert
            waitUntil(hasText("1"))
            onNodeWithText("Followers").assertIsDisplayed()
        }

    @Test
    fun shouldKeepTheTreeUnfollowedWhenFollowingFails() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Sign out"))
            waitUntil(hasText("Follow"))
            supabase.reachable = false

            // Act
            onNodeWithText("Follow").performClick()

            // Assert
            waitUntil(hasText("Could not follow. Try again."))
            onNodeWithText("Follow").assertIsDisplayed()
            assertEquals(expected = emptyList(), actual = supabase.handlesFollowedByAccount)
        }

    @Test
    fun shouldAskAGuestToSignInBeforeFollowing() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            open(wide)
            waitUntil(hasText("Follow"))

            // Act
            onNodeWithText("Follow").performClick()

            // Assert
            waitUntil(hasText("Email"))
            assertEquals(expected = emptyList(), actual = supabase.handlesFollowedByAccount)
        }

    private fun followEmailedLink(email: String) {
        supabase.accountEmail = email
        supabase.plantAccountTree(name = "Tree", handle = "tree")
        replaceUrl("?sign_in=" + FakeSupabase.SIGN_IN_TOKEN_HASH)
    }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY_THAT_FITS_THE_WIDE_LAYOUT)) {
                Box(Modifier.requiredSize(size)) {
                    App(supabase = supabase.client, pushDevice = pushDevice)
                }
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
        const val DENSITY_THAT_FITS_THE_WIDE_LAYOUT = 0.75f
        val wide = DpSize(1280.dp, 900.dp)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
