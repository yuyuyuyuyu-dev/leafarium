package dev.yuyuyuyuyu.leafarium.data

sealed interface Lookup<out T> {
    data object InProgress : Lookup<Nothing>

    data class Found<T>(
        val value: T,
    ) : Lookup<T>

    data object Missing : Lookup<Nothing>

    data object Failed : Lookup<Nothing>
}
