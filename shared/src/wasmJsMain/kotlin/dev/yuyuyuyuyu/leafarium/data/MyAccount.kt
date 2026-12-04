package dev.yuyuyuyuyu.leafarium.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.browser.window

class MyAccount(
    private val supabase: SupabaseClient,
) {
    var email by mutableStateOf<String?>(null)
        private set

    suspend fun followSession() {
        supabase.auth.sessionStatus.collect { status ->
            val user = (status as? SessionStatus.Authenticated)?.session?.user
            email = user?.takeUnless { it.isAnonymous == true }?.email
        }
    }

    suspend fun emailSignInLink(to: String): Boolean =
        reaching {
            supabase.auth.signInWith(OTP, redirectUrl = thisPage()) { this.email = to }
        }

    suspend fun continueWithGoogle() {
        supabase.auth.signInWith(Google, redirectUrl = thisPage())
    }

    suspend fun signOut() {
        reaching { supabase.auth.signOut() }
    }
}

private fun thisPage(): String = window.location.origin + window.location.pathname
