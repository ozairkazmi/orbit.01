package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Circle
import com.example.data.model.OrbitNotification
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.World
import com.example.data.model.WorldTopic
import com.example.ui.components.OrbitEmptyStateCard
import com.example.ui.components.OrbitErrorRetryCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.OrbitElectricBlue
import com.example.ui.viewmodel.formatRelativeTime

@Composable
fun SearchDiscoveryScreen(
    profiles: List<PublicProfile>,
    posts: List<Post>,
    worlds: List<World>,
    circles: List<Circle>,
    topics: List<WorldTopic>,
    onOpenProfile: (String) -> Unit,
    onOpenWorld: (String) -> Unit,
    onOpenCircle: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filters = listOf("All", "Users", "Posts", "Worlds", "Circles", "Topics")
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    val q = query.trim().lowercase()

    val matchedUsers = remember(q, profiles) {
        if (q.isEmpty()) profiles.take(5)
        else profiles.filter {
            it.username.contains(q, true) || it.displayName.contains(q, true) || (it.bio?.contains(q, true) == true)
        }
    }
    val matchedWorlds = remember(q, worlds) {
        if (q.isEmpty()) worlds.take(5)
        else worlds.filter { it.name.contains(q, true) || it.description.contains(q, true) || it.category.contains(q, true) }
    }
    val matchedCircles = remember(q, circles) {
        if (q.isEmpty()) circles.take(5)
        else circles.filter { it.name.contains(q, true) || it.description.contains(q, true) }
    }
    val matchedTopics = remember(q, topics) {
        if (q.isEmpty()) topics.take(5)
        else topics.filter { it.title.contains(q, true) || it.summary.contains(q, true) }
    }
    val matchedPosts = remember(q, posts) {
        if (q.isEmpty()) posts.take(8)
        else posts.filter { it.text.contains(q, true) || it.authorUsername.contains(q, true) || (it.pollQuestion?.contains(q, true) == true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Search users, posts, Worlds, Circles, topics...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_query_input"),
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(selected = selectedFilter == f, onClick = { selectedFilter = f }, label = { Text(f) })
                }
            }
        }

        if ((selectedFilter == "All" || selectedFilter == "Users") && matchedUsers.isNotEmpty()) {
            item { Text("People", style = MaterialTheme.typography.titleMedium) }
            items(matchedUsers, key = { "u_${it.userId}" }) { user ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenProfile(user.userId) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(displayName = user.displayName, avatarUrl = user.avatarUrl, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if ((selectedFilter == "All" || selectedFilter == "Worlds") && matchedWorlds.isNotEmpty()) {
            item { Text("Worlds", style = MaterialTheme.typography.titleMedium) }
            items(matchedWorlds, key = { "w_${it.id}" }) { world ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenWorld(world.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(world.name, style = MaterialTheme.typography.titleSmall)
                            Text(world.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if ((selectedFilter == "All" || selectedFilter == "Topics") && matchedTopics.isNotEmpty()) {
            item { Text("Branched Topics", style = MaterialTheme.typography.titleMedium) }
            items(matchedTopics, key = { "t_${it.id}" }) { topic ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenTopic(topic.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(topic.title, style = MaterialTheme.typography.titleSmall)
                            Text("${topic.worldName} • ${topic.branchesCount} branches", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if ((selectedFilter == "All" || selectedFilter == "Circles") && matchedCircles.isNotEmpty()) {
            item { Text("Circles", style = MaterialTheme.typography.titleMedium) }
            items(matchedCircles, key = { "c_${it.id}" }) { circle ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenCircle(circle.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(circle.name, style = MaterialTheme.typography.titleSmall)
                            Text("${circle.membersCount} members", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if ((selectedFilter == "All" || selectedFilter == "Posts") && matchedPosts.isNotEmpty()) {
            item { Text("Posts", style = MaterialTheme.typography.titleMedium) }
            items(matchedPosts, key = { "p_${it.id}" }) { post ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenProfile(post.authorId) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("@${post.authorUsername} • ${formatRelativeTime(post.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(post.text.ifBlank { post.pollQuestion ?: "Media post" }, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (matchedUsers.isEmpty() && matchedWorlds.isEmpty() && matchedCircles.isEmpty() && matchedTopics.isEmpty() && matchedPosts.isEmpty()) {
            item {
                OrbitEmptyStateCard(
                    icon = Icons.Outlined.Search,
                    title = "No matching results",
                    subtitle = "Try another keyword across users, posts, Worlds, or Circles."
                )
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<OrbitNotification>>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val categories = listOf("All", "Mentions", "Follows", "Likes & Comments", "World Activity")
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
            }
        }

        when (notificationsState) {
            is UiState.Loading -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) { CircularProgressIndicator() }
            is UiState.Error -> Column(Modifier.padding(16.dp)) { OrbitErrorRetryCard(notificationsState.message) }
            is UiState.Success -> {
                val all = notificationsState.data
                val filtered = when (selectedCategory) {
                    "Mentions" -> all.filter { it.type == "mention" }
                    "Follows" -> all.filter { it.type == "follow" }
                    "Likes & Comments" -> all.filter { it.type in listOf("like", "comment", "reply") }
                    "World Activity" -> all.filter { it.type == "world" }
                    else -> all
                }
                val unreadIds = all.filter { !it.read }.map { it.id }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (unreadIds.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${unreadIds.size} unread", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                TextButton(onClick = { onMarkAllRead(unreadIds) }) {
                                    Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark all read")
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            OrbitEmptyStateCard(
                                icon = Icons.Outlined.NotificationsNone,
                                title = "You're all caught up",
                                subtitle = "Notifications for new followers, likes, comments, replies, mentions, and World activity appear here."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { notif ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.read) onMarkRead(notif.id)
                                        onOpenProfile(notif.actorId)
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = if (!notif.read) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (!notif.read) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(displayName = notif.actorDisplayName, avatarUrl = null, size = 38.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(notif.message, style = MaterialTheme.typography.bodyMedium, fontWeight = if (!notif.read) FontWeight.SemiBold else FontWeight.Normal)
                                        Text(formatRelativeTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!notif.read) {
                                        Surface(
                                            shape = CircleShape,
                                            color = OrbitElectricBlue,
                                            modifier = Modifier.size(10.dp)
                                        ) {}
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
fun MessagesPhaseTwoScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OrbitEmptyStateCard(
                icon = Icons.Outlined.MarkChatUnread,
                title = "Messaging — Coming Soon (Phase 2)",
                subtitle = "1-to-1 conversations, group chats, read receipts, and real-time message delivery are scheduled for Phase 2 so we never show unverified or simulated messages."
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Upcoming Communication Roadmap", style = MaterialTheme.typography.titleMedium)
                    RoadmapRow(Icons.Outlined.ChatBubbleOutline, "Phase 2", "Direct messages, group chats, image sharing, unread counters & read status")
                    RoadmapRow(Icons.Outlined.Videocam, "Phase 3", "Encrypted voice calls & video calls")
                    RoadmapRow(Icons.Outlined.Public, "Phase 4", "Live streaming & creator discovery tools")
                }
            }
        }
    }
}

@Composable
private fun RoadmapRow(icon: androidx.compose.ui.graphics.vector.ImageVector, phase: String, summary: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(phase, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
