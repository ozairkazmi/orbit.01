package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.R
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.remote.ThemePreferences
import com.example.data.remote.signOutOrbit
import com.example.data.repository.CommunityRepository
import com.example.data.repository.FeedRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.SafetyRepository
import com.example.data.repository.WorldRepository
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.OrbitErrorRetryCard
import com.example.ui.components.OrbitWordmark
import com.example.ui.components.ReportTargetDialog
import com.example.ui.components.UserAvatar
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.CircleDetailScreen
import com.example.ui.screens.CirclesAndLoopsHubScreen
import com.example.ui.screens.CreatePostBottomSheet
import com.example.ui.screens.ExploreFeedSection
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.LoopDetailScreen
import com.example.ui.screens.MessagesPhaseTwoScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchDiscoveryScreen
import com.example.ui.screens.SettingsAndModerationScreen
import com.example.ui.screens.TopicBranchExplorerScreen
import com.example.ui.screens.WorldDetailScreen
import com.example.ui.screens.WorldsHubScreen
import com.example.ui.viewmodel.MainOrbitViewModel
import com.example.ui.viewmodel.WorldsCirclesViewModel
import com.example.ui.viewmodel.shareTextContent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object OrbitRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val WORLDS = "worlds"
    const val CIRCLES = "circles"
    const val MESSAGES = "messages"
    const val NOTIFICATIONS = "notifications"
    const val SEARCH = "search"
    const val PROFILE = "profile/{userId}"
    const val SETTINGS = "settings"
    const val WORLD_DETAIL = "world/{worldId}"
    const val TOPIC_BRANCHES = "topic/{topicId}"
    const val CIRCLE_DETAIL = "circle/{circleId}"
    const val LOOP_DETAIL = "loop/{loopId}"

    fun profile(userId: String) = "profile/$userId"
    fun worldDetail(worldId: String) = "world/$worldId"
    fun topicBranches(topicId: String) = "topic/$topicId"
    fun circleDetail(circleId: String) = "circle/$circleId"
    fun loopDetail(loopId: String) = "loop/$loopId"
}

