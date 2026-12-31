package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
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
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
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
class PostLeafWithCommandEnterTest {
    private val supabase = FakeSupabase()
    private val pushDevice = FakePushDevice()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
    }

    @Test
    fun shouldPostFromTheForestWithCommandEnter() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithContentDescription("What is growing on your Tree?").performTextInput("Posted from the keyboard")

            // Act
            onNodeWithContentDescription("What is growing on your Tree?").performKeyInput {
                withKeyDown(Key.MetaLeft) { pressKey(Key.Enter) }
            }

            // Assert
            waitUntilShown("Posted from the keyboard")
            assertEquals(expected = listOf("Posted from the keyboard"), actual = supabase.leaves)
        }

    @Test
    fun shouldPostOnceWhenCommandEnterIsPressedTwice() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithContentDescription("What is growing on your Tree?").performTextInput("Only once")

            // Act
            onNodeWithContentDescription("What is growing on your Tree?").performKeyInput {
                withKeyDown(Key.MetaLeft) {
                    pressKey(Key.Enter)
                    pressKey(Key.Enter)
                }
            }

            // Assert
            waitUntilShown("Only once")
            assertEquals(expected = listOf("Only once"), actual = supabase.leaves)
        }

    @Test
    fun shouldNotPostABlankLeafWithCommandEnter() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithContentDescription("What is growing on your Tree?").performTextInput(" ")

            // Act
            onNodeWithContentDescription("What is growing on your Tree?").performKeyInput {
                withKeyDown(Key.MetaLeft) { pressKey(Key.Enter) }
            }

            // Assert
            awaitIdle()
            onNode(hasSetTextAction() and hasText(" ")).assertIsDisplayed()
            assertEquals(expected = emptyList(), actual = supabase.leaves)
        }

    @Test
    fun shouldPostFromTheNewLeafDialogWithCommandEnter() =
        runComposeUiTest {
            // Arrange
            open(compact)
            onNodeWithContentDescription("New Leaf").performClick()
            onNodeWithContentDescription("Write your Leaf in Markdown").performTextInput("Written in the dialog")

            // Act
            onNodeWithContentDescription("Write your Leaf in Markdown").performKeyInput {
                withKeyDown(Key.MetaLeft) { pressKey(Key.Enter) }
            }

            // Assert
            waitUntilShown("Written in the dialog")
            onNodeWithContentDescription("Write your Leaf in Markdown").assertDoesNotExist()
            assertEquals(expected = listOf("Written in the dialog"), actual = supabase.leaves)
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
