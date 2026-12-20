package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SwapHorizontalCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHorizontalCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.BelgaumSwapsRepository
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.SwapRequestStatus
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.ExploreFilterType
import com.example.ui.MarketplaceViewModel
import com.example.ui.screens.AddItemScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RequestChatScreen
import com.example.ui.screens.SwapsHubScreen
import com.example.ui.theme.BelgaumSwapsTheme
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GiveawayAmber
import com.example.ui.theme.MintContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_ADD = "add"
const val ROUTE_SWAPS = "swaps"
const val ROUTE_PROFILE = "profile"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_LISTING_DETAIL = "listing/{listingId}"
const val ROUTE_REQUEST_CHAT = "chat/{requestId}"

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelDestination(ROUTE_EXPLORE, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    TopLevelDestination(ROUTE_ADD, "Post", Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_add"),
    TopLevelDestination(ROUTE_SWAPS, "Swaps", Icons.Rounded.SwapHorizontalCircle, Icons.Outlined.SwapHorizontalCircle, "nav_swaps"),
    TopLevelDestination(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BelgaumSwapsTheme {
                BelgaumSwapsRoot()
            }
        }
    }
}

@Composable
fun BelgaumSwapsRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives transition automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedMarketplaceApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?
) {
    val viewModel: MarketplaceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = BelgaumSwapsRepository(db),
                    currentUserId = currentUserId,
                    initialUserName = userDisplayName,
                    initialUserPhotoUrl = userPhotoUrl
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val listingsState by viewModel.listingsState.collectAsStateWithLifecycle()
    val requestsState by viewModel.swapRequestsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()

    val selectedArea by viewModel.selectedArea.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val exploreFilterType by viewModel.exploreFilterType.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var pendingAddType by remember { mutableStateOf(ListingType.SWAP) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.userMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allListings = (listingsState as? UiState.Success)?.data.orEmpty()
    val allRequests = (requestsState as? UiState.Success)?.data.orEmpty()
    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    val unreadNotificationsCount = remember(allNotifications) {
        allNotifications.count { !it.read }
    }
    val pendingIncomingCount = remember(allRequests, currentUserId) {
        allRequests.count {
            it.ownerId == currentUserId && it.statusEnum() == SwapRequestStatus.PENDING
        }
    }

    val topLevelRoutes = remember { TOP_LEVEL_DESTINATIONS.map { it.route }.toSet() }
    val showTopLevelNav = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (dest.route == ROUTE_ADD) {
                                        pendingAddType = ListingType.SWAP
                                    }
                                    navigateTopLevel(dest.route)
                                },
                                icon = {
                                    NavIconWithBadge(
                                        icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        label = dest.label,
                                        badgeCount = if (dest.route == ROUTE_SWAPS) pendingIncomingCount else 0
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = MintContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest.route == ROUTE_ADD) {
                                        pendingAddType = ListingType.SWAP
                                    }
                                    navigateTopLevel(dest.route)
                                },
                                icon = {
                                    NavIconWithBadge(
                                        icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        label = dest.label,
                                        badgeCount = if (dest.route == ROUTE_SWAPS) pendingIncomingCount else 0
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = MintContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                listingsState = listingsState,
                                selectedArea = selectedArea,
                                searchQuery = searchQuery,
                                unreadNotificationsCount = unreadNotificationsCount,
                                onSelectArea = viewModel::selectArea,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onOpenNotifications = { navController.navigate(ROUTE_NOTIFICATIONS) },
                                onActionSwapItems = {
                                    viewModel.selectCategory(null)
                                    viewModel.selectExploreFilterType(ExploreFilterType.SWAP)
                                    navigateTopLevel(ROUTE_EXPLORE)
                                },
                                onActionGiveAwayFree = {
                                    pendingAddType = ListingType.FREE
                                    navigateTopLevel(ROUTE_ADD)
                                },
                                onActionExploreItems = { filterType, category ->
                                    viewModel.selectExploreFilterType(filterType)
                                    viewModel.selectCategory(category)
                                    navigateTopLevel(ROUTE_EXPLORE)
                                },
                                onOpenListing = { listingId ->
                                    navController.navigate("listing/$listingId")
                                },
                                onOpenAddItem = { type ->
                                    pendingAddType = type
                                    navigateTopLevel(ROUTE_ADD)
                                }
                            )
                        }

                        composable(ROUTE_EXPLORE) {
                            ExploreScreen(
                                listingsState = listingsState,
                                selectedArea = selectedArea,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                filterType = exploreFilterType,
                                onSelectArea = viewModel::selectArea,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectFilterType = viewModel::selectExploreFilterType,
                                onOpenListing = { listingId ->
                                    navController.navigate("listing/$listingId")
                                },
                                onOpenAddItem = { type ->
                                    pendingAddType = type
                                    navigateTopLevel(ROUTE_ADD)
                                }
                            )
                        }

                        composable(ROUTE_ADD) {
                            val profileArea = (userProfileState as? UiState.Success)?.data?.belgaumArea.orEmpty()
                            AddItemScreen(
                                initialListingType = pendingAddType,
                                defaultArea = profileArea,
                                isSubmitting = isSubmitting,
                                onPublish = { title, desc, cat, cond, area, type, wanted, flexible, photos, onCleared ->
                                    viewModel.publishListing(
                                        title = title,
                                        description = desc,
                                        category = cat,
                                        condition = cond,
                                        area = area,
                                        listingType = type,
                                        wantedItem = wanted,
                                        flexibleExchange = flexible,
                                        photos = photos
                                    ) { newListingId ->
                                        onCleared()
                                        navController.navigate("listing/$newListingId")
                                    }
                                }
                            )
                        }

                        composable(ROUTE_SWAPS) {
                            SwapsHubScreen(
                                requestsState = requestsState,
                                currentUserId = currentUserId,
                                onOpenChat = { reqId -> navController.navigate("chat/$reqId") },
                                onRespond = viewModel::respondToRequest,
                                onExploreItems = {
                                    viewModel.selectExploreFilterType(ExploreFilterType.ALL)
                                    navigateTopLevel(ROUTE_EXPLORE)
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            val myListings = remember(allListings, currentUserId) {
                                allListings.filter { it.ownerId == currentUserId }
                            }
                            ProfileScreen(
                                userProfileState = userProfileState,
                                fallbackName = userDisplayName,
                                userEmail = userEmail,
                                myListings = myListings,
                                onUpdateProfile = viewModel::updateUserProfile,
                                onOpenListing = { id -> navController.navigate("listing/$id") },
                                onOpenAddItem = { type ->
                                    pendingAddType = type
                                    navigateTopLevel(ROUTE_ADD)
                                },
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }

                        composable(ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() },
                                onOpenNotification = { notif ->
                                    if (!notif.read) {
                                        viewModel.markNotificationRead(notif.id)
                                    }
                                    if (notif.requestId.isNotBlank()) {
                                        navController.navigate("chat/${notif.requestId}")
                                    }
                                },
                                onMarkAllRead = viewModel::markAllNotificationsRead
                            )
                        }

                        composable(
                            route = ROUTE_LISTING_DETAIL,
                            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
                        ) { entry ->
                            val listingId = entry.arguments?.getString("listingId").orEmpty()
                            val listing = remember(allListings, listingId) {
                                allListings.firstOrNull { it.id == listingId }
                            }
                            val myActiveListings = remember(allListings, currentUserId) {
                                allListings.filter {
                                    it.ownerId == currentUserId && it.statusEnum() == ListingStatus.ACTIVE
                                }
                            }
                            ListingDetailScreen(
                                listing = listing,
                                currentUserId = currentUserId,
                                myActiveListings = myActiveListings,
                                isSubmitting = isSubmitting,
                                onBack = { navController.popBackStack() },
                                onSendRequest = viewModel::sendSwapOrFreeRequest,
                                onRequestCreated = { reqId ->
                                    navController.navigate("chat/$reqId")
                                },
                                onMarkCompleted = viewModel::markListingCompleted,
                                onDeleteListing = { id ->
                                    viewModel.deleteListing(id) {
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }

                        composable(
                            route = ROUTE_REQUEST_CHAT,
                            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
                        ) { entry ->
                            val requestId = entry.arguments?.getString("requestId").orEmpty()
                            val request = remember(allRequests, requestId) {
                                allRequests.firstOrNull { it.id == requestId }
                            }
                            val messagesFlow = remember(requestId) {
                                if (requestId.isNotBlank()) viewModel.observeChatMessages(requestId) else null
                            }
                            RequestChatScreen(
                                request = request,
                                currentUserId = currentUserId,
                                messagesFlow = messagesFlow,
                                onBack = { navController.popBackStack() },
                                onRespond = viewModel::respondToRequest,
                                onCancel = viewModel::cancelRequest,
                                onConfirmExchange = viewModel::confirmExchange,
                                onSendMessage = viewModel::sendChatMessage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(containerColor = GiveawayAmber) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        color = CrispWhite
                    )
                }
            }
        }
    ) {
        Icon(imageVector = icon, contentDescription = label)
    }
}
