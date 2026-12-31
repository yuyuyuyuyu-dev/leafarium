package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.App
import kotlinx.browser.window
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PushNotificationSettingsTest {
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
            turnOnPushNotifications()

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
            turnOnPushNotifications()
            onNodeWithText("Likes and shares").performClick()

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            waitUntilDisplayed(hasText("Push notifications") and isOff())
            onNodeWithText("Likes and shares").assertIsOff().assertIsNotEnabled()
            onNodeWithText("Replies").assertIsOn().assertIsNotEnabled()
            turnOnPushNotifications()
            onNodeWithText("Likes and shares").assertIsOff().assertIsEnabled()
        }

    @Test
    fun shouldKeepTheChoicesAfterVisitingAnotherScreen() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            turnOnPushNotifications()
            onNodeWithText("Replies").performClick()

            // Act
            onNodeWithText("Forest").performClick()
            openSettings()

            // Assert
            onNodeWithText("Push notifications").assertIsOn()
            onNodeWithText("Replies").assertIsOff()
        }

    @Test
    fun shouldKeepTheChoicesAfterTheAppIsReopened() =
        runComposeUiTest {
            // Arrange
            var openings by mutableStateOf(1)
            followEmailedLink(email = "tree@example.com")
            setContent { key(openings) { AppOf(size = compact) } }
            openSettings()
            turnOnPushNotifications()
            onNodeWithText("Replies").performClick()
            waitForIdle()

            // Act
            openings = 2
            openSettings()

            // Assert
            waitUntilDisplayed(hasText("Push notifications") and isOn())
            waitUntilDisplayed(hasText("Replies") and isOff())
            assertEquals(expected = listOf(pushDevice.subscription?.endpoint), actual = supabase.endpointsSubscribedByAccount)
        }

    @Test
    fun shouldAskGuestsToSignIn() =
        runComposeUiTest {
            // Arrange
            open(wide)

            // Act
            onNodeWithText("Settings").performClick()

            // Assert
            waitUntilDisplayed(hasText("Sign in to choose your notifications."))
            onNodeWithText("Push notifications").assertDoesNotExist()
        }

    private fun followEmailedLink(email: String) {
        supabase.accountEmail = email
        supabase.plantAccountTree(name = "Tree", handle = "tree")
        replaceUrl("?sign_in=" + FakeSupabase.SIGN_IN_TOKEN_HASH)
    }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent { AppOf(size = size) }
    }

    @Composable
    private fun AppOf(size: DpSize) {
        CompositionLocalProvider(LocalDensity provides Density(DENSITY_THAT_FITS_THE_COMPACT_LAYOUT)) {
            Box(Modifier.requiredSize(size)) {
                App(supabase = supabase.client, pushDevice = pushDevice)
            }
        }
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
