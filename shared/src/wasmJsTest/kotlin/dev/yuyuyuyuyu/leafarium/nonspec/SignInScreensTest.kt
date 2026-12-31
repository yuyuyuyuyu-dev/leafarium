package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.App
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SignInScreensTest {
    private val supabase = FakeSupabase()
    private val pushDevice = FakePushDevice()

    @BeforeTest
    fun forgetSession() {
        clearLocalStorage()
    }

    @Test
    fun shouldOpenTheSignInScreenFromTheSideNavigation() =
        runComposeUiTest {
            // Arrange
            open(wide)

            // Act
            onNodeWithText("Sign in").performClick()

            // Assert
            onNode(isHeading() and hasText("Sign in")).assertIsDisplayed()
            onNodeWithText("Continue").assertIsDisplayed()
        }

    @Test
    fun shouldReturnToTheForestWhenTheSignInScreenIsClosed() =
        runComposeUiTest {
            // Arrange
            open(wide)
            onNodeWithText("Sign in").performClick()

            // Act
            onNodeWithContentDescription("Close").performClick()

            // Assert
            onNode(isHeading() and hasText("Forest")).assertIsDisplayed()
        }

    private fun ComposeUiTest.open(size: DpSize) {
        setContent {
            Box(Modifier.requiredSize(size)) {
                App(supabase = supabase.client, pushDevice = pushDevice)
            }
        }
    }

    private companion object {
        val wide = DpSize(1024.dp, 768.dp)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun clearLocalStorage(): Unit = js("localStorage.clear()")
