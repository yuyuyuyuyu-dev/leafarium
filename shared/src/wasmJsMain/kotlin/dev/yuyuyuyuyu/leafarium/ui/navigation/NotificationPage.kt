@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.yuyuyuyuyu.leafarium.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import org.w3c.dom.url.URL
import org.w3c.dom.url.URLSearchParams

private const val LEAF = "leaf"
private const val TREE = "tree"

internal fun takeScreenOpenedFromNotification(): Screen? {
    val page = URL(window.location.href)
    val screen = screenAt(page.searchParams) ?: return null
    page.searchParams.delete(LEAF)
    page.searchParams.delete(TREE)
    window.history.replaceState(null, "", page.pathname + page.search + page.hash)
    return screen
}

@Composable
internal fun OpenScreensOfClickedNotifications(onOpen: (Screen) -> Unit) {
    val open by rememberUpdatedState(onOpen)
    DisposableEffect(Unit) {
        val stopListening =
            listenToClickedNotifications { page -> screenAt(URLSearchParams(page.toJsString()))?.let { open(it) } }
        onDispose { stopListening() }
    }
}

private fun screenAt(query: URLSearchParams): Screen? =
    query.get(LEAF)?.let { Screen.LeafOf(id = it) } ?: query.get(TREE)?.let { Screen.TreeOf(handle = it) }

@Suppress("UnusedParameter")
private fun listenToClickedNotifications(onClick: (String) -> Unit): () -> Unit =
    js(
        """
        {
            const serviceWorker = navigator.serviceWorker;
            if (!serviceWorker) return () => {};
            const listener = ({ data }) => {
                if (data && data.openedNotificationPage) onClick(data.openedNotificationPage);
            };
            serviceWorker.addEventListener("message", listener);
            serviceWorker.startMessages();
            return () => serviceWorker.removeEventListener("message", listener);
        }
        """,
    )
