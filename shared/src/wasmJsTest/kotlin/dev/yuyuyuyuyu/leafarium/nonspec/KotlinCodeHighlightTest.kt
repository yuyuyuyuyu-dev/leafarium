package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.App
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class KotlinCodeHighlightTest {
    private val supabase = FakeSupabase()
    private val pushDevice = FakePushDevice()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
    }

    @Test
    fun shouldColorKotlinKeywordsInAPostedLeaf() =
        runComposeUiTest {
            // Arrange
            setContent {
                Box(Modifier.requiredSize(DpSize(1280.dp, 900.dp))) {
                    App(supabase = supabase.client, pushDevice = pushDevice)
                }
            }
            onNodeWithContentDescription("What is growing on your Tree?")
                .performTextInput("```kotlin\nval fresh = leaves.filter { it.isFresh }\n```")

            // Act
            onNodeWithText("Post Leaf").performClick()

            // Assert
            val keywordColored =
                SemanticsMatcher("colors \"val\" as a keyword") { node ->
                    node.config
                        .getOrNull(SemanticsProperties.Text)
                        .orEmpty()
                        .any { it.colors("val", LeafariumColors.Keyword) }
                }
            withContext(Dispatchers.Default) {
                withTimeout(5.seconds) {
                    while (onAllNodes(keywordColored).fetchSemanticsNodes().isEmpty()) {
                        delay(10.milliseconds)
                        awaitIdle()
                    }
                }
            }
        }

    private fun AnnotatedString.colors(
        word: String,
        color: Color,
    ): Boolean {
        val start = text.indexOf(word)
        return start >= 0 &&
            spanStyles.any { it.item.color == color && it.start <= start && start + word.length <= it.end }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")
