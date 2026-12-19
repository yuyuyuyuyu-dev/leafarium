package dev.yuyuyuyuyu.leafarium

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val supabase =
        createSupabaseClient(SupabaseConfig.URL, SupabaseConfig.PUBLISHABLE_KEY) {
            install(Auth)
            install(Postgrest)
            install(Functions)
        }
    ComposeViewport {
        App(supabase)
    }
}
