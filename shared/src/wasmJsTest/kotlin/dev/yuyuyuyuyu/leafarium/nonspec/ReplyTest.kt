package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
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
class ReplyTest {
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
    fun shouldShowAReplyUnderTheLeafItRepliesTo() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("Grown by Mina").performClick()
            waitUntil(replyField)

            // Act
            onNode(replyField).performTextInput("Lovely Leaf")
            onNodeWithText("Reply").performClick()

            // Assert
            waitUntil(hasText("Lovely Leaf") and !hasSetTextAction())
            onNodeWithText("1").assertIsDisplayed()
            assertEquals(expected = listOf("Lovely Leaf"), actual = supabase.repliesGrownByAccount)
        }

    @Test
    fun shouldReplyWithCommandEnter() =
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

            // Act
            onNode(replyField).performKeyInput {
                withKeyDown(Key.MetaLeft) { pressKey(Key.Enter) }
            }

            // Assert
            waitUntil(hasText("Lovely Leaf") and !hasSetTextAction())
            assertEquals(expected = listOf("Lovely Leaf"), actual = supabase.repliesGrownByAccount)
        }

    @Test
    fun shouldCountAReplyOnceWhenTheLeafIsOpenedAgain() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            supabase.replyFromAnotherTree(body = "Mina adds more", to = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("Grown by Mina").performClick()
            waitUntil(replyField)
            onNode(replyField).performTextInput("Lovely Leaf")
            onNodeWithText("Reply").performClick()
            waitUntil(hasText("2"))

            // Act
            onNodeWithContentDescription("Back").performClick()
            waitUntil(hasText("Leaves from the Trees you follow"))
            waitUntil(hasText("2"))
            onNodeWithText("Grown by Mina").performClick()

            // Assert
            waitUntil(hasText("Mina adds more"))
            waitUntil(hasText("Lovely Leaf"))
            onNodeWithText("2").assertIsDisplayed()
        }

    @Test
    fun shouldKeepTheDraftWhenTheReplyCannotBePosted() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina", followedByAccount = true)
            supabase.growOnAnotherTree(body = "Grown by Mina")
            followEmailedLink(email = "tree@example.com")
            open(wide)
            waitUntil(hasText("Grown by Mina"))
            onNodeWithText("Grown by Mina").performClick()
            waitUntil(replyField)
            supabase.reachable = false

            // Act
            onNode(replyField).performTextInput("Not yet")
            onNodeWithText("Reply").performClick()

            // Assert
            waitUntil(hasText("Your reply could not be posted. Try again."))
            onNode(replyField and hasText("Not yet")).assertIsDisplayed()
            assertEquals(expected = emptyList(), actual = supabase.repliesGrownByAccount)
        }

    @Test
    fun shouldAskAGuestToSignInBeforeReplying() =
        runComposeUiTest {
            // Arrange
            supabase.grow("Grown before signing in")
            open(wide)
            waitUntil(hasText("Grown before signing in"))
            onNodeWithText("Grown before signing in").performClick()
            waitUntil(hasText("Sign in to reply"))

            // Act
            onNodeWithText("Sign in to reply").performClick()

            // Assert
            waitUntil(hasText("Email"))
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
