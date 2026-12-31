package dev.yuyuyuyuyu.leafarium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.leafarium.data.Leafarium
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.data.PushDevice
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.theme.LeafariumTheme
import dev.yuyuyuyuyu.leafarium.ui.auth.AuthFlow
import dev.yuyuyuyuyu.leafarium.ui.auth.AuthScreen
import dev.yuyuyuyuyu.leafarium.ui.editor.NewLeafDialog
import dev.yuyuyuyuyu.leafarium.ui.navigation.AccountMenu
import dev.yuyuyuyuyu.leafarium.ui.navigation.CompactBottomBar
import dev.yuyuyuyuyu.leafarium.ui.navigation.CompactTopBar
import dev.yuyuyuyuyu.leafarium.ui.navigation.Destination
import dev.yuyuyuyuyu.leafarium.ui.navigation.Navigator
import dev.yuyuyuyuyu.leafarium.ui.navigation.NewLeafButton
import dev.yuyuyuyuyu.leafarium.ui.navigation.OpenScreensOfClickedNotifications
import dev.yuyuyuyuyu.leafarium.ui.navigation.Screen
import dev.yuyuyuyuyu.leafarium.ui.navigation.SideNavigation
import dev.yuyuyuyuyu.leafarium.ui.navigation.takeScreenOpenedFromNotification
import dev.yuyuyuyuyu.leafarium.ui.screen.Aside
import dev.yuyuyuyuyu.leafarium.ui.screen.FollowersScreen
import dev.yuyuyuyuyu.leafarium.ui.screen.FollowingScreen
import dev.yuyuyuyuyu.leafarium.ui.screen.ForestScreen
import dev.yuyuyuyuyu.leafarium.ui.screen.LeafScreen
import dev.yuyuyuyuyu.leafarium.ui.screen.PlaceholderScreen
import dev.yuyuyuyuyu.leafarium.ui.screen.SettingsScreen
import dev.yuyuyuyuyu.leafarium.ui.screen.TreeScreen
import dev.yuyuyuyuyu.leafarium.ui.tree.EditTreeDialog
import io.github.jan.supabase.SupabaseClient

@Composable
fun App(
    supabase: SupabaseClient,
    pushDevice: PushDevice,
) {
    LeafariumTheme {
        val leafarium = remember(supabase) { Leafarium(supabase = supabase, pushDevice = pushDevice) }
        val myAccount = leafarium.myAccount
        val myLeaves = leafarium.myLeaves
        FollowAccount(leafarium)
        var backStack by remember { mutableStateOf(listOfNotNull(Screen.Forest, takeScreenOpenedFromNotification())) }
        OpenScreensOfClickedNotifications { opened -> backStack = backStack + opened }
        var writingLeaf by remember { mutableStateOf(false) }
        var treeToEdit by remember { mutableStateOf<Tree?>(null) }
        var authScreen by remember { mutableStateOf<AuthScreen?>(null) }
        val navigator =
            remember {
                Navigator(
                    openLeaf = { id -> backStack = backStack + Screen.LeafOf(id) },
                    openTree = { handle -> backStack = backStack + Screen.TreeOf(handle) },
                    openFollowing = { tree -> backStack = backStack + Screen.FollowingOf(tree) },
                    openFollowers = { tree -> backStack = backStack + Screen.FollowersOf(tree) },
                    open = { destination -> backStack = listOf(destination.screen) },
                    back = { backStack = backStack.dropLast(1).ifEmpty { listOf(Screen.Forest) } },
                    newLeaf = { writingLeaf = true },
                    editTree = { tree -> treeToEdit = tree },
                    signIn = { authScreen = AuthScreen.SignIn },
                )
            }
        val screen = backStack.last()
        val destination = screen.destination ?: backStack.first().destination
        LaunchedEffect(myAccount.email) {
            if (myAccount.email != null) {
                authScreen = null
            }
        }
        val shownAuthScreen = authScreenToShow(opened = authScreen, myAccount = myAccount)
        if (shownAuthScreen != null) {
            AuthFlow(
                screen = shownAuthScreen,
                myAccount = myAccount,
                onOpen = { authScreen = it },
                onClose = {
                    myAccount.forgetFollowedLink()
                    authScreen = null
                },
            )
        } else {
            MainLayout(screen, destination, navigator, leafarium)
        }
        if (writingLeaf) {
            NewLeafDialog(me = myLeaves.tree, onPost = myLeaves::post, onDismiss = { writingLeaf = false })
        }
        treeToEdit?.let { tree ->
            EditTreeDialog(
                tree = tree,
                myAccount = myAccount,
                onSaved = { saved -> backStack = backStack.map { it.afterEditing(before = tree, after = saved) } },
                onDismiss = { treeToEdit = null },
            )
        }
    }
}

private fun authScreenToShow(
    opened: AuthScreen?,
    myAccount: MyAccount,
): AuthScreen? =
    when {
        myAccount.signUpLink != null -> AuthScreen.CreateAccount
        myAccount.followedLinkExpired && opened == null -> AuthScreen.SignIn
        else -> opened
    }

