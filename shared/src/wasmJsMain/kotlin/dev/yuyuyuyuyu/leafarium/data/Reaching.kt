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

internal suspend fun <T : Any> lookUp(find: suspend () -> T?): Lookup<T> {
    var found: T? = null
    val reached = reaching { found = find() }
    return when {
        !reached -> Lookup.Failed
        else -> found?.let { Lookup.Found(it) } ?: Lookup.Missing
    }
}
