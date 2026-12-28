package dev.yuyuyuyuyu.leafarium.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.yuyuyuyuyu.leafarium.data.Lookup

@Composable
internal fun <T> rememberLookup(
    key: String,
    find: suspend (String) -> Lookup<T>,
): Lookup<T> {
    var lookup by remember(key) { mutableStateOf<Lookup<T>>(Lookup.InProgress) }
    LaunchedEffect(key) { lookup = find(key) }
    return lookup
}
