package dev.yuyuyuyuyu.leafarium.ui.auth

sealed interface AuthScreen {
    data object SignIn : AuthScreen

    data class CheckEmail(
        val email: String,
    ) : AuthScreen

    data object CreateAccount : AuthScreen
}