@Composable
private fun FollowAccount(leafarium: Leafarium) {
    val myAccount = leafarium.myAccount
    LaunchedEffect(leafarium) { myAccount.followSession() }
    LaunchedEffect(leafarium, myAccount.email, myAccount.me) { leafarium.myLeaves.load() }
    LaunchedEffect(leafarium, myAccount.email) { leafarium.myFollows.load() }
    LaunchedEffect(leafarium, myAccount.email) { leafarium.myPushNotifications.load() }
    LaunchedEffect(leafarium, myAccount.profile) { leafarium.myShares.load() }
}

private val Destination.screen: Screen
    get() =
        when (this) {
            Destination.Forest -> Screen.Forest
            Destination.Search -> Screen.Search
            Destination.Notifications -> Screen.Notifications
            Destination.MyTree -> Screen.MyTree
            Destination.Settings -> Screen.Settings
        }

private fun Screen.afterEditing(
    before: Tree,
    after: Tree,
): Screen =
    when (this) {
        is Screen.TreeOf -> if (handle == before.handle) Screen.TreeOf(after.handle) else this
        is Screen.FollowingOf -> if (tree.id == before.id) Screen.FollowingOf(after) else this
        is Screen.FollowersOf -> if (tree.id == before.id) Screen.FollowersOf(after) else this
        else -> this
    }

private val Screen.destination: Destination?
    get() =
        when (this) {
            Screen.Forest -> Destination.Forest
            Screen.Search -> Destination.Search
            Screen.Notifications -> Destination.Notifications
            Screen.Settings -> Destination.Settings
            Screen.MyTree -> Destination.MyTree
            is Screen.TreeOf -> null
            is Screen.FollowingOf -> null
            is Screen.FollowersOf -> null
            is Screen.LeafOf -> null
        }

@Composable
private fun MainLayout(
    screen: Screen,
    destination: Destination?,
    navigator: Navigator,
    leafarium: Leafarium,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(LeafariumColors.Ground)) {
        if (maxWidth >= 720.dp) {
            WideLayout(screen, destination, navigator, leafarium)
        } else {
            CompactLayout(screen, destination, navigator, leafarium)
        }
    }
}

@Composable
private fun WideLayout(
    screen: Screen,
    destination: Destination?,
    navigator: Navigator,
    leafarium: Leafarium,
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val showAside = maxWidth >= 1120.dp
        Row(Modifier.widthIn(max = 1240.dp).fillMaxHeight()) {
            SideNavigation(destination, navigator, leafarium.myAccount, Modifier.width(260.dp).fillMaxHeight())
            VerticalDivider(color = LeafariumColors.Line)
            ScreenContent(
                screen = screen,
                navigator = navigator,
                leafarium = leafarium,
                compact = false,
                modifier =
                    Modifier
                        .weight(1f, fill = !showAside)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .background(LeafariumColors.Surface),
            )
            VerticalDivider(color = LeafariumColors.Line)
            if (showAside) {
                Aside(leafarium.myFollows, navigator, Modifier.width(340.dp).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun CompactLayout(
    screen: Screen,
    destination: Destination?,
    navigator: Navigator,
    leafarium: Leafarium,
) {
    val topLevel = screen.destination
    Scaffold(
        containerColor = LeafariumColors.Surface,
        topBar = {
            if (topLevel != null && topLevel != Destination.MyTree) {
                CompactTopBar(title = topLevel.label, navigator = navigator, myAccount = leafarium.myAccount)
            }
        },
        bottomBar = { CompactBottomBar(destination, navigator) },
        floatingActionButton = { NewLeafButton(onClick = navigator.newLeaf) },
    ) { padding ->
        ScreenContent(
            screen = screen,
            navigator = navigator,
            leafarium = leafarium,
            compact = true,
            modifier = Modifier.padding(padding).fillMaxSize(),
        )
    }
}

@Composable
private fun ScreenContent(
    screen: Screen,
    navigator: Navigator,
    leafarium: Leafarium,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    when (screen) {
        Screen.Forest -> {
            ForestScreen(leafarium = leafarium, navigator = navigator, compact = compact, modifier = modifier)
        }

        Screen.Search -> {
            PlaceholderScreen("Search", compact, modifier)
        }

        Screen.Notifications -> {
            PlaceholderScreen("Notifications", compact, modifier)
        }

        Screen.Settings -> {
            SettingsScreen(leafarium = leafarium, compact = compact, modifier = modifier)
        }

        Screen.MyTree -> {
            TreeScreen(
                handle = leafarium.myLeaves.tree.handle,
                leafarium = leafarium,
                navigator = navigator,
                modifier = modifier,
                headerAction = {
                    if (compact) {
                        AccountMenu(navigator = navigator, myAccount = leafarium.myAccount)
                    }
                },
            )
        }

        is Screen.TreeOf -> {
            TreeScreen(handle = screen.handle, leafarium = leafarium, navigator = navigator, modifier = modifier)
        }

        is Screen.FollowingOf -> {
            FollowingScreen(tree = screen.tree, leafarium = leafarium, navigator = navigator, modifier = modifier)
        }

        is Screen.FollowersOf -> {
            FollowersScreen(tree = screen.tree, leafarium = leafarium, navigator = navigator, modifier = modifier)
        }

        is Screen.LeafOf -> {
            LeafScreen(leafId = screen.id, leafarium = leafarium, navigator = navigator, modifier = modifier)
        }
    }
}
