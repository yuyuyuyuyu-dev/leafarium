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
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
class RepliedLeafTest {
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
    fun shouldKeepRepliesOutOfTheForest() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            supabase.replyFromAnotherTree(body = "Mina adds more", to = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("Mina adds more").assertDoesNotExist()
        }

    @Test
    fun shouldListMyRepliesOnMyTreeApartFromMyLeaves() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("Grown by Mina").performClick()
            waitUntil(replyField)
            onNode(replyField).performTextInput("Lovely Leaf")
            onNodeWithText("Reply").performClick()
            waitUntil(hasText("Lovely Leaf") and !hasSetTextAction())
            onNodeWithText("My Tree").performClick()
            waitUntil(hasText("No leaves here yet."))

            // Act
            onNodeWithText("Replies").performClick()

            // Assert
            waitUntil(hasText("Lovely Leaf"))
            onNodeWithText("In reply to @mina").assertIsDisplayed()
        }

    @Test
    fun shouldOpenTheRepliedLeafFromAReply() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            supabase.replyFromAnotherTree(body = "Mina adds more", to = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("Grown by Mina").performClick()
            waitUntil(hasText("Mina adds more"))
            onNodeWithText("Mina adds more").performClick()
            waitUntil(hasText("In reply to @mina"))
            onNodeWithText("Grown by Mina").assertDoesNotExist()

            // Act
            onNodeWithText("In reply to @mina").performClick()

            // Assert
            waitUntil(hasText("Grown by Mina"))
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
        val replyField = hasContentDescription("Grow a reply") and hasSetTextAction()
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
