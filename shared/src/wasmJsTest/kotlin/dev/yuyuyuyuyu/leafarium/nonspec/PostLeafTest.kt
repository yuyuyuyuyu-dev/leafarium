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
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.App
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class PostLeafTest {
    private val supabase = FakeSupabase()
    private val pushDevice = FakePushDevice()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
    }

    @Test
    fun shouldShowALeafPostedFromTheForest() =
        runComposeUiTest {
            // Arrange
            open(wide)

            // Act
            onNodeWithContentDescription("What is growing on your Tree?").performTextInput("My first Leaf")
            onNodeWithText("Post Leaf").performClick()

            // Assert
            waitUntilShown("My first Leaf")
            assertEquals(expected = listOf("My first Leaf"), actual = supabase.leaves)
        }

    @Test
    fun shouldPreviewTheDraftInTheForest() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithContentDescription("What is growing on your Tree?").performTextInput("Growing **slowly**")

            // Act
            onNodeWithText("Preview").performClick()

            // Assert
            waitUntilShown("Growing slowly")
            assertEquals(expected = emptyList(), actual = supabase.leaves)
        }

    @Test
    fun shouldShowALeafPostedFromTheNewLeafDialog() =
        runComposeUiTest {
            // Arrange
            open(compact)

            // Act
            onNodeWithContentDescription("New Leaf").performClick()
            onNodeWithContentDescription("Write your Leaf in Markdown").performTextInput("Written in the dialog")
            onNodeWithText("Post Leaf").performClick()

            // Assert
            waitUntilShown("Written in the dialog")
            onNodeWithText("Write your Leaf in Markdown").assertDoesNotExist()
            assertEquals(expected = listOf("Written in the dialog"), actual = supabase.leaves)
        }

    @Test
    fun shouldShowLeavesPostedBeforeTheAppOpened() =
        runComposeUiTest {
            // Arrange
            supabase.grow("Grown yesterday")

            // Act
            open(wide)

            // Assert
            waitUntilShown("Grown yesterday")
        }

    @Test
    fun shouldKeepTheDraftWhenTheLeafCannotBePosted() =
        runComposeUiTest {
            // Arrange
            open(wide)
            supabase.reachable = false

            // Act
            onNodeWithContentDescription("What is growing on your Tree?").performTextInput("Not yet")
            onNodeWithText("Post Leaf").performClick()

            // Assert
            waitUntilShown("Your Leaf could not be posted. Try again.")
            onNode(hasSetTextAction() and hasText("Not yet")).assertIsDisplayed()
            assertEquals(expected = emptyList(), actual = supabase.leaves)
        }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            Box(Modifier.requiredSize(size)) {
                App(supabase = supabase.client, pushDevice = pushDevice)
            }
        }
    }

    private suspend fun ComposeUiTest.waitUntilShown(text: String) {
        val shown =
            SemanticsMatcher("shows \"$text\"") { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .any { it.text == text }
            }
        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) {
                while (onAllNodes(shown).fetchSemanticsNodes().isEmpty()) {
                    delay(10.milliseconds)
                    awaitIdle()
                }
            }
        }
        onNode(shown).assertIsDisplayed()
    }

    private companion object {
        val wide = DpSize(1280.dp, 900.dp)
        val compact = DpSize(400.dp, 800.dp)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")
