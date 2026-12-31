package dev.yuyuyuyuyu.leafarium.nonspec

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class)
internal suspend fun ComposeUiTest.turnOnPushNotifications() {
    onNodeWithText("Push notifications").performClick()
    waitUntilDisplayed(hasText("Push notifications") and isOn() and isEnabled())
}

@OptIn(ExperimentalTestApi::class)
internal suspend fun ComposeUiTest.waitUntilTrue(condition: () -> Boolean) {
    withContext(Dispatchers.Default) {
        withTimeout(5.seconds) {
            while (!condition()) {
                delay(10.milliseconds)
                awaitIdle()
            }
        }
    }
}

@OptIn(ExperimentalTestApi::class)
internal suspend fun ComposeUiTest.openSettings() {
    waitUntilDisplayed(hasContentDescription("Account"))
    onNodeWithContentDescription("Account").performClick()
    waitUntilDisplayed(hasText("Settings"))
    onNodeWithText("Settings").performClick()
    waitUntilDisplayed(hasText("Push notifications"))
}

@OptIn(ExperimentalTestApi::class)
internal suspend fun ComposeUiTest.waitUntilDisplayed(matcher: SemanticsMatcher) {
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
