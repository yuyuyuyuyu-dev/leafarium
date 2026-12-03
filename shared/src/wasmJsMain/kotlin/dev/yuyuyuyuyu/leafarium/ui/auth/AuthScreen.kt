package dev.yuyuyuyuyu.leafarium.ui.auth

sealed interface AuthScreen {
    data object SignIn : AuthScreen

    data object SignUp : AuthScreen

    data class CheckEmail(
        val email: String,
    ) : AuthScreen

    data object ForgotPassword : AuthScreen

    data object NewPassword : AuthScreen
}
