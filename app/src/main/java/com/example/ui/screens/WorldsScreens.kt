package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BranchContribution
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.TopicBranch
import com.example.data.model.UiState
import com.example.data.model.World
import com.example.data.model.WorldTopic
import com.example.ui.components.OrbitEmptyStateCard
import com.example.ui.components.OrbitErrorRetryCard
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.OrbitAmber
import com.example.ui.theme.OrbitCyan
import com.example.ui.theme.OrbitElectricBlue
import com.example.ui.theme.OrbitMint
import com.example.ui.theme.OrbitViolet
import com.example.ui.viewmodel.formatRelativeTime

@Composable
fun WorldsHubScreen(
    worldsState: UiState<List<World>>,
    topicsState: UiState<List<WorldTopic>>,
    followedWorldIds: Set<String>,
    onOpenWorld: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
    onToggleFollowWorld: (World) -> Unit,
    onCreateWorld: (name: String, description: String, category: String) -> Unit,
    onBootstrapStarterWorlds: () -> Unit,
) {
    val categories = listOf("All", "Technology", "Science", "Education", "Creativity", "Music", "Business", "Gaming")
    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateWorldDialog by remember { mutableStateOf(false) }

    val topicsList = (topicsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_world_tech_banner_1796735357094),
                    contentDescription = "Orbit Worlds universe",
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
                        Text("ORBIT WORLDS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Interconnected universes where topics branch into perspectives.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { showCreateWorldDialog = true },
                        modifier = Modifier.testTag("create_world_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("World")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (topicsList.isNotEmpty()) {
            item {
                Text("Featured Perspective Topics", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topicsList.take(3).forEach { topic ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTopic(topic.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Outlined.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(topic.worldName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(topic.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${topic.branchesCount} connected branches • ${topic.contributionsCount} arguments", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("All Worlds", style = MaterialTheme.typography.titleMedium)
        }

        when (worldsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { OrbitErrorRetryCard(worldsState.message) }
            is UiState.Success -> {
                val filtered = if (selectedCategory == "All") worldsState.data
                else worldsState.data.filter { it.category.equals(selectedCategory, ignoreCase = true) }

                if (filtered.isEmpty()) {
                    item {
                        OrbitEmptyStateCard(
                            icon = Icons.Outlined.Public,
                            title = "No Worlds in this view yet",
                            subtitle = "Launch our curated starter Worlds (Technology, Education, Science, Music, Creativity, Business) or create your own World.",
                            actionLabel = "Launch Starter Worlds",
                            onAction = onBootstrapStarterWorlds
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { world ->
                        val isFollowing = world.id in followedWorldIds
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenWorld(world.id) }
                                .testTag("world_card_${world.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(world.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                    Text(world.name, style = MaterialTheme.typography.titleMedium)
                                    Text(world.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${world.membersCount} following • ${world.topicsCount} topics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(12.dp))
                                if (isFollowing) {
                                    OutlinedButton(onClick = { onToggleFollowWorld(world) }) { Text("Joined") }
                                } else {
                                    Button(onClick = { onToggleFollowWorld(world) }) { Text("Follow") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateWorldDialog) {
        CreateWorldDialog(
            onDismiss = { showCreateWorldDialog = false },
            onCreate = { n, d, c ->
                onCreateWorld(n, d, c)
                showCreateWorldDialog = false
            }
        )
    }
}

@Composable
fun WorldDetailScreen(
    world: World,
    topics: List<WorldTopic>,
    worldPosts: List<Post>,
    currentUserId: String,
    isFollowing: Boolean,
    likedPostIds: Set<String>,
    bookmarkedIds: Set<String>,
    pollVotesByPostId: Map<String, Int>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onCreateTopic: (title: String, summary: String, branches: List<Pair<String, String>>) -> Unit,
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
    var showCreateTopicDialog by remember { mutableStateOf(false) }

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
                    Text(world.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(world.name, style = MaterialTheme.typography.titleLarge)
                }
                if (isFollowing) {
                    OutlinedButton(onClick = onToggleFollow) { Text("Following") }
                } else {
                    Button(onClick = onToggleFollow) { Text("Follow World") }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(world.description, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${world.membersCount} explorers • ${topics.size} topics", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = { showCreateTopicDialog = true },
                            modifier = Modifier.testTag("new_world_topic_button")
                        ) {
                            Icon(Icons.Outlined.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Topic")
                        }
                    }
                }
            }
        }

        item {
            Text("Branched Topics", style = MaterialTheme.typography.titleMedium)
        }

        if (topics.isEmpty()) {
            item {
                OrbitEmptyStateCard(
                    icon = Icons.Outlined.AccountTree,
                    title = "No topics in ${world.name} yet",
                    subtitle = "Start a topic with connected perspective branches so others can explore every angle.",
                    actionLabel = "Start a Topic",
                    onAction = { showCreateTopicDialog = true }
                )
            }
        } else {
            items(topics, key = { it.id }) { topic ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTopic(topic.id) }
                        .testTag("topic_card_${topic.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(topic.title, style = MaterialTheme.typography.titleMedium)
                        if (topic.summary.isNotBlank()) {
                            Text(topic.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "Started by @${topic.creatorUsername} • ${topic.branchesCount} branches • ${topic.contributionsCount} arguments",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (worldPosts.isNotEmpty()) {
            item { Text("Posts in ${world.name}", style = MaterialTheme.typography.titleMedium) }
            items(worldPosts, key = { it.id }) { post ->
                val isBookmarked = post.id in bookmarkedIds
                PostCard(
                    post = post,
                    currentUserId = currentUserId,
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

    if (showCreateTopicDialog) {
        CreateTopicDialog(
            worldName = world.name,
            onDismiss = { showCreateTopicDialog = false },
            onCreate = { title, summary, branches ->
                onCreateTopic(title, summary, branches)
                showCreateTopicDialog = false
            }
        )
    }
}

@Composable
fun TopicBranchExplorerScreen(
    topic: WorldTopic,
    branches: List<TopicBranch>,
    contributions: List<BranchContribution>,
    onBack: () -> Unit,
    onCreateBranch: (stanceTitle: String, description: String, accentType: String, parentBranchId: String?) -> Unit,
    onAddContribution: (branch: TopicBranch, content: String) -> Unit,
    onUpvoteBranch: (String) -> Unit,
    onUpvoteContribution: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    var selectedBranchId by remember(branches) { mutableStateOf(branches.firstOrNull()?.id) }
    val activeBranch = branches.firstOrNull { it.id == selectedBranchId } ?: branches.firstOrNull()
    var showAddBranchDialog by remember { mutableStateOf(false) }
    var argumentText by remember { mutableStateOf("") }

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
                    Text(topic.worldName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Connected Perspectives", style = MaterialTheme.typography.titleMedium)
                }
                Button(
                    onClick = { showAddBranchDialog = true },
                    modifier = Modifier.testTag("add_branch_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Branch")
                }
            }
        }

        // Root Topic Node
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TOPIC CORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(topic.title, style = MaterialTheme.typography.titleLarge)
                    if (topic.summary.isNotBlank()) {
                        Text(topic.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "${branches.size} perspective branches • Tap a branch node below to explore & contribute",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Connected Perspective Branches Tree
        items(branches, key = { it.id }) { branch ->
            val accentColor = when (branch.accentType) {
                "pro" -> OrbitMint
                "caution" -> OrbitAmber
                "support" -> OrbitElectricBlue
                else -> OrbitViolet
            }
            val isSelected = activeBranch?.id == branch.id
            val isChildBranch = !branch.parentBranchId.isNullOrBlank()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Visual Branch Connector Line
                Canvas(
                    modifier = Modifier
                        .width(if (isChildBranch) 44.dp else 26.dp)
                        .height(74.dp)
                ) {
                    val xLine = if (isChildBranch) size.width * 0.55f else size.width * 0.35f
                    drawLine(
                        color = accentColor.copy(alpha = 0.6f),
                        start = Offset(xLine, 0f),
                        end = Offset(xLine, size.height),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round,
                        pathEffect = if (isChildBranch) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(xLine, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 7f,
                        center = Offset(xLine, size.height / 2f)
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedBranchId = branch.id }
                        .testTag("branch_node_${branch.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, accentColor.copy(alpha = if (isSelected) 0.9f else 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = branch.accentType.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onUpvoteBranch(branch.id) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Upvote branch", tint = accentColor, modifier = Modifier.size(14.dp))
                                Text("${branch.votesCount}", style = MaterialTheme.typography.labelSmall, color = accentColor)
                            }
                        }
                        Text(branch.stanceTitle, style = MaterialTheme.typography.titleSmall)
                        if (branch.description.isNotBlank()) {
                            Text(branch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "${branch.contributionsCount} arguments • @${branch.creatorUsername}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Active Branch Arguments & Contribution Input
        if (activeBranch != null) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Arguments in: ${activeBranch.stanceTitle}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = argumentText,
                        onValueChange = { if (it.length <= 600) argumentText = it },
                        placeholder = { Text("Contribute an argument to this branch...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("branch_argument_input"),
                        maxLines = 3
                    )
                    Button(
                        onClick = {
                            if (argumentText.isNotBlank()) {
                                onAddContribution(activeBranch, argumentText)
                                argumentText = ""
                            }
                        },
                        modifier = Modifier.testTag("submit_branch_argument_button")
                    ) {
                        Text("Add")
                    }
                }
            }

            val branchArgs = contributions.filter { it.branchId == activeBranch.id }
            if (branchArgs.isEmpty()) {
                item {
                    OrbitEmptyStateCard(
                        icon = Icons.Outlined.AccountTree,
                        title = "No arguments in this branch yet",
                        subtitle = "Share the first thoughtful perspective on \"${activeBranch.stanceTitle}\"."
                    )
                }
            } else {
                items(branchArgs, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UserAvatar(displayName = item.authorDisplayName, avatarUrl = null, size = 32.dp, onClick = { onOpenProfile(item.authorId) })
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.authorDisplayName, style = MaterialTheme.typography.labelLarge)
                                    Text("@${item.authorUsername} • ${formatRelativeTime(item.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onUpvoteContribution(item.id) }) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Upvote argument", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${item.upvotesCount}")
                                }
                            }
                            Text(item.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showAddBranchDialog) {
        CreateBranchDialog(
            existingBranches = branches,
            onDismiss = { showAddBranchDialog = false },
            onCreate = { stance, desc, accent, parentId ->
                onCreateBranch(stance, desc, accent, parentId)
                showAddBranchDialog = false
            }
        )
    }
}

@Composable
private fun CreateWorldDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, category: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Technology") }
    val categories = listOf("Technology", "Science", "Education", "Creativity", "Music", "Business", "Gaming")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Orbit World") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("World Name (e.g. Design World)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text("What happens in this World?") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description, category) },
                enabled = name.trim().length >= 2 && description.trim().length >= 2
            ) {
                Text("Create World")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateTopicDialog(
    worldName: String,
    onDismiss: () -> Unit,
    onCreate: (title: String, summary: String, branches: List<Pair<String, String>>) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var branch1 by remember { mutableStateOf("") }
    var branch2 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Topic in $worldName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 140) title = it },
                    label = { Text("Topic Question / Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 400) summary = it },
                    label = { Text("Context Summary") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branch1,
                    onValueChange = { if (it.length <= 120) branch1 = it },
                    label = { Text("Perspective Branch 1 (Pro)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branch2,
                    onValueChange = { if (it.length <= 120) branch2 = it },
                    label = { Text("Perspective Branch 2 (Caution)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val list = listOfNotNull(
                        branch1.takeIf { it.isNotBlank() }?.let { it to "pro" },
                        branch2.takeIf { it.isNotBlank() }?.let { it to "caution" }
                    )
                    onCreate(title, summary, list)
                },
                enabled = title.trim().length >= 3
            ) {
                Text("Publish Topic")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateBranchDialog(
    existingBranches: List<TopicBranch>,
    onDismiss: () -> Unit,
    onCreate: (stanceTitle: String, description: String, accentType: String, parentBranchId: String?) -> Unit,
) {
    var stance by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var accent by remember { mutableStateOf("support") }
    var parentId by remember { mutableStateOf<String?>(null) }
    val accents = listOf("pro", "caution", "support", "preserve")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Perspective Branch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stance,
                    onValueChange = { if (it.length <= 120) stance = it },
                    label = { Text("Stance / Perspective") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text("Brief framing") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Branch Angle", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accents) { type ->
                        FilterChip(selected = accent == type, onClick = { accent = type }, label = { Text(type) })
                    }
                }
                if (existingBranches.isNotEmpty()) {
                    Text("Connect from (optional):", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = parentId == null, onClick = { parentId = null }, label = { Text("Root Topic") })
                        }
                        items(existingBranches.take(4)) { b ->
                            FilterChip(
                                selected = parentId == b.id,
                                onClick = { parentId = b.id },
                                label = { Text(b.stanceTitle.take(18)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(stance, description, accent, parentId) },
                enabled = stance.trim().length >= 2
            ) {
                Text("Add Branch")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
