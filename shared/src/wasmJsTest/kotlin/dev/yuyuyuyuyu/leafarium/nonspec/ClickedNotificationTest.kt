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
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
class ClickedNotificationTest {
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
    fun shouldOpenTheLeafOfANotificationThatStartedTheApp() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            supabase.growOnAnotherTree(body = "Grown by Mina")
            replaceUrl("?leaf=leaf-1")

            // Act
            open(compact)

            // Assert
            waitUntil(hasText("Grown by Mina"))
            waitUntil(isHeading() and hasText("Leaf"))
            assertEquals(expected = "", actual = window.location.search)
        }

    @Test
    fun shouldOpenTheTreeOfANotificationThatStartedTheApp() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            replaceUrl("?tree=mina")

            // Act
            open(compact)

            // Assert
            waitUntil(hasText("@mina"))
            assertEquals(expected = "", actual = window.location.search)
        }

    @Test
    fun shouldOpenTheLeafOfANotificationClickedWhileTheAppIsOpen() =
        runComposeUiTest {
            // Arrange
            supabase.plantAnotherTree(handle = "mina")
            supabase.growOnAnotherTree(body = "Grown by Mina")
            open(compact)
            waitUntil(hasText("Sign in"))

            // Act
            clickNotificationOf(page = "?leaf=leaf-1")

            // Assert
            waitUntil(hasText("Grown by Mina"))
            waitUntil(hasContentDescription("Back"))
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

@OptIn(ExperimentalWasmJsInterop::class)
@Suppress("UnusedParameter")
private fun clickNotificationOf(page: String): Unit =
    js("navigator.serviceWorker.dispatchEvent(new MessageEvent('message', { data: { openedNotificationPage: page } }))")

private fun replaceUrl(searchAndHash: String) {
    window.history.replaceState(null, "", window.location.pathname + searchAndHash)
}
