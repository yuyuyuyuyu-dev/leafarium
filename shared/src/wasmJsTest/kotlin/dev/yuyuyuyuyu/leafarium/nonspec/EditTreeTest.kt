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
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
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
class EditTreeTest {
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
    fun shouldShowTheNewNameAndHandleOnceSaved() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            startEditingMyTree()
            onNodeWithContentDescription("Name").performTextReplacement("Arisu Tachibana")
            onNodeWithContentDescription("Handle").performTextReplacement("arisu")

            // Act
            onNodeWithText("Save").performClick()

            // Assert
            waitUntil(hasText("@arisu"))
            waitUntil(isHeading() and hasText("Arisu Tachibana"))
            onNodeWithText("Save").assertDoesNotExist()
        }

    @Test
    fun shouldStartFromTheCurrentNameAndHandle() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)

            // Act
            startEditingMyTree()

            // Assert
            onNodeWithContentDescription("Name").assertTextEquals("Tree")
            onNodeWithContentDescription("Handle").assertTextContains("tree")
        }

    @Test
    fun shouldAskForAnotherHandleWhenTheNewOneIsTaken() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            followEmailedLink(email = "tree@example.com")
            open(compact)
            startEditingMyTree()
            onNodeWithContentDescription("Handle").performTextReplacement("MINA")

            // Act
            onNodeWithText("Save").performClick()

            // Assert
            waitUntil(hasText("That handle is taken. Try another one."))
        }

    @Test
    fun shouldAskForANameWhenItIsBlank() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            startEditingMyTree()
            onNodeWithContentDescription("Name").performTextReplacement(" ")

            // Act
            onNodeWithText("Save").performClick()

            // Assert
            waitUntil(hasText("Enter your name."))
        }

    @Test
    fun shouldSayWhenTheChangesCouldNotBeSaved() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            startEditingMyTree()
            supabase.reachable = false

            // Act
            onNodeWithText("Save").performClick()

            // Assert
            waitUntil(hasText("Your changes could not be saved. Try again."))
        }

    private suspend fun ComposeUiTest.startEditingMyTree() {
        waitUntil(hasContentDescription("Account"))
        onNodeWithText("My Tree").performClick()
        waitUntil(hasText("Edit Tree"))
        onNodeWithText("Edit Tree").performClick()
        waitUntil(hasText("Save"))
    }

    private fun followEmailedLink(email: String) {
        supabase.accountEmail = email
        supabase.plantAccountTree(name = "Tree", handle = "tree")
        replaceUrl("?sign_in=" + FakeSupabase.SIGN_IN_TOKEN_HASH)
    }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY_THAT_FITS_THE_COMPACT_LAYOUT)) {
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
        const val DENSITY_THAT_FITS_THE_COMPACT_LAYOUT = 0.75f
        val compact = DpSize(400.dp, 800.dp)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
