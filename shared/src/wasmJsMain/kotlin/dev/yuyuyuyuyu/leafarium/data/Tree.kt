package dev.yuyuyuyuyu.leafarium.data

import dev.yuyuyuyuyu.leafarium.theme.AvatarTone

data class Tree(
    val id: String,
    val handle: String,
    val name: String,
    val initials: String,
    val tone: AvatarTone,
    val bio: String,
    val plantedIn: String,
)
