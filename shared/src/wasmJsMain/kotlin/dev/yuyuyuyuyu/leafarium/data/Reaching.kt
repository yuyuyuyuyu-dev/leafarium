package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException

internal suspend fun reaching(block: suspend () -> Unit): Boolean =
    try {
        block()
        true
    } catch (ignored: RestException) {
        false
    } catch (ignored: HttpRequestException) {
        false
    }
