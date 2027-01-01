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
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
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
class LikeTest {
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
    fun shouldLikeALeafInTheForest() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina", likesOfOthers = 2)
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNode(like).assertIsOff()

            // Act
            onNode(like).performClick()

            // Assert
            waitUntil(like and isOn())
            onNodeWithText("3").assertIsDisplayed()
            assertEquals(expected = listOf("Grown by Mina"), actual = supabase.leavesLikedByAccount)
        }

    @Test
    fun shouldUnlikeALeafLikedBeforeTheAppOpened() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina", likesOfOthers = 2, likedByAccount = true)
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(like and isOn())
            onNodeWithText("3").assertIsDisplayed()

            // Act
            onNode(like).performClick()

            // Assert
            waitUntil(like and isOff())
            onNodeWithText("2").assertIsDisplayed()
            assertEquals(expected = emptyList(), actual = supabase.leavesLikedByAccount)
        }

    @Test
    fun shouldKeepALikeGivenOnTheLeafPageWhenBackInTheForest() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("now").performClick()
            waitUntil(hasText("Likes"))
            onNode(like).performClick()
            waitUntil(like and isOn())

            // Act
            onNodeWithContentDescription("Back").performClick()

            // Assert
            waitUntil(hasText("Leaves from the Trees you follow"))
            waitUntil(like and isOn())
            onNodeWithText("1").assertIsDisplayed()
        }

    @Test
    fun shouldListLikedLeavesOnMyTree() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            supabase.growOnAnotherTree(body = "Grown by Mina", likedByAccount = true)
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Sign out"))
            onNodeWithText("My Tree").performClick()
            waitUntil(hasText("Likes"))

            // Act
            onNodeWithText("Likes").performClick()

            // Assert
            waitUntil(hasText("Grown by Mina"))
            onNode(like).assertIsOn()
        }

    @Test
    fun shouldKeepALeafUnlikedWhenLikingFails() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            supabase.reachable = false

            // Act
            onNode(like).performClick()

            // Assert
            waitUntil(hasText("Could not like. Try again."))
            onNode(like).assertIsOff()
            assertEquals(expected = emptyList(), actual = supabase.leavesLikedByAccount)
        }

    @Test
    fun shouldAskAGuestToSignInBeforeLiking() =
        runComposeUiTest {
            // Arrange
            supabase.grow("Grown before signing in")
            open(wide)
            waitUntil(hasText("Grown before signing in"))

            // Act
            onNode(like).performClick()

            // Assert
            waitUntil(hasText("Email"))
            assertEquals(expected = emptyList(), actual = supabase.leavesLikedByAccount)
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
        val like = hasContentDescription("Like") and isToggleable()
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
