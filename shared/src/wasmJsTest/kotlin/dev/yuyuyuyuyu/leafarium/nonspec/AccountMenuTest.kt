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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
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
class AccountMenuTest {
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
    fun shouldOpenSettingsFromTheAccountMenu() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openAccountMenu()

            // Act
            onNodeWithText("Settings").performClick()

            // Assert
            waitUntil(isHeading() and hasText("Settings"))
            onNodeWithText("Sign out").assertDoesNotExist()
        }

    @Test
    fun shouldOpenSettingsFromMyTree() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            waitUntil(hasContentDescription("Account"))
            onNodeWithText("My Tree").performClick()
            waitUntil(hasText("Edit Tree"))
            openAccountMenu()

            // Act
            onNodeWithText("Settings").performClick()

            // Assert
            waitUntil(isHeading() and hasText("Settings"))
        }

    @Test
    fun shouldSignOutFromMyTree() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            waitUntil(hasContentDescription("Account"))
            onNodeWithText("My Tree").performClick()
            waitUntil(hasText("Edit Tree"))
            openAccountMenu()

            // Act
            onNodeWithText("Sign out").performClick()
            waitUntilGone(hasContentDescription("Account"))
            onNodeWithText("Forest").performClick()

            // Assert
            waitUntil(hasText("Sign in"))
        }

    @Test
    fun shouldOfferOnlyToSignInWhenSignedOut() =
        runComposeUiTest {
            // Act
            open(compact)

            // Assert
            waitUntil(hasText("Sign in"))
            onNodeWithContentDescription("Account").assertDoesNotExist()
        }

    private suspend fun ComposeUiTest.openAccountMenu() {
        waitUntil(hasContentDescription("Account"))
        onNodeWithContentDescription("Account").performClick()
        waitUntil(hasText("Settings"))
    }

    private suspend fun ComposeUiTest.waitUntilGone(matcher: SemanticsMatcher) {
        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) {
                while (onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()) {
                    delay(10.milliseconds)
                    awaitIdle()
                }
            }
        }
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
