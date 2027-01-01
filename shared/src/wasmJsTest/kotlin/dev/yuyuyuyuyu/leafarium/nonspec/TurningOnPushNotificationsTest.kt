package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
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
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class TurningOnPushNotificationsTest {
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
    fun shouldShowPushNotificationsOnWhileTheBrowserIsStillSubscribing() =
        runComposeUiTest {
            // Arrange
            pushDevice.subscribingFinished = CompletableDeferred()
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            waitUntilDisplayed(hasText("Push notifications") and isOn())
            pushDevice.subscribingFinished.complete(Unit)
            waitUntilDisplayed(hasText("Push notifications") and isOn() and isEnabled())
            assertNotNull(pushDevice.subscription)
        }

    @Test
    fun shouldGoBackToOffWhenTheQuestionOfTheBrowserIsDismissed() =
        runComposeUiTest {
            // Arrange
            pushDevice.answerToQuestion = FakePushDevice.AnswerToQuestion.Dismiss
            followEmailedLink(email = "tree@example.com")
            open(compact)
            openSettings()

            // Act
            onNodeWithText("Push notifications").performClick()

            // Assert
            waitUntilDisplayed(hasText("Push notifications") and isOff() and isEnabled())
            assertNull(pushDevice.subscription)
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
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
