package dev.yuyuyuyuyu.leafarium.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.navigation.Wordmark
import kotlinx.coroutines.launch

@Composable
fun AuthFlow(
    screen: AuthScreen,
    myAccount: MyAccount,
    onOpen: (AuthScreen) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(LeafariumColors.Ground)) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 20.dp, vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
        ) {
            Wordmark()
            when (screen) {
                AuthScreen.SignIn -> {
                    SignInScreen(myAccount = myAccount, onOpen = onOpen)
                }

                is AuthScreen.CreateAccount -> {
                    CreateAccountScreen(email = screen.email, myAccount = myAccount, onOpen = onOpen)
                }

                is AuthScreen.CheckEmail -> {
                    CheckEmailScreen(email = screen.email, chosenTree = screen.chosenTree, myAccount = myAccount, onOpen = onOpen)
                }

                AuthScreen.CreateProfile -> {
                    CreateProfileScreen(myAccount = myAccount)
                }
            }
        }
        if (screen == AuthScreen.CreateProfile) {
            val scope = rememberCoroutineScope()
            TextButton(onClick = { scope.launch { myAccount.signOut() } }, modifier = Modifier.padding(12.dp)) {
                Text("Sign out", fontWeight = FontWeight.SemiBold)
            }
        } else {
            IconButton(onClick = onClose, modifier = Modifier.padding(12.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }
    }
}
