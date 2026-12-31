package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class SharedLeafTest {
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
    fun shouldPutALeafOnMyTreeOnceItIsShared() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNode(share).performClick()
            waitUntil(share and isOn())

            // Act
            onNodeWithText("My Tree").performClick()

            // Assert
            waitUntil(hasText("Shared by Tree"))
            waitUntil(hasText("Grown by Mina"))
        }

    @Test
    fun shouldRemoveALeafFromMyTreeOnceItIsUnshared() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            supabase.growOnAnotherTree(body = "Grown by Mina", sharedByAccount = true)
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Sign out"))
            onNodeWithText("My Tree").performClick()
            waitUntil(hasText("Grown by Mina"))

            // Act
            onNode(share).performClick()

            // Assert
            waitUntil(hasText("No leaves here yet."))
            onNodeWithText("Grown by Mina").assertDoesNotExist()
        }

    @Test
    fun shouldShowALeafSharedByAFollowedTreeInTheForest() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            supabase.growOnAnotherTree(body = "Grown by Mina")
            supabase.shareFromFollowedTree(body = "Grown by Mina", handle = "sora")
            followEmailedLink(email = "tree@example.com")

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("Shared by sora"))
            waitUntil(hasText("Grown by Mina"))
        }

    @Test
    fun shouldShowALeafOnceWhenItsTreeAndItsSharerAreBothFollowed() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            supabase.shareFromFollowedTree(body = "Grown by Mina", handle = "sora")
            followEmailedLink(email = "tree@example.com")

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("Shared by sora"))
            waitUntil(hasText("Grown by Mina"))
            onAllNodesWithText("Grown by Mina").assertCountEquals(1)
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
        val share = hasContentDescription("Share to your Tree") and isToggleable()
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
