package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Bookmark
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.SafetyReport
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserRelation
import com.example.data.model.UserSettings
import com.example.data.model.World
import com.example.ui.components.OrbitEmptyStateCard
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.OrbitElectricBlue
import com.example.ui.theme.OrbitViolet
import com.example.ui.viewmodel.copyPickerMediaToAppStorage
import com.example.ui.viewmodel.formatJoinDate
import com.example.ui.viewmodel.shareTextContent

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PublicProfile,
    signedInUserId: String,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    isBlocked: Boolean,
    allPosts: List<Post>,
    bookmarks: List<Bookmark>,
    worlds: List<World>,
    likedPostIds: Set<String>,
    pollVotesByPostId: Map<String, Int>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onFollowToggle: () -> Unit,
    onBlockToggle: () -> Unit,
    onReportProfile: () -> Unit,
    onEditProfile: (
        displayName: String,
        username: String,
        bio: String,
        location: String,
        website: String,
        interests: List<String>,
        avatarUrl: String?,
        showLikesPublicly: Boolean,
        privateAccount: Boolean,
    ) -> Unit,
    onOpenWorld: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onLikePost: (Post) -> Unit,
    onCommentPost: (Post) -> Unit,
    onSharePost: (Post) -> Unit,
    onBookmarkPost: (Post, Boolean) -> Unit,
    onVotePoll: (Post, Int) -> Unit,
    onReportPost: (Post) -> Unit,
    onBlockAuthor: (Post) -> Unit,
    onMuteAuthor: (Post) -> Unit,
    onDeletePost: (Post) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    val tabs = listOf("Posts", "Discussions", "Media", "Likes", "Worlds")

    val userPosts = remember(allPosts, profile.userId) {
        allPosts.filter { it.authorId == profile.userId }
    }
    val bookmarkedIds = bookmarks.map { it.postId }.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.linearGradient(listOf(OrbitElectricBlue.copy(alpha = 0.75f), OrbitViolet.copy(alpha = 0.85f)))
                    )
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    UserAvatar(displayName = profile.displayName, avatarUrl = profile.avatarUrl, size = 72.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                shareTextContent(context, "${profile.displayName} on Orbit", "Follow @${profile.username} on Orbit!")
                            }
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share profile", modifier = Modifier.size(16.dp))
                        }
                        if (isOwnProfile) {
                            Button(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit")
                            }
                        } else {
                            if (isFollowing) {
                                OutlinedButton(onClick = onFollowToggle) { Text("Following") }
                            } else {
                                Button(onClick = onFollowToggle) { Text("Follow") }
                            }
                            IconButton(onClick = onBlockToggle) {
                                Icon(
                                    Icons.Outlined.Block,
                                    contentDescription = if (isBlocked) "Unblock" else "Block user",
                                    tint = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onReportProfile) {
                                Icon(Icons.Outlined.Flag, contentDescription = "Report user")
                            }
                        }
                    }
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        if (profile.privateAccount) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Private profile", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("@${profile.username}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }

                if (!profile.bio.isNullOrBlank()) {
                    Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!profile.location.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(profile.location, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!profile.website.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(profile.website, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Joined ${formatJoinDate(profile.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    StatCounter(profile.followersCount, "Followers")
                    StatCounter(profile.followingCount, "Following")
                    StatCounter(userPosts.size.toLong(), "Posts")
                }

                if (profile.interests.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        profile.interests.forEach { tag ->
                            AssistChip(onClick = {}, label = { Text(tag, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        }

        item {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                tabs.forEachIndexed { index, label ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(label) })
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (userPosts.isEmpty()) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            OrbitEmptyStateCard(Icons.Outlined.Edit, "No posts yet", "Posts shared by @${profile.username} will appear here.")
                        }
                    }
                } else {
                    items(userPosts, key = { it.id }) { post ->
                        val isBookmarked = post.id in bookmarkedIds
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            PostCard(
                                post = post,
                                currentUserId = signedInUserId,
                                isLiked = post.id in likedPostIds,
                                isBookmarked = isBookmarked,
                                votedPollOption = pollVotesByPostId[post.id],
                                onAuthorClick = onOpenProfile,
                                onLikeClick = { onLikePost(post) },
                                onCommentClick = { onCommentPost(post) },
                                onShareClick = { onSharePost(post) },
                                onBookmarkClick = { onBookmarkPost(post, isBookmarked) },
                                onVotePoll = { idx -> onVotePoll(post, idx) },
                                onReportClick = { onReportPost(post) },
                                onBlockAuthorClick = { onBlockAuthor(post) },
                                onMuteAuthorClick = { onMuteAuthor(post) },
                                onDeleteClick = { onDeletePost(post) }
                            )
                        }
                    }
                }
            }

            1 -> {
                val discussions = userPosts.filter { it.postType == "discussion" || it.postType == "poll" }
                if (discussions.isEmpty()) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            OrbitEmptyStateCard(Icons.Outlined.Edit, "No discussions or polls", "Discussions and polls created here appear in this tab.")
                        }
                    }
                } else {
                    items(discussions, key = { it.id }) { post ->
                        val isBookmarked = post.id in bookmarkedIds
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            PostCard(
                                post = post,
                                currentUserId = signedInUserId,
                                isLiked = post.id in likedPostIds,
                                isBookmarked = isBookmarked,
                                votedPollOption = pollVotesByPostId[post.id],
                                onAuthorClick = onOpenProfile,
                                onLikeClick = { onLikePost(post) },
                                onCommentClick = { onCommentPost(post) },
                                onShareClick = { onSharePost(post) },
                                onBookmarkClick = { onBookmarkPost(post, isBookmarked) },
                                onVotePoll = { idx -> onVotePoll(post, idx) },
                                onReportClick = { onReportPost(post) },
                                onBlockAuthorClick = { onBlockAuthor(post) },
                                onMuteAuthorClick = { onMuteAuthor(post) },
                                onDeleteClick = { onDeletePost(post) }
                            )
                        }
                    }
                }
            }

            2 -> {
                val mediaPosts = userPosts.filter { !it.mediaUrl.isNullOrBlank() }
                if (mediaPosts.isEmpty()) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            OrbitEmptyStateCard(Icons.Outlined.Edit, "No media posts yet", "Photos and short videos appear here.")
                        }
                    }
                } else {
                    items(mediaPosts, key = { it.id }) { post ->
                        val isBookmarked = post.id in bookmarkedIds
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            PostCard(
                                post = post,
                                currentUserId = signedInUserId,
                                isLiked = post.id in likedPostIds,
                                isBookmarked = isBookmarked,
                                votedPollOption = pollVotesByPostId[post.id],
                                onAuthorClick = onOpenProfile,
                                onLikeClick = { onLikePost(post) },
                                onCommentClick = { onCommentPost(post) },
                                onShareClick = { onSharePost(post) },
                                onBookmarkClick = { onBookmarkPost(post, isBookmarked) },
                                onVotePoll = { idx -> onVotePoll(post, idx) },
                                onReportClick = { onReportPost(post) },
                                onBlockAuthorClick = { onBlockAuthor(post) },
                                onMuteAuthorClick = { onMuteAuthor(post) },
                                onDeleteClick = { onDeletePost(post) }
                            )
                        }
                    }
                }
            }

            3 -> {
                if (!isOwnProfile && !profile.showLikesPublicly) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            OrbitEmptyStateCard(
                                icon = Icons.Outlined.Lock,
                                title = "Likes are private",
                                subtitle = "@${profile.username} keeps their liked posts private by default."
                            )
                        }
                    }
                } else if (!isOwnProfile) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            OrbitEmptyStateCard(
                                icon = Icons.Outlined.Lock,
                                title = "Public Likes enabled",
                                subtitle = "@${profile.username} shares their likes publicly on their personal activity stream."
                            )
                        }
                    }
                } else {
                    val likedPosts = allPosts.filter { it.id in likedPostIds }
                    if (likedPosts.isEmpty()) {
                        item {
                            Box(Modifier.padding(16.dp)) {
                                OrbitEmptyStateCard(Icons.Outlined.Lock, "No liked posts yet", "Posts you like appear here privately unless you make Likes public in Settings.")
                            }
                        }
                    } else {
                        items(likedPosts, key = { it.id }) { post ->
                            val isBookmarked = post.id in bookmarkedIds
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                PostCard(
                                    post = post,
                                    currentUserId = signedInUserId,
                                    isLiked = true,
                                    isBookmarked = isBookmarked,
                                    votedPollOption = pollVotesByPostId[post.id],
                                    onAuthorClick = onOpenProfile,
                                    onLikeClick = { onLikePost(post) },
                                    onCommentClick = { onCommentPost(post) },
                                    onShareClick = { onSharePost(post) },
                                    onBookmarkClick = { onBookmarkPost(post, isBookmarked) },
                                    onVotePoll = { idx -> onVotePoll(post, idx) },
                                    onReportClick = { onReportPost(post) },
                                    onBlockAuthorClick = { onBlockAuthor(post) },
                                    onMuteAuthorClick = { onMuteAuthor(post) },
                                    onDeleteClick = { onDeletePost(post) }
                                )
                            }
                        }
                    }
                }
            }

            4 -> {
                val createdWorlds = worlds.filter { it.creatorId == profile.userId }
                if (createdWorlds.isEmpty()) {
                    item {
                        Box(Modifier.padding(16.dp)) {
                            OrbitEmptyStateCard(Icons.Outlined.Edit, "No Worlds created yet", "Worlds launched by @${profile.username} appear here.")
                        }
                    }
                } else {
                    items(createdWorlds, key = { it.id }) { world ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            onClick = { onOpenWorld(world.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(world.name, style = MaterialTheme.typography.titleSmall)
                                Text(world.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { dName, uName, bio, loc, web, ints, avatar, showLikes, priv ->
                onEditProfile(dName, uName, bio, loc, web, ints, avatar, showLikes, priv)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun StatCounter(count: Long, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(count.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileDialog(
    profile: PublicProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, List<String>, String?, Boolean, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var displayName by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio.orEmpty()) }
    var location by remember { mutableStateOf(profile.location.orEmpty()) }
    var website by remember { mutableStateOf(profile.website.orEmpty()) }
    var interestsText by remember { mutableStateOf(profile.interests.joinToString(", ")) }
    var avatarUrl by remember { mutableStateOf(profile.avatarUrl) }
    var showLikesPublicly by remember { mutableStateOf(profile.showLikesPublicly) }
    var privateAccount by remember { mutableStateOf(profile.privateAccount) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            avatarUrl = copyPickerMediaToAppStorage(context, uri, "jpg")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Text("Change Profile Photo")
                }
                OutlinedTextField(value = displayName, onValueChange = { if (it.length <= 50) displayName = it }, label = { Text("Display Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_]"), "").take(30) }, label = { Text("Username") }, prefix = { Text("@") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { if (it.length <= 220) bio = it }, label = { Text("Bio") }, maxLines = 3)
                OutlinedTextField(value = location, onValueChange = { if (it.length <= 60) location = it }, label = { Text("Location (optional)") }, singleLine = true)
                OutlinedTextField(value = website, onValueChange = { if (it.length <= 120) website = it }, label = { Text("Website (optional)") }, singleLine = true)
                OutlinedTextField(value = interestsText, onValueChange = { interestsText = it }, label = { Text("Interests (comma-separated)") }, singleLine = true)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Make Likes Public", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = showLikesPublicly, onCheckedChange = { showLikesPublicly = it })
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Private Account", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ints = interestsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
                    onSave(displayName, username, bio, location, website, ints, avatarUrl, showLikesPublicly, privateAccount)
                },
                enabled = displayName.trim().isNotEmpty() && username.length >= 3
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SettingsAndModerationScreen(
    profile: PublicProfile,
    settings: UserSettings?,
    currentThemeMode: ThemeMode,
    blocks: List<UserRelation>,
    mutes: List<UserRelation>,
    isAdmin: Boolean,
    adminReportsState: UiState<List<SafetyReport>>,
    onThemeChanged: (ThemeMode) -> Unit,
    onSavePreferences: (notifyMentions: Boolean, notifyFollows: Boolean, notifyLikesComments: Boolean, notifyWorldActivity: Boolean, themeMode: ThemeMode) -> Unit,
    onUnblockUser: (UserRelation) -> Unit,
    onUnmuteUser: (UserRelation) -> Unit,
    onSetDeactivated: (Boolean) -> Unit,
    onDeleteAccount: () -> Unit,
    onResolveAdminReport: (SafetyReport, status: String, removeContent: Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    var notifyMentions by remember(settings) { mutableStateOf(settings?.notifyMentions ?: true) }
    var notifyFollows by remember(settings) { mutableStateOf(settings?.notifyFollows ?: true) }
    var notifyLikesComments by remember(settings) { mutableStateOf(settings?.notifyLikesComments ?: true) }
    var notifyWorldActivity by remember(settings) { mutableStateOf(settings?.notifyWorldActivity ?: true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Appearance
        item {
            SettingsCard("Appearance") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = currentThemeMode == mode,
                            onClick = {
                                onThemeChanged(mode)
                                onSavePreferences(notifyMentions, notifyFollows, notifyLikesComments, notifyWorldActivity, mode)
                            },
                            label = { Text(mode.label.replace(" Mode", "")) }
                        )
                    }
                }
            }
        }

        // Notification Preferences
        item {
            SettingsCard("Notification Preferences") {
                ToggleRow("Mentions", notifyMentions) {
                    notifyMentions = it
                    onSavePreferences(notifyMentions, notifyFollows, notifyLikesComments, notifyWorldActivity, currentThemeMode)
                }
                ToggleRow("New Followers", notifyFollows) {
                    notifyFollows = it
                    onSavePreferences(notifyMentions, notifyFollows, notifyLikesComments, notifyWorldActivity, currentThemeMode)
                }
                ToggleRow("Likes & Comments", notifyLikesComments) {
                    notifyLikesComments = it
                    onSavePreferences(notifyMentions, notifyFollows, notifyLikesComments, notifyWorldActivity, currentThemeMode)
                }
                ToggleRow("World Activity", notifyWorldActivity) {
                    notifyWorldActivity = it
                    onSavePreferences(notifyMentions, notifyFollows, notifyLikesComments, notifyWorldActivity, currentThemeMode)
                }
            }
        }

        // Blocked & Muted Users
        item {
            SettingsCard("Blocked & Muted Accounts") {
                if (blocks.isEmpty() && mutes.isEmpty()) {
                    Text("No blocked or muted users.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    blocks.forEach { rel ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Blocked: @${rel.targetUsername ?: rel.targetUserId}", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onUnblockUser(rel) }) { Text("Unblock") }
                        }
                    }
                    mutes.forEach { rel ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Muted: @${rel.targetUsername ?: rel.targetUserId}", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onUnmuteUser(rel) }) { Text("Unmute") }
                        }
                    }
                }
            }
        }

        // Community Guidelines & Legal Placeholders
        item {
            SettingsCard("Safety, Guidelines & Policies") {
                Text("• Treat every World & Circle member with respect.", style = MaterialTheme.typography.bodySmall)
                Text("• No spam, harassment, impersonation, or harmful content.", style = MaterialTheme.typography.bodySmall)
                Text("• Terms of Service & Privacy Policy: Google Sign-In secures your identity; public profile details remain separate from your private email.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Admin-only Moderation Dashboard (hidden from ordinary users, verified server-side in Firestore rules)
        if (isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Admin Moderation Queue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        when (adminReportsState) {
                            is UiState.Loading -> Text("Loading reports...", style = MaterialTheme.typography.bodySmall)
                            is UiState.Error -> Text(adminReportsState.message, color = MaterialTheme.colorScheme.error)
                            is UiState.Success -> {
                                val reports = adminReportsState.data
                                if (reports.isEmpty()) {
                                    Text("No safety reports in queue.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    reports.forEach { report ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("${report.targetType.uppercase()} • ${report.reason} (${report.status})", style = MaterialTheme.typography.labelLarge)
                                                if (!report.details.isNullOrBlank()) {
                                                    Text(report.details, style = MaterialTheme.typography.bodySmall)
                                                }
                                                if (report.status == "pending") {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(onClick = { onResolveAdminReport(report, "resolved", true) }) {
                                                            Text("Remove & Resolve")
                                                        }
                                                        OutlinedButton(onClick = { onResolveAdminReport(report, "dismissed", false) }) {
                                                            Text("Dismiss")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Account Controls
        item {
            SettingsCard("Account Controls") {
                OutlinedButton(
                    onClick = { onSetDeactivated(!profile.deactivated) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (profile.deactivated) "Reactivate Account" else "Deactivate Account")
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Account Profile")
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Orbit Profile?") },
            text = { Text("This removes your Orbit public profile, unique username claim, and private settings, then signs you out.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
