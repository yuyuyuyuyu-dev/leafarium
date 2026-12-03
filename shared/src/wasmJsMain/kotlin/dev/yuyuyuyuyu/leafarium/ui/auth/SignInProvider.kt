package dev.yuyuyuyuyu.leafarium.ui.auth

import leafarium.shared.generated.resources.Res
import leafarium.shared.generated.resources.logo_apple
import leafarium.shared.generated.resources.logo_github
import leafarium.shared.generated.resources.logo_google
import org.jetbrains.compose.resources.DrawableResource

enum class SignInProvider(
    val label: String,
    val logo: DrawableResource,
) {
    Google(label = "Google", logo = Res.drawable.logo_google),
    Apple(label = "Apple", logo = Res.drawable.logo_apple),
    GitHub(label = "GitHub", logo = Res.drawable.logo_github),
}
