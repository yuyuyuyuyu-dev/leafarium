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
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class CreateAccountTest {
    private val supabase = FakeSupabase()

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
    fun shouldAskForANameAndHandleBeforeSendingAnythingToANewEmail() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithText("Sign in").performClick()
            onNodeWithContentDescription("Email").performTextInput("arisu@example.com")

            // Act
            onNodeWithText("Continue").performScrollTo().performClick()

            // Assert
            waitUntil(isHeading() and hasText("Create your account"))
            assertEquals(emptyList(), supabase.signInLinksSentTo + supabase.signUpLinksSentTo)
        }

    @Test
    fun shouldEmailASignUpLinkOnceTheAccountIsCreated() =
        runComposeUiTest {
            // Arrange
            open(wide)
            continueAsNewTree(email = "arisu@example.com")
            chooseTree(name = "Arisu Tachibana", handle = "arisu")

            // Act
            onNodeWithText("Create account").performScrollTo().performClick()

            // Assert
            waitUntil(isHeading() and hasText("Check your email"))
            assertEquals(listOf("arisu@example.com"), supabase.signUpLinksSentTo)
        }

    @Test
    fun shouldAskForAnotherHandleBeforeSendingTheLinkWhenTheChosenOneIsTaken() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "arisu")
            open(wide)
            continueAsNewTree(email = "arisu@example.com")
            chooseTree(name = "Arisu", handle = "ARISU")

            // Act
            onNodeWithText("Create account").performScrollTo().performClick()

            // Assert
            waitUntil(hasText("That handle is taken. Try another one."))
            assertEquals(emptyList(), supabase.signUpLinksSentTo)
        }

    @Test
    fun shouldBeSignedInAsTheChosenTreeAfterFollowingTheSignUpLink() =
        runComposeUiTest {
            // Arrange
            supabase.accountEmail = "arisu@example.com"
            replaceUrl(
                "?name=Arisu+Tachibana&handle=arisu" +
                    "#access_token=fake-account-token&expires_in=3600&refresh_token=fake-account-refresh-token" +
                    "&token_type=bearer&type=signup",
            )

            // Act
            open(wide)

            // Assert
            waitUntil(hasText("@arisu"))
            onNodeWithText("Arisu Tachibana").assertIsDisplayed()
            onNode(isHeading() and hasText("Plant your Tree")).assertDoesNotExist()
        }

    private fun ComposeUiTest.continueAsNewTree(email: String) {
        onNodeWithText("Sign in").performClick()
        onNodeWithContentDescription("Email").performTextInput(email)
        onNodeWithText("Continue").performScrollTo().performClick()
    }

    private suspend fun ComposeUiTest.chooseTree(
        name: String,
        handle: String,
    ) {
        waitUntil(isHeading() and hasText("Create your account"))
        onNodeWithContentDescription("Name").performTextInput(name)
        onNodeWithContentDescription("Handle").performTextInput(handle)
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

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
