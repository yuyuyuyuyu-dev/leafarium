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
class SignInLinkTest {
    private val supabase = FakeSupabase()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
    }

    @Test
    fun shouldEmailASignInLinkToTheAddressEntered() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithText("Sign in").performClick()
            onNodeWithContentDescription("Email").performTextInput("tree@example.com")

            // Act
            onNodeWithText("Email me a sign-in link").performScrollTo().performClick()

            // Assert
            waitUntil(isHeading() and hasText("Check your email"))
            onNodeWithText("tree@example.com", substring = true).assertIsDisplayed()
            assertEquals(listOf("tree@example.com"), supabase.signInLinksSentTo)
        }

    @Test
    fun shouldEmailALinkToCreateAnAccount() =
        runComposeUiTest {
            // Arrange
            open(compact)
            onNodeWithText("Sign in").performClick()
            onNodeWithText("Create an account").performScrollTo().performClick()
            onNodeWithContentDescription("Email").performTextInput("sapling@example.com")

            // Act
            onNodeWithText("Create account").performScrollTo().performClick()

            // Assert
            waitUntil(isHeading() and hasText("Check your email"))
            onNodeWithText("sapling@example.com", substring = true).assertIsDisplayed()
            assertEquals(listOf("sapling@example.com"), supabase.signInLinksSentTo)
        }

    @Test
    fun shouldEmailTheLinkAgainWhenAsked() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithText("Sign in").performClick()
            onNodeWithContentDescription("Email").performTextInput("tree@example.com")
            onNodeWithText("Email me a sign-in link").performScrollTo().performClick()
            waitUntil(isHeading() and hasText("Check your email"))

            // Act
            onNodeWithText("Resend email").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("Sent again. It can take a minute to arrive."))
            assertEquals(listOf("tree@example.com", "tree@example.com"), supabase.signInLinksSentTo)
        }

    @Test
    fun shouldAskToTryAgainWhenTheLinkCannotBeSent() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithText("Sign in").performClick()
            onNodeWithContentDescription("Email").performTextInput("tree@example.com")
            supabase.reachable = false

            // Act
            onNodeWithText("Email me a sign-in link").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("The link could not be sent. Wait a minute and try again."))
            onNode(isHeading() and hasText("Sign in")).assertIsDisplayed()
        }

    @Test
    fun shouldAskForAnEmailBeforeSendingALink() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithText("Sign in").performClick()

            // Act
            onNodeWithText("Email me a sign-in link").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("Enter your email address."))
            assertEquals(emptyList(), supabase.signInLinksSentTo)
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
        val compact = DpSize(400.dp, 768.dp)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")
