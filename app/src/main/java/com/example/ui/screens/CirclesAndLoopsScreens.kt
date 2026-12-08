package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.LoopContribution
import com.example.data.model.OpenLoop
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.OrbitEmptyStateCard
import com.example.ui.components.OrbitErrorRetryCard
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.OrbitMint
import com.example.ui.theme.OrbitViolet
import com.example.ui.viewmodel.copyPickerMediaToAppStorage
import com.example.ui.viewmodel.formatRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CirclesAndLoopsHubScreen(
    circlesState: UiState<List<Circle>>,
    loopsState: UiState<List<OpenLoop>>,
    followedLoopIds: Set<String>,
    onOpenCircle: (String) -> Unit,
    onOpenLoop: (String) -> Unit,
    onCreateCircle: (name: String, description: String, category: String, rules: List<String>, privateCircle: Boolean) -> Unit,
    onCreateLoop: (title: String, prompt: String, invitedUsernames: List<String>) -> Unit,
    onToggleFollowLoop: (OpenLoop) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreateCircleDialog by remember { mutableStateOf(false) }
    var showCreateLoopDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Circles") },
                modifier = Modifier.testTag("circles_tab")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Open Loops") },
                modifier = Modifier.testTag("open_loops_tab")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_circle_creative_banner_1796735356296),
                            contentDescription = "Orbit Circles banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.88f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Interest Circles", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Public & private spaces with rules and moderators.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { showCreateCircleDialog = true },
                                modifier = Modifier.testTag("create_circle_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Circle")
                            }
                        }
                    }
                }

                when (circlesState) {
                    is UiState.Loading -> item { CircularProgressIndicator() }
                    is UiState.Error -> item { OrbitErrorRetryCard(circlesState.message) }
                    is UiState.Success -> {
                        if (circlesState.data.isEmpty()) {
                            item {
                                OrbitEmptyStateCard(
                                    icon = Icons.Outlined.Groups,
                                    title = "No Circles created yet",
                                    subtitle = "Create a Circle for Startup Founders, Photography, Coding, Books, or Football.",
                                    actionLabel = "Create First Circle",
                                    onAction = { showCreateCircleDialog = true }
                                )
                            }
                        } else {
                            items(circlesState.data, key = { it.id }) { circle ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenCircle(circle.id) }
                                        .testTag("circle_card_${circle.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(circle.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                                if (circle.privateCircle) {
                                                    Icon(Icons.Outlined.Lock, contentDescription = "Private circle", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Text(circle.name, style = MaterialTheme.typography.titleMedium)
                                            Text(circle.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("${circle.membersCount} members • by @${circle.creatorUsername}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Open Loops", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Collaborative ideas where multiple voices build together.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { showCreateLoopDialog = true },
                                modifier = Modifier.testTag("create_loop_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Loop")
                            }
                        }
                    }
                }

                when (loopsState) {
                    is UiState.Loading -> item { CircularProgressIndicator() }
                    is UiState.Error -> item { OrbitErrorRetryCard(loopsState.message) }
                    is UiState.Success -> {
                        if (loopsState.data.isEmpty()) {
                            item {
                                OrbitEmptyStateCard(
                                    icon = Icons.Outlined.AllInclusive,
                                    title = "Start an Open Loop",
                                    subtitle = "Invite collaborators to build a shared story, brainstorm, or community playbook together.",
                                    actionLabel = "Create Open Loop",
                                    onAction = { showCreateLoopDialog = true }
                                )
                            }
                        } else {
                            items(loopsState.data, key = { it.id }) { loop ->
                                val isFollowing = loop.id in followedLoopIds
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenLoop(loop.id) }
                                        .testTag("loop_card_${loop.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Started by @${loop.creatorUsername}", style = MaterialTheme.typography.labelSmall, color = OrbitViolet, fontWeight = FontWeight.SemiBold)
                                            if (isFollowing) {
                                                OutlinedButton(onClick = { onToggleFollowLoop(loop) }) { Text("Following") }
                                            } else {
                                                TextButton(onClick = { onToggleFollowLoop(loop) }) { Text("Follow Loop") }
                                            }
                                        }
                                        Text(loop.title, style = MaterialTheme.typography.titleMedium)
                                        Text(loop.prompt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "${loop.contributorsCount} contributors • ${loop.contributionsCount} contributions • ${loop.followersCount} followers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCircleDialog) {
        CreateCircleDialog(
            onDismiss = { showCreateCircleDialog = false },
            onCreate = { n, d, c, rules, priv ->
                onCreateCircle(n, d, c, rules, priv)
                showCreateCircleDialog = false
            }
        )
    }

    if (showCreateLoopDialog) {
        CreateOpenLoopDialog(
            onDismiss = { showCreateLoopDialog = false },
            onCreate = { t, p, invites ->
                onCreateLoop(t, p, invites)
                showCreateLoopDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircleDetailScreen(
    circle: Circle,
    membersState: UiState<List<CircleMember>>,
    circlePosts: List<Post>,
    currentProfile: PublicProfile,
    likedPostIds: Set<String>,
    bookmarkedIds: Set<String>,
    pollVotesByPostId: Map<String, Int>,
    onBack: () -> Unit,
    onToggleJoin: (isMember: Boolean) -> Unit,
    onPromoteMember: (CircleMember, String) -> Unit,
    onRemoveMember: (CircleMember) -> Unit,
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
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val isMember = members.any { it.userId == currentProfile.userId }
    val isOwner = circle.creatorId == currentProfile.userId
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(circle.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(circle.name, style = MaterialTheme.typography.titleLarge)
                }
                if (isMember) {
                    OutlinedButton(onClick = { onToggleJoin(true) }) { Text("Leave") }
                } else {
                    Button(onClick = { onToggleJoin(false) }) { Text("Join Circle") }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(circle.description, style = MaterialTheme.typography.bodyMedium)
                    Text("${circle.membersCount} members • Owner @${circle.creatorUsername}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (circle.rules.isNotEmpty()) {
                        Text("Circle Rules", style = MaterialTheme.typography.titleSmall)
                        circle.rules.forEachIndexed { idx, rule ->
                            Text("${idx + 1}. $rule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            PrimaryTabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Posts") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Members (${members.size})") })
            }
        }

        if (tabIndex == 0) {
            if (circlePosts.isEmpty()) {
                item {
                    OrbitEmptyStateCard(
                        icon = Icons.Outlined.Groups,
                        title = "No posts in ${circle.name} yet",
                        subtitle = "Use Create and attach this Circle to start sharing with members."
                    )
                }
            } else {
                items(circlePosts, key = { it.id }) { post ->
                    val isBookmarked = post.id in bookmarkedIds
                    PostCard(
                        post = post,
                        currentUserId = currentProfile.userId,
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
        } else {
            items(members, key = { it.userId }) { member ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(displayName = member.displayName, avatarUrl = null, size = 36.dp, onClick = { onOpenProfile(member.userId) })
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("@${member.username} • ${member.role}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (isOwner && member.userId != currentProfile.userId) {
                            IconButton(
                                onClick = {
                                    val nextRole = if (member.role == "moderator") "member" else "moderator"
                                    onPromoteMember(member, nextRole)
                                }
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = "Toggle moderator")
                            }
                            TextButton(onClick = { onRemoveMember(member) }) {
                                Text("Remove", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoopDetailScreen(
    loop: OpenLoop,
    contributionsState: UiState<List<LoopContribution>>,
    isFollowing: Boolean,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onAddContribution: (content: String, mediaUrl: String?, existingContributors: Set<String>) -> Unit,
    onVoteContribution: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val context = LocalContext.current
    var content by remember { mutableStateOf("") }
    var pickedImageUrl by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedImageUrl = copyPickerMediaToAppStorage(context, uri, "jpg")
        }
    }

    val contributions = (contributionsState as? UiState.Success)?.data.orEmpty()
    val contributorIds = remember(contributions, loop) {
        (contributions.map { it.authorId } + loop.creatorId).toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Open Loop", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (isFollowing) {
                    OutlinedButton(onClick = onToggleFollow) { Text("Following") }
                } else {
                    Button(onClick = onToggleFollow) { Text("Follow") }
                }
            }
        }

        // Original Creator Anchor Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ORIGINAL CREATOR • @${loop.creatorUsername}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(loop.title, style = MaterialTheme.typography.titleLarge)
                    Text(loop.prompt, style = MaterialTheme.typography.bodyMedium)
                    if (loop.invitedUsernames.isNotEmpty()) {
                        Text(
                            "Invited: " + loop.invitedUsernames.joinToString(", ") { "@$it" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "${loop.contributorsCount} contributors • ${contributions.size} history entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Add Contribution Composer
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = content,
                        onValueChange = { if (it.length <= 600) content = it },
                        label = { Text("Add your contribution to this Loop") },
                        modifier = Modifier.fillMaxWidth().testTag("loop_contribution_input"),
                        maxLines = 4
                    )
                    if (pickedImageUrl != null) {
                        AsyncImage(
                            model = pickedImageUrl,
                            contentDescription = "Selected contribution image",
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Attach Image")
                        }
                        Button(
                            onClick = {
                                if (content.isNotBlank()) {
                                    onAddContribution(content, pickedImageUrl, contributorIds)
                                    content = ""
                                    pickedImageUrl = null
                                }
                            },
                            enabled = content.trim().length >= 2,
                            modifier = Modifier.testTag("submit_loop_contribution_button")
                        ) {
                            Text("Contribute")
                        }
                    }
                }
            }
        }

        item {
            Text("Contribution History", style = MaterialTheme.typography.titleMedium)
        }

        when (contributionsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { OrbitErrorRetryCard(contributionsState.message) }
            is UiState.Success -> {
                if (contributions.isEmpty()) {
                    item {
                        OrbitEmptyStateCard(
                            icon = Icons.Outlined.AllInclusive,
                            title = "Loop is open for the first spark",
                            subtitle = "Add the first text or image contribution above."
                        )
                    }
                } else {
                    items(contributions, key = { it.id }) { contrib ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Canvas(modifier = Modifier.width(24.dp).height(90.dp)) {
                                drawLine(
                                    color = OrbitViolet.copy(alpha = 0.55f),
                                    start = Offset(size.width / 2f, 0f),
                                    end = Offset(size.width / 2f, size.height),
                                    strokeWidth = 4f
                                )
                                drawCircle(
                                    color = OrbitMint,
                                    radius = 8f,
                                    center = Offset(size.width / 2f, 24.dp.toPx())
                                )
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        UserAvatar(displayName = contrib.authorDisplayName, avatarUrl = null, size = 30.dp, onClick = { onOpenProfile(contrib.authorId) })
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(contrib.authorDisplayName, style = MaterialTheme.typography.labelLarge)
                                            Text("@${contrib.authorUsername} • ${formatRelativeTime(contrib.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(onClick = { onVoteContribution(contrib.id) }) {
                                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Vote contribution", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("${contrib.votesCount}")
                                        }
                                    }
                                    Text(contrib.content, style = MaterialTheme.typography.bodyMedium)
                                    if (!contrib.mediaUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = contrib.mediaUrl,
                                            contentDescription = "Contribution attachment",
                                            modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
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

@Composable
private fun CreateCircleDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, category: String, rules: List<String>, privateCircle: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Startup Founders") }
    var rulesText by remember { mutableStateOf("Be respectful\nShare constructive insights") }
    var privateCircle by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a Circle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { if (it.length <= 60) name = it }, label = { Text("Circle Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { if (it.length <= 300) description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                OutlinedTextField(value = category, onValueChange = { if (it.length <= 40) category = it }, label = { Text("Category (e.g. Photography, Coding)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rulesText, onValueChange = { rulesText = it }, label = { Text("Rules (one per line)") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Private Circle", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = privateCircle, onCheckedChange = { privateCircle = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rules = rulesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onCreate(name, description, category, rules, privateCircle)
                },
                enabled = name.trim().length >= 2 && description.trim().length >= 2
            ) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateOpenLoopDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, prompt: String, invitedUsernames: List<String>) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var invites by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start an Open Loop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { if (it.length <= 120) title = it }, label = { Text("Idea Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prompt, onValueChange = { if (it.length <= 600) prompt = it }, label = { Text("Seed Prompt for Contributors") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                OutlinedTextField(value = invites, onValueChange = { invites = it }, label = { Text("Invite @usernames (comma-separated)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val list = invites.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onCreate(title, prompt, list)
                },
                enabled = title.trim().length >= 3 && prompt.trim().length >= 3
            ) {
                Text("Launch Loop")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
