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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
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
class PushNotificationSettingsTest {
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
    fun shouldStartWithPushNotificationsOff() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)

            // Act
            openSettings()

            // Assert
            onNodeWithText("Push notifications").assertIsOff()
            topics.forEach { topic -> onNodeWithText(topic).assertIsOn().assertIsNotEnabled() }
        }

    @Test
    fun shouldTurnEachTopicOnAndOffByItself() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            onNodeWithText("Push notifications").performClick()

            topics.forEach { topic ->
                // Act
                onNodeWithText(topic).performClick()

                // Assert
                onNodeWithText(topic).assertIsOff()
                (topics - topic).forEach { other -> onNodeWithText(other).assertIsOn() }
                onNodeWithText("Push notifications").assertIsOn()
                onNodeWithText(topic).performClick()
            }
        }

    @Test
    fun shouldKeepTheChosenTopicsWhilePushNotificationsAreOff() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            onNodeWithText("Push notifications").performClick()
            onNodeWithText("Likes and shares").performClick()

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            onNodeWithText("Likes and shares").assertIsOff().assertIsNotEnabled()
            onNodeWithText("Replies").assertIsOn().assertIsNotEnabled()
            onNodeWithText("Push notifications").performClick()
            onNodeWithText("Likes and shares").assertIsOff().assertIsEnabled()
        }

    @Test
    fun shouldKeepTheChoicesAfterVisitingAnotherScreen() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            onNodeWithText("Push notifications").performClick()
            onNodeWithText("Replies").performClick()

            // Act
            onNodeWithText("Forest").performClick()
            openSettings()

            // Assert
            onNodeWithText("Push notifications").assertIsOn()
            onNodeWithText("Replies").assertIsOff()
        }

    @Test
    fun shouldAskGuestsToSignIn() =
        runComposeUiTest {
            // Arrange
            open(wide)

            // Act
            onNodeWithText("Settings").performClick()

            // Assert
            waitUntil(hasText("Sign in to choose your notifications."))
            onNodeWithText("Push notifications").assertDoesNotExist()
        }

    private suspend fun ComposeUiTest.openSettings() {
        waitUntil(hasContentDescription("Account"))
        onNodeWithContentDescription("Account").performClick()
        waitUntil(hasText("Settings"))
        onNodeWithText("Settings").performClick()
        waitUntil(hasText("Push notifications"))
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
                    App(supabase.client)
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
        val wide = DpSize(1024.dp, 768.dp)
        val topics = listOf("Replies", "Likes and shares", "New followers", "New Leaves from Trees you follow")
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
