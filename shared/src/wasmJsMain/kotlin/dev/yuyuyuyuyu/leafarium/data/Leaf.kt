package dev.yuyuyuyuyu.leafarium.data

import kotlin.time.Instant

data class Leaf(
    val id: String,
    val tree: Tree,
    val grownAgo: String,
    val grownAt: Instant,
    val grownAtLabel: String,
    val body: String,
    val replyCount: Int,
    val shareCount: Int,
    val likeCount: Int,
    val liked: Boolean = false,
    val shared: Boolean = false,
)
