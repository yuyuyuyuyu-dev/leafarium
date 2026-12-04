package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.parseSessionFromUrl
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.browser.window

class MyAccount(
    private val supabase: SupabaseClient,
) {
    var email by mutableStateOf<String?>(null)
        private set

    suspend fun followSession() {
        supabase.auth.awaitInitialization()
        takeSessionFromFollowedLink()
        supabase.auth.sessionStatus.collect { status ->
            val user = (status as? SessionStatus.Authenticated)?.session?.user
            email = user?.takeUnless { it.isAnonymous == true }?.email
        }
    }

    suspend fun emailSignInLink(to: String): Boolean =
        reaching {
            supabase.auth.signInWith(OTP, redirectUrl = thisPage()) { this.email = to }
        }

    suspend fun signOut() {
        reaching { supabase.auth.signOut() }
    }

    private suspend fun takeSessionFromFollowedLink() {
        val link = window.location.href
        if ("access_token=" !in window.location.hash) return
        window.history.replaceState(null, "", window.location.pathname + window.location.search)
        val session = runCatching { supabase.auth.parseSessionFromUrl(link) }.getOrNull() ?: return
        reaching {
            val user = supabase.auth.retrieveUser(session.accessToken)
            supabase.auth.importSession(session.copy(user = user), source = SessionSource.External)
        }
    }
}

private fun thisPage(): String = window.location.origin + window.location.pathname
