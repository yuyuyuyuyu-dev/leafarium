package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth

internal suspend fun SupabaseClient.viewerId(): String? {
    auth.awaitInitialization()
    return auth.currentUserOrNull()?.id
}
