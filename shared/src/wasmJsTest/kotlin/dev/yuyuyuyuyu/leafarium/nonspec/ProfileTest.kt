package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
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
class ProfileTest {
    private val supabase = FakeSupabase()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
        replaceUrlHash("")
    }

    @AfterTest
    fun forgetSessionAndLink() {
        clearLocalStorage()
        replaceUrlHash("")
    }

    @Test
    fun shouldAskForANameAndHandleAfterFollowingTheEmailedLinkForTheFirstTime() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "arisu@example.com")

            // Act
            open(wide)

            // Assert
            waitUntil(isHeading() and hasText("Plant your Tree"))
        }

    @Test
    fun shouldShowTheChosenNameAndHandleOnceTheTreeIsPlanted() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "arisu@example.com")
            open(wide)
            waitUntil(isHeading() and hasText("Plant your Tree"))
            onNodeWithContentDescription("Name").performTextInput("Arisu Tachibana")
            onNodeWithContentDescription("Handle").performTextInput("arisu")

            // Act
            onNodeWithText("Plant my Tree").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("@arisu"))
            onNodeWithText("Arisu Tachibana").assertIsDisplayed()
        }

    @Test
    fun shouldAskForAnotherHandleWhenTheChosenOneIsTaken() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "arisu")
            followEmailedLink(email = "arisu@example.com")
            open(wide)
            waitUntil(isHeading() and hasText("Plant your Tree"))
            onNodeWithContentDescription("Name").performTextInput("Arisu")
            onNodeWithContentDescription("Handle").performTextInput("ARISU")

            // Act
            onNodeWithText("Plant my Tree").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("That handle is taken. Try another one."))
            onNode(isHeading() and hasText("Plant your Tree")).assertIsDisplayed()
        }

    @Test
    fun shouldAskForAHandleMadeOfLettersNumbersAndUnderscores() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "arisu@example.com")
            open(wide)
            waitUntil(isHeading() and hasText("Plant your Tree"))
            onNodeWithContentDescription("Name").performTextInput("Arisu")
            onNodeWithContentDescription("Handle").performTextInput("arisu!")

            // Act
            onNodeWithText("Plant my Tree").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("Use up to 30 letters, numbers, or underscores."))
        }

    private fun followEmailedLink(email: String) {
        supabase.accountEmail = email
        replaceUrlHash(
            "#access_token=fake-account-token&expires_in=3600&refresh_token=fake-account-refresh-token" +
                "&token_type=bearer&type=magiclink",
        )
    }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            Box(Modifier.requiredSize(size)) {
                App(supabase.client)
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
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrlHash(hash: String) {
    window.history.replaceState(null, "", window.location.pathname + window.location.search + hash)
}