@Composable
fun OrbitRootApp(
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthLandingScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedOrbitShell(
                currentUserId = uid,
                themeMode = themeMode,
                onThemeChanged = onThemeChanged
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedOrbitShell(
    currentUserId: String,
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val mainVm: MainOrbitViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainOrbitViewModel(
                    currentUserId = currentUserId,
                    profileRepository = ProfileRepository(db),
                    feedRepository = FeedRepository(db),
                    safetyRepository = SafetyRepository(db),
                    themePreferences = ThemePreferences(app)
                )
            }
        }
    )

    val worldsVm: WorldsCirclesViewModel = viewModel(
        key = "wc_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                WorldsCirclesViewModel(
                    worldRepository = WorldRepository(db),
                    communityRepository = CommunityRepository(db)
                )
            }
        }
    )

    val myProfileState by mainVm.myProfile.collectAsStateWithLifecycle()

    when (val pState = myProfileState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
            OrbitErrorRetryCard(message = pState.message)
        }
        is UiState.Success -> {
            val myProfile = pState.data
            if (myProfile == null) {
                OnboardingProfileScreen(
                    onComplete = { display, user, bio, ints ->
                        mainVm.completeOnboarding(display, user, bio, ints)
                    }
                )
            } else {
                OrbitMainScaffold(
                    myProfile = myProfile,
                    mainVm = mainVm,
                    worldsVm = worldsVm,
                    themeMode = themeMode,
                    onThemeChanged = onThemeChanged,
                    onSignOut = {
                        signOutOrbit(credentialManager, scope)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrbitMainScaffold(
    myProfile: PublicProfile,
    mainVm: MainOrbitViewModel,
    worldsVm: WorldsCirclesViewModel,
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: OrbitRoutes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val feedback by mainVm.feedbackMessage.collectAsStateWithLifecycle()
    val wcMessage by worldsVm.actionMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            mainVm.clearFeedback()
        }
    }
    LaunchedEffect(wcMessage) {
        wcMessage?.let {
            snackbarHostState.showSnackbar(it)
            worldsVm.clearMessage()
        }
    }

    val followingPostsState by mainVm.chronologicalFollowingPosts.collectAsStateWithLifecycle()
    val publicPostsState by mainVm.publicPosts.collectAsStateWithLifecycle()
    val allProfilesState by mainVm.allProfiles.collectAsStateWithLifecycle()
    val mySettingsState by mainVm.mySettings.collectAsStateWithLifecycle()
    val following by mainVm.following.collectAsStateWithLifecycle()
    val blocks by mainVm.blocks.collectAsStateWithLifecycle()
    val mutes by mainVm.mutes.collectAsStateWithLifecycle()
    val bookmarks by mainVm.bookmarks.collectAsStateWithLifecycle()
    val likedPostIds by mainVm.likedPostIds.collectAsStateWithLifecycle()
    val pollVotesByPostId by mainVm.pollVotesByPostId.collectAsStateWithLifecycle()
    val notificationsState by mainVm.notifications.collectAsStateWithLifecycle()
    val commentsState by mainVm.selectedPostComments.collectAsStateWithLifecycle()
    val isAdmin by mainVm.isAdmin.collectAsStateWithLifecycle()
    val adminReportsState by mainVm.adminReports.collectAsStateWithLifecycle()

    val worldsState by worldsVm.worlds.collectAsStateWithLifecycle()
    val topicsState by worldsVm.topics.collectAsStateWithLifecycle()
    val branchesState by worldsVm.branches.collectAsStateWithLifecycle()
    val branchContributionsState by worldsVm.branchContributions.collectAsStateWithLifecycle()
    val circlesState by worldsVm.circles.collectAsStateWithLifecycle()
    val openLoopsState by worldsVm.openLoops.collectAsStateWithLifecycle()
    val followedWorldIds by worldsVm.followedWorldIds.collectAsStateWithLifecycle()
    val followedLoopIds by worldsVm.followedLoopIds.collectAsStateWithLifecycle()
    val selectedCircleMembers by worldsVm.selectedCircleMembers.collectAsStateWithLifecycle()
    val selectedLoopContributions by worldsVm.selectedLoopContributions.collectAsStateWithLifecycle()

    val publicPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()
    val allProfiles = (allProfilesState as? UiState.Success)?.data.orEmpty()
    val worldsList = (worldsState as? UiState.Success)?.data.orEmpty()
    val topicsList = (topicsState as? UiState.Success)?.data.orEmpty()
    val branchesList = (branchesState as? UiState.Success)?.data.orEmpty()
    val branchContributionsList = (branchContributionsState as? UiState.Success)?.data.orEmpty()
    val circlesList = (circlesState as? UiState.Success)?.data.orEmpty()
    val loopsList = (openLoopsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    LaunchedEffect(publicPosts.size) {
        if (publicPosts.isNotEmpty()) mainVm.syncPostInteractions(publicPosts)
    }
    LaunchedEffect(worldsList.size) {
        if (worldsList.isNotEmpty()) worldsVm.syncWorldMemberships(worldsList)
    }
    LaunchedEffect(loopsList.size) {
        if (loopsList.isNotEmpty()) worldsVm.syncLoopMemberships(loopsList)
    }

    var showCreatePostSheet by remember { mutableStateOf(false) }
    var activeCommentPost by remember { mutableStateOf<Post?>(null) }
    var reportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp
        val isExpandedDesktop = maxWidth >= 1024.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    title = { OrbitWordmark() },
                    actions = {
                        IconButton(
                            onClick = { navigateTopLevel(OrbitRoutes.SEARCH) },
                            modifier = Modifier.testTag("top_search_button")
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search Orbit")
                        }
                        IconButton(
                            onClick = { navigateTopLevel(OrbitRoutes.MESSAGES) },
                            modifier = Modifier.testTag("top_messages_button")
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Messages")
                        }
                        if (!isWideScreen) {
                            IconButton(
                                onClick = { navigateTopLevel(OrbitRoutes.NOTIFICATIONS) },
                                modifier = Modifier.testTag("top_notifications_button")
                            ) {
                                BadgedBox(badge = { if (unreadNotifCount > 0) Badge { Text("$unreadNotifCount") } }) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                                }
                            }
                            IconButton(
                                onClick = { navigateTopLevel(OrbitRoutes.SETTINGS) },
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                            }
                        }
                        Box(Modifier.padding(end = 8.dp)) {
                            UserAvatar(
                                displayName = myProfile.displayName,
                                avatarUrl = myProfile.avatarUrl,
                                size = 34.dp,
                                onClick = { navController.navigate(OrbitRoutes.profile(myProfile.userId)) }
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreatePostSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("create_fab")
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Create post")
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == OrbitRoutes.HOME,
                            onClick = { navigateTopLevel(OrbitRoutes.HOME) },
                            icon = { Icon(if (currentRoute == OrbitRoutes.HOME) Icons.Default.Home else Icons.Outlined.Home, contentDescription = "Home") },
                            label = { Text("Home") },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = currentRoute == OrbitRoutes.EXPLORE,
                            onClick = { navigateTopLevel(OrbitRoutes.EXPLORE) },
                            icon = { Icon(if (currentRoute == OrbitRoutes.EXPLORE) Icons.Default.Explore else Icons.Outlined.Explore, contentDescription = "Explore") },
                            label = { Text("Explore") },
                            modifier = Modifier.testTag("nav_explore")
                        )
                        NavigationBarItem(
                            selected = currentRoute.startsWith("world") || currentRoute.startsWith("topic"),
                            onClick = { navigateTopLevel(OrbitRoutes.WORLDS) },
                            icon = { Icon(if (currentRoute.startsWith("world")) Icons.Default.Public else Icons.Outlined.Public, contentDescription = "Worlds") },
                            label = { Text("Worlds") },
                            modifier = Modifier.testTag("nav_worlds")
                        )
                        NavigationBarItem(
                            selected = currentRoute.startsWith("circle") || currentRoute.startsWith("loop"),
                            onClick = { navigateTopLevel(OrbitRoutes.CIRCLES) },
                            icon = { Icon(if (currentRoute.startsWith("circle")) Icons.Default.Groups else Icons.Outlined.Groups, contentDescription = "Circles") },
                            label = { Text("Circles") },
                            modifier = Modifier.testTag("nav_circles")
                        )
                        NavigationBarItem(
                            selected = currentRoute.startsWith("profile"),
                            onClick = { navController.navigate(OrbitRoutes.profile(myProfile.userId)) },
                            icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile") },
                            label = { Text("Profile") },
                            modifier = Modifier.testTag("nav_profile")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = currentRoute == OrbitRoutes.HOME,
                            onClick = { navigateTopLevel(OrbitRoutes.HOME) },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home") }
                        )
                        NavigationRailItem(
                            selected = currentRoute == OrbitRoutes.EXPLORE,
                            onClick = { navigateTopLevel(OrbitRoutes.EXPLORE) },
                            icon = { Icon(Icons.Default.Explore, contentDescription = "Explore") },
                            label = { Text("Explore") }
                        )
                        NavigationRailItem(
                            selected = currentRoute.startsWith("world") || currentRoute.startsWith("topic"),
                            onClick = { navigateTopLevel(OrbitRoutes.WORLDS) },
                            icon = { Icon(Icons.Default.Public, contentDescription = "Worlds") },
                            label = { Text("Worlds") }
                        )
                        NavigationRailItem(
                            selected = currentRoute.startsWith("circle") || currentRoute.startsWith("loop"),
                            onClick = { navigateTopLevel(OrbitRoutes.CIRCLES) },
                            icon = { Icon(Icons.Default.Groups, contentDescription = "Circles") },
                            label = { Text("Circles") }
                        )
                        NavigationRailItem(
                            selected = currentRoute == OrbitRoutes.MESSAGES,
                            onClick = { navigateTopLevel(OrbitRoutes.MESSAGES) },
                            icon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Messages") },
                            label = { Text("Messages") }
                        )
                        NavigationRailItem(
                            selected = currentRoute == OrbitRoutes.NOTIFICATIONS,
                            onClick = { navigateTopLevel(OrbitRoutes.NOTIFICATIONS) },
                            icon = {
                                BadgedBox(badge = { if (unreadNotifCount > 0) Badge { Text("$unreadNotifCount") } }) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                }
                            },
                            label = { Text("Alerts") }
                        )
                        NavigationRailItem(
                            selected = currentRoute.startsWith("profile"),
                            onClick = { navController.navigate(OrbitRoutes.profile(myProfile.userId)) },
                            icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile") },
                            label = { Text("Profile") }
                        )
                        NavigationRailItem(
                            selected = currentRoute == OrbitRoutes.SETTINGS,
                            onClick = { navigateTopLevel(OrbitRoutes.SETTINGS) },
                            icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                            label = { Text("Settings") }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = OrbitRoutes.HOME
                        ) {
                            composable(OrbitRoutes.HOME) {
                                HomeFeedScreen(
                                    currentProfile = myProfile,
                                    followingPostsState = followingPostsState,
                                    publicPostsState = publicPostsState,
                                    allProfilesState = allProfilesState,
                                    worldsState = worldsState,
                                    topicsState = topicsState,
                                    circlesState = circlesState,
                                    likedPostIds = likedPostIds,
                                    bookmarks = bookmarks,
                                    pollVotesByPostId = pollVotesByPostId,
                                    followedWorldIds = followedWorldIds,
                                    onOpenCreate = { showCreatePostSheet = true },
                                    onOpenWorld = { navController.navigate(OrbitRoutes.worldDetail(it)) },
                                    onOpenTopic = { navController.navigate(OrbitRoutes.topicBranches(it)) },
                                    onOpenCircle = { navController.navigate(OrbitRoutes.circleDetail(it)) },
                                    onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) },
                                    onLikePost = { mainVm.toggleLike(myProfile, it) },
                                    onCommentPost = { post ->
                                        activeCommentPost = post
                                        mainVm.openCommentsForPost(post.id)
                                    },
                                    onSharePost = { mainVm.incrementShare(it.id) },
                                    onBookmarkPost = { post, bookmarked -> mainVm.toggleBookmark(post.id, bookmarked) },
                                    onVotePoll = { post, idx -> mainVm.voteOnPoll(post, idx) },
                                    onReportPost = { reportTarget = "post" to it.id },
                                    onBlockAuthor = { post ->
                                        allProfiles.firstOrNull { it.userId == post.authorId }?.let { mainVm.toggleBlock(it, false) }
                                    },
                                    onMuteAuthor = { post ->
                                        allProfiles.firstOrNull { it.userId == post.authorId }?.let { mainVm.toggleMute(it, false) }
                                    },
                                    onDeletePost = { mainVm.deletePost(it.id) },
                                    onFollowWorld = { worldsVm.toggleFollowWorld(it) },
                                    onBootstrapStarterWorlds = { worldsVm.bootstrapStarterWorlds(myProfile) }
                                )
                            }

                            composable(OrbitRoutes.EXPLORE) {
                                ExploreFeedSection(
                                    currentProfile = myProfile,
                                    publicPostsState = publicPostsState,
                                    allProfilesState = allProfilesState,
                                    worldsState = worldsState,
                                    topicsState = topicsState,
                                    circlesState = circlesState,
                                    likedPostIds = likedPostIds,
                                    bookmarkedIds = bookmarks.map { it.postId }.toSet(),
                                    pollVotesByPostId = pollVotesByPostId,
                                    onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) },
                                    onOpenWorld = { navController.navigate(OrbitRoutes.worldDetail(it)) },
                                    onOpenTopic = { navController.navigate(OrbitRoutes.topicBranches(it)) },
                                    onOpenCircle = { navController.navigate(OrbitRoutes.circleDetail(it)) },
                                    onLikePost = { mainVm.toggleLike(myProfile, it) },
                                    onCommentPost = { post ->
                                        activeCommentPost = post
                                        mainVm.openCommentsForPost(post.id)
                                    },
                                    onSharePost = { mainVm.incrementShare(it.id) },
                                    onBookmarkPost = { post, b -> mainVm.toggleBookmark(post.id, b) },
                                    onVotePoll = { post, idx -> mainVm.voteOnPoll(post, idx) },
                                    onReportPost = { reportTarget = "post" to it.id },
                                    onBlockAuthor = { post ->
                                        allProfiles.firstOrNull { it.userId == post.authorId }?.let { mainVm.toggleBlock(it, false) }
                                    },
                                    onMuteAuthor = { post ->
                                        allProfiles.firstOrNull { it.userId == post.authorId }?.let { mainVm.toggleMute(it, false) }
                                    },
                                    onDeletePost = { mainVm.deletePost(it.id) }
                                )
                            }

                            composable(OrbitRoutes.WORLDS) {
                                WorldsHubScreen(
                                    worldsState = worldsState,
                                    topicsState = topicsState,
                                    followedWorldIds = followedWorldIds,
                                    onOpenWorld = { navController.navigate(OrbitRoutes.worldDetail(it)) },
                                    onOpenTopic = { navController.navigate(OrbitRoutes.topicBranches(it)) },
                                    onToggleFollowWorld = { worldsVm.toggleFollowWorld(it) },
                                    onCreateWorld = { n, d, c -> worldsVm.createWorld(n, d, c) },
                                    onBootstrapStarterWorlds = { worldsVm.bootstrapStarterWorlds(myProfile) }
                                )
                            }

                            composable(
                                OrbitRoutes.WORLD_DETAIL,
                                arguments = listOf(navArgument("worldId") { type = NavType.StringType })
                            ) { entry ->
                                val worldId = entry.arguments?.getString("worldId").orEmpty()
                                val world = worldsList.firstOrNull { it.id == worldId }
                                if (world != null) {
                                    WorldDetailScreen(
                                        world = world,
                                        topics = topicsList.filter { it.worldId == worldId },
                                        worldPosts = publicPosts.filter { it.worldId == worldId },
                                        currentUserId = myProfile.userId,
                                        isFollowing = worldId in followedWorldIds,
                                        likedPostIds = likedPostIds,
                                        bookmarkedIds = bookmarks.map { it.postId }.toSet(),
                                        pollVotesByPostId = pollVotesByPostId,
                                        onBack = { navController.popBackStack() },
                                        onToggleFollow = { worldsVm.toggleFollowWorld(world) },
                                        onOpenTopic = { navController.navigate(OrbitRoutes.topicBranches(it)) },
                                        onCreateTopic = { t, s, b -> worldsVm.createTopicWithBranches(world, myProfile, t, s, b) },
                                        onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) },
                                        onLikePost = { mainVm.toggleLike(myProfile, it) },
                                        onCommentPost = { post ->
                                            activeCommentPost = post
                                            mainVm.openCommentsForPost(post.id)
                                        },
                                        onSharePost = {
                                            mainVm.incrementShare(it.id)
                                            shareTextContent(context, "Orbit Post", it.text)
                                        },
                                        onBookmarkPost = { p, b -> mainVm.toggleBookmark(p.id, b) },
                                        onVotePoll = { p, i -> mainVm.voteOnPoll(p, i) },
                                        onReportPost = { reportTarget = "post" to it.id },
                                        onBlockAuthor = { p -> allProfiles.firstOrNull { it.userId == p.authorId }?.let { mainVm.toggleBlock(it, false) } },
                                        onMuteAuthor = { p -> allProfiles.firstOrNull { it.userId == p.authorId }?.let { mainVm.toggleMute(it, false) } },
                                        onDeletePost = { mainVm.deletePost(it.id) }
                                    )
                                }
                            }

                            composable(
                                OrbitRoutes.TOPIC_BRANCHES,
                                arguments = listOf(navArgument("topicId") { type = NavType.StringType })
                            ) { entry ->
                                val topicId = entry.arguments?.getString("topicId").orEmpty()
                                val topic = topicsList.firstOrNull { it.id == topicId }
                                if (topic != null) {
                                    TopicBranchExplorerScreen(
                                        topic = topic,
                                        branches = branchesList.filter { it.topicId == topicId },
                                        contributions = branchContributionsList.filter { it.topicId == topicId },
                                        onBack = { navController.popBackStack() },
                                        onCreateBranch = { stance, desc, accent, parentId ->
                                            worldsVm.createBranch(topic, myProfile, stance, desc, accent, parentId)
                                        },
                                        onAddContribution = { branch, text ->
                                            worldsVm.addBranchContribution(branch, myProfile, text)
                                        },
                                        onUpvoteBranch = { worldsVm.upvoteBranch(it) },
                                        onUpvoteContribution = { worldsVm.upvoteContribution(it) },
                                        onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) }
                                    )
                                }
                            }

                            composable(OrbitRoutes.CIRCLES) {
                                CirclesAndLoopsHubScreen(
                                    circlesState = circlesState,
                                    loopsState = openLoopsState,
                                    followedLoopIds = followedLoopIds,
                                    onOpenCircle = { navController.navigate(OrbitRoutes.circleDetail(it)) },
                                    onOpenLoop = { navController.navigate(OrbitRoutes.loopDetail(it)) },
                                    onCreateCircle = { n, d, c, r, p -> worldsVm.createCircle(myProfile, n, d, c, r, p) },
                                    onCreateLoop = { t, p, inv -> worldsVm.createOpenLoop(myProfile, t, p, inv) },
                                    onToggleFollowLoop = { worldsVm.toggleFollowLoop(it) }
                                )
                            }

                            composable(
                                OrbitRoutes.CIRCLE_DETAIL,
                                arguments = listOf(navArgument("circleId") { type = NavType.StringType })
                            ) { entry ->
                                val circleId = entry.arguments?.getString("circleId").orEmpty()
                                LaunchedEffect(circleId) { worldsVm.selectCircle(circleId) }
                                val circle = circlesList.firstOrNull { it.id == circleId }
                                if (circle != null) {
                                    CircleDetailScreen(
                                        circle = circle,
                                        membersState = selectedCircleMembers,
                                        circlePosts = publicPosts.filter { it.circleId == circleId },
                                        currentProfile = myProfile,
                                        likedPostIds = likedPostIds,
                                        bookmarkedIds = bookmarks.map { it.postId }.toSet(),
                                        pollVotesByPostId = pollVotesByPostId,
                                        onBack = { navController.popBackStack() },
                                        onToggleJoin = { isMem -> worldsVm.toggleJoinCircle(circle, myProfile, isMem) },
                                        onPromoteMember = { member, role -> worldsVm.updateCircleMemberRole(circleId, member.userId, role) },
                                        onRemoveMember = { member -> worldsVm.removeCircleMember(circle, member.userId) },
                                        onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) },
                                        onLikePost = { mainVm.toggleLike(myProfile, it) },
                                        onCommentPost = { post ->
                                            activeCommentPost = post
                                            mainVm.openCommentsForPost(post.id)
                                        },
                                        onSharePost = {
                                            mainVm.incrementShare(it.id)
                                            shareTextContent(context, "Orbit Circle Post", it.text)
                                        },
                                        onBookmarkPost = { p, b -> mainVm.toggleBookmark(p.id, b) },
                                        onVotePoll = { p, i -> mainVm.voteOnPoll(p, i) },
                                        onReportPost = { reportTarget = "post" to it.id },
                                        onBlockAuthor = { p -> allProfiles.firstOrNull { it.userId == p.authorId }?.let { mainVm.toggleBlock(it, false) } },
                                        onMuteAuthor = { p -> allProfiles.firstOrNull { it.userId == p.authorId }?.let { mainVm.toggleMute(it, false) } },
                                        onDeletePost = { mainVm.deletePost(it.id) }
                                    )
                                }
                            }

                            composable(
                                OrbitRoutes.LOOP_DETAIL,
                                arguments = listOf(navArgument("loopId") { type = NavType.StringType })
                            ) { entry ->
                                val loopId = entry.arguments?.getString("loopId").orEmpty()
                                LaunchedEffect(loopId) { worldsVm.selectLoop(loopId) }
                                val loop = loopsList.firstOrNull { it.id == loopId }
                                if (loop != null) {
                                    LoopDetailScreen(
                                        loop = loop,
                                        contributionsState = selectedLoopContributions,
                                        isFollowing = loopId in followedLoopIds,
                                        onBack = { navController.popBackStack() },
                                        onToggleFollow = { worldsVm.toggleFollowLoop(loop) },
                                        onAddContribution = { content, media, existing ->
                                            worldsVm.addLoopContribution(loop, myProfile, content, media, existing)
                                        },
                                        onVoteContribution = { contribId -> worldsVm.voteLoopContribution(loopId, contribId) },
                                        onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) }
                                    )
                                }
                            }

                            composable(OrbitRoutes.MESSAGES) {
                                MessagesPhaseTwoScreen()
                            }

                            composable(OrbitRoutes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    notificationsState = notificationsState,
                                    onMarkRead = { mainVm.markNotificationRead(it) },
                                    onMarkAllRead = { mainVm.markAllNotificationsRead(it) },
                                    onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) }
                                )
                            }

                            composable(OrbitRoutes.SEARCH) {
                                SearchDiscoveryScreen(
                                    profiles = allProfiles,
                                    posts = publicPosts,
                                    worlds = worldsList,
                                    circles = circlesList,
                                    topics = topicsList,
                                    onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) },
                                    onOpenWorld = { navController.navigate(OrbitRoutes.worldDetail(it)) },
                                    onOpenCircle = { navController.navigate(OrbitRoutes.circleDetail(it)) },
                                    onOpenTopic = { navController.navigate(OrbitRoutes.topicBranches(it)) }
                                )
                            }

                            composable(
                                OrbitRoutes.PROFILE,
                                arguments = listOf(navArgument("userId") { type = NavType.StringType })
                            ) { entry ->
                                val targetId = entry.arguments?.getString("userId") ?: myProfile.userId
                                val targetProfile = if (targetId == myProfile.userId) myProfile
                                else allProfiles.firstOrNull { it.userId == targetId } ?: myProfile
                                val isOwn = targetProfile.userId == myProfile.userId
                                val isFollowingUser = following.any { it.targetUserId == targetProfile.userId }
                                val isBlockedUser = blocks.any { it.targetUserId == targetProfile.userId }

                                ProfileScreen(
                                    profile = targetProfile,
                                    signedInUserId = myProfile.userId,
                                    isOwnProfile = isOwn,
                                    isFollowing = isFollowingUser,
                                    isBlocked = isBlockedUser,
                                    allPosts = publicPosts,
                                    bookmarks = bookmarks,
                                    worlds = worldsList,
                                    likedPostIds = likedPostIds,
                                    pollVotesByPostId = pollVotesByPostId,
                                    showBackButton = !isOwn,
                                    onBack = { navController.popBackStack() },
                                    onFollowToggle = { mainVm.toggleFollow(myProfile, targetProfile, isFollowingUser) },
                                    onBlockToggle = { mainVm.toggleBlock(targetProfile, isBlockedUser) },
                                    onReportProfile = { reportTarget = "user" to targetProfile.userId },
                                    onEditProfile = { d, u, b, l, w, ints, av, sl, priv ->
                                        mainVm.updateProfile(myProfile, d, u, b, l, w, ints, av, sl, priv)
                                    },
                                    onOpenWorld = { navController.navigate(OrbitRoutes.worldDetail(it)) },
                                    onOpenProfile = { navController.navigate(OrbitRoutes.profile(it)) },
                                    onLikePost = { mainVm.toggleLike(myProfile, it) },
                                    onCommentPost = { post ->
                                        activeCommentPost = post
                                        mainVm.openCommentsForPost(post.id)
                                    },
                                    onSharePost = {
                                        mainVm.incrementShare(it.id)
                                        shareTextContent(context, "Orbit Post", it.text)
                                    },
                                    onBookmarkPost = { p, b -> mainVm.toggleBookmark(p.id, b) },
                                    onVotePoll = { p, i -> mainVm.voteOnPoll(p, i) },
                                    onReportPost = { reportTarget = "post" to it.id },
                                    onBlockAuthor = { p -> allProfiles.firstOrNull { it.userId == p.authorId }?.let { mainVm.toggleBlock(it, false) } },
                                    onMuteAuthor = { p -> allProfiles.firstOrNull { it.userId == p.authorId }?.let { mainVm.toggleMute(it, false) } },
                                    onDeletePost = { mainVm.deletePost(it.id) }
                                )
                            }

                            composable(OrbitRoutes.SETTINGS) {
                                val settingsObj = (mySettingsState as? UiState.Success)?.data
                                SettingsAndModerationScreen(
                                    profile = myProfile,
                                    settings = settingsObj,
                                    currentThemeMode = themeMode,
                                    blocks = blocks,
                                    mutes = mutes,
                                    isAdmin = isAdmin,
                                    adminReportsState = adminReportsState,
                                    onThemeChanged = onThemeChanged,
                                    onSavePreferences = { m, f, lc, w, tm -> mainVm.updateSettings(m, f, lc, w, tm) },
                                    onUnblockUser = { rel ->
                                        mainVm.toggleBlock(
                                            PublicProfile(userId = rel.targetUserId, username = rel.targetUsername ?: rel.targetUserId),
                                            true
                                        )
                                    },
                                    onUnmuteUser = { rel ->
                                        mainVm.toggleMute(
                                            PublicProfile(userId = rel.targetUserId, username = rel.targetUsername ?: rel.targetUserId),
                                            true
                                        )
                                    },
                                    onSetDeactivated = { mainVm.setDeactivated(it) },
                                    onDeleteAccount = { mainVm.deleteAccountData(myProfile.username, onSignOut) },
                                    onResolveAdminReport = { r, s, rem -> mainVm.resolveAdminReport(r, s, rem) },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }

                // Optional Discovery Pane on Expanded Tablets / Desktops
                if (isExpandedDesktop) {
                    Surface(
                        modifier = Modifier
                            .width(290.dp)
                            .fillMaxHeight()
                            .padding(12.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Orbit Discovery", style = MaterialTheme.typography.titleMedium)
                            worldsList.take(4).forEach { w ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { navController.navigate(OrbitRoutes.worldDetail(w.id)) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(w.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${w.membersCount} explorers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.size(8.dp))
                            Text("Active Open Loops", style = MaterialTheme.typography.titleMedium)
                            loopsList.take(3).forEach { l ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { navController.navigate(OrbitRoutes.loopDetail(l.id)) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(l.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${l.contributionsCount} contributions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePostSheet) {
        CreatePostBottomSheet(
            worlds = worldsList,
            circles = circlesList,
            onDismiss = { showCreatePostSheet = false },
            onCreatePost = { type, text, media, world, circle, pollQ, pollOpts ->
                mainVm.createPost(
                    author = myProfile,
                    postType = type,
                    text = text,
                    mediaUrl = media,
                    worldId = world?.id,
                    worldName = world?.name,
                    circleId = circle?.id,
                    circleName = circle?.name,
                    pollQuestion = pollQ,
                    pollOptions = pollOpts,
                    onSuccess = { showCreatePostSheet = false }
                )
            }
        )
    }

    if (activeCommentPost != null) {
        CommentsBottomSheet(
            post = activeCommentPost!!,
            commentsState = commentsState,
            onDismiss = {
                activeCommentPost = null
                mainVm.openCommentsForPost(null)
            },
            onAddComment = { text, parentId ->
                mainVm.addComment(myProfile, activeCommentPost!!, text, parentId)
            }
        )
    }

    if (reportTarget != null) {
        val (type, id) = reportTarget!!
        ReportTargetDialog(
            targetLabel = type,
            onDismiss = { reportTarget = null },
            onSubmit = { reason, details ->
                mainVm.submitReport(type, id, reason, details)
                reportTarget = null
            }
        )
    }
}
