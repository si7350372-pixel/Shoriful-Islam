package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.screens.AiVisualStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProviderDetailScreen
import com.example.ui.screens.ProviderRegistrationScreen
import com.example.ui.theme.ShebaBdTheme
import com.example.viewmodel.AiVisualViewModel
import com.example.viewmodel.DirectoryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    MAP("map", "Map", Icons.Rounded.Map, Icons.Outlined.Map),
    AI("ai_studio", "AI Point", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    JOIN("join", "Join", Icons.Rounded.PersonAdd, Icons.Outlined.PersonAdd),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

private const val ROUTE_PROVIDER_DETAIL = "provider/{providerId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Wire App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ShebaBdTheme {
                ShebaBdRoot()
            }
        }
    }
}

@Composable
private fun ShebaBdRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser!!.displayName ?: currentUser!!.email?.substringBefore("@") ?: "ShebaBD User"
        val email = currentUser!!.email.orEmpty()
        key(uid) {
            AuthenticatedAppShell(
                userId = uid,
                displayName = displayName,
                email = email,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    userId: String,
    displayName: String,
    email: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val directoryViewModel: DirectoryViewModel = viewModel(
        key = userId,
        factory = DirectoryViewModel.provideFactory(context, userId, displayName)
    )
    val aiViewModel: AiVisualViewModel = viewModel(key = "ai_$userId")

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevel = TopDestination.entries.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by directoryViewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        directoryViewModel.clearStatusMessage()
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevel) {
                    NavigationRail(
                        modifier = Modifier.statusBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = TopDestination.HOME.route
                    ) {
                        composable(TopDestination.HOME.route) {
                            HomeScreen(
                                viewModel = directoryViewModel,
                                onOpenMap = { navigateTop(TopDestination.MAP.route) },
                                onOpenProvider = { id -> navController.navigate("provider/$id") },
                                onOpenJoin = { navigateTop(TopDestination.JOIN.route) },
                                onOpenAiStudio = { navigateTop(TopDestination.AI.route) }
                            )
                        }
                        composable(TopDestination.MAP.route) {
                            MapScreen(
                                viewModel = directoryViewModel,
                                onOpenProvider = { id -> navController.navigate("provider/$id") }
                            )
                        }
                        composable(TopDestination.AI.route) {
                            AiVisualStudioScreen(
                                viewModel = aiViewModel,
                                onFindMechanics = { navigateTop(TopDestination.HOME.route) }
                            )
                        }
                        composable(TopDestination.JOIN.route) {
                            ProviderRegistrationScreen(
                                viewModel = directoryViewModel,
                                onOpenProvider = { id -> navController.navigate("provider/$id") }
                            )
                        }
                        composable(TopDestination.PROFILE.route) {
                            ProfileScreen(
                                displayName = displayName,
                                email = email,
                                viewModel = directoryViewModel,
                                onOpenProvider = { id -> navController.navigate("provider/$id") },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }
                        composable(
                            route = ROUTE_PROVIDER_DETAIL,
                            arguments = listOf(navArgument("providerId") { type = NavType.StringType })
                        ) { entry ->
                            val providerId = entry.arguments?.getString("providerId").orEmpty()
                            ProviderDetailScreen(
                                providerId = providerId,
                                viewModel = directoryViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
