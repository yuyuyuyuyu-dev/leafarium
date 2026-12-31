package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.onNodeWithContentDescription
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
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class PushSubscriptionTest {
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
    fun shouldEndTheSubscriptionWhenTurnedOff() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            turnOnPushNotifications()

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            waitUntilDisplayed(hasText("Push notifications") and isOff() and isEnabled())
            assertNull(pushDevice.subscription)
            assertEquals(expected = emptyList(), actual = supabase.endpointsSubscribedByAccount)
        }

    @Test
    fun shouldEndTheSubscriptionAfterSigningOut() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            turnOnPushNotifications()
            onNodeWithContentDescription("Account").performClick()

            // Act
            onNodeWithText("Sign out").performClick()

            // Assert
            waitUntilDisplayed(hasText("Sign in"))
            waitUntilTrue { pushDevice.subscription == null }
        }

    @Test
    fun shouldEndASubscriptionLeftByAnotherAccount() =
        runComposeUiTest {
            // Arrange
            pushDevice.subscribe()
            followEmailedLink(email = "tree@example.com")
            open(compact)

            // Act
            openSettings()

            // Assert
            waitUntilTrue { pushDevice.subscription == null }
            onNodeWithText("Push notifications").assertIsOff()
        }

    @Test
    fun shouldExplainThatTheBrowserBlocksNotifications() =
        runComposeUiTest {
            // Arrange
            pushDevice.allowsNotifications = false
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            waitUntilDisplayed(hasText("Your browser blocks notifications", substring = true))
            onNodeWithText("Push notifications").assertIsOff()
        }

    @Test
    fun shouldExplainThatTheBrowserCannotReceivePushNotifications() =
        runComposeUiTest {
            // Arrange
            pushDevice.supportsPush = false
            followEmailedLink(email = "tree@example.com")
            open(compact)

            // Act
            openSettings()

            // Assert
            waitUntilDisplayed(hasText("This browser cannot receive push notifications.", substring = true))
            onNodeWithText("Push notifications").assertIsOff().assertIsNotEnabled()
        }

    @Test
    fun shouldStayOffWhenTurningOnFails() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            supabase.reachable = false

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            waitUntilDisplayed(hasText("Could not change your notifications. Try again."))
            onNodeWithText("Push notifications").assertIsOff()
            assertNull(pushDevice.subscription)
        }

    @Test
    fun shouldTakeBackATopicThatCouldNotBeSaved() =
        runComposeUiTest {
            // Arrange
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()
            turnOnPushNotifications()
            supabase.reachable = false

            // Act
            onNodeWithText("Replies").performClick()

            // Assert
            waitUntilDisplayed(hasText("Could not change your notifications. Try again."))
            onNodeWithText("Replies").assertIsOn()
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
