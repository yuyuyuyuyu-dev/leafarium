package dev.yuyuyuyuyu.leafarium.ui.auth

import dev.yuyuyuyuyu.leafarium.data.ChosenTree

sealed interface AuthScreen {
    data object SignIn : AuthScreen

    data class CreateAccount(
        val email: String,
    ) : AuthScreen

    data class CheckEmail(
        val email: String,
        val chosenTree: ChosenTree? = null,
    ) : AuthScreen

    data object CreateProfile : AuthScreen
}
