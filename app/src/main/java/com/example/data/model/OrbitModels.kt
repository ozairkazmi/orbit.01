package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val wireValue: String, val label: String) {
    SYSTEM("system", "System Default"),
    LIGHT("light", "Light Mode"),
    DARK("dark", "Dark Mode");

    companion object {
        fun fromWire(value: String?): ThemeMode =
            entries.firstOrNull { it.wireValue == value } ?: SYSTEM
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String? = null,
    val location: String? = null,
    val website: String? = null,
    val interests: List<String> = emptyList(),
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val showLikesPublicly: Boolean = false,
    val privateAccount: Boolean = false,
    val deactivated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val notifyMentions: Boolean = true,
    val notifyFollows: Boolean = true,
    val notifyLikesComments: Boolean = true,
    val notifyWorldActivity: Boolean = true,
    val themeMode: String = "system",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserRelation(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetUsername: String? = null,
    val targetDisplayName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OrbitNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorDisplayName: String = "",
    val type: String = "follow",
    val targetId: String = "",
    val message: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String? = null,
    val postType: String = "text",
    val text: String = "",
    val mediaUrl: String? = null,
    val worldId: String? = null,
    val worldName: String? = null,
    val circleId: String? = null,
    val circleName: String? = null,
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVoteCounts: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val parentCommentId: String? = null,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PollVote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val optionIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class World(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val coverKey: String? = null,
    val creatorId: String = "",
    val membersCount: Long = 0L,
    val topicsCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorldMember(
    @DocumentId val id: String = "",
    val worldId: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorldTopic(
    @DocumentId val id: String = "",
    val worldId: String = "",
    val worldName: String = "",
    val title: String = "",
    val summary: String = "",
    val creatorId: String = "",
    val creatorUsername: String = "",
    val branchesCount: Long = 0L,
    val contributionsCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TopicBranch(
    @DocumentId val id: String = "",
    val topicId: String = "",
    val worldId: String = "",
    val stanceTitle: String = "",
    val description: String = "",
    val accentType: String = "pro",
    val parentBranchId: String? = null,
    val creatorId: String = "",
    val creatorUsername: String = "",
    val votesCount: Long = 0L,
    val contributionsCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BranchContribution(
    @DocumentId val id: String = "",
    val branchId: String = "",
    val topicId: String = "",
    val worldId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val content: String = "",
    val upvotesCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Circle(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val coverKey: String? = null,
    val rules: List<String> = emptyList(),
    val creatorId: String = "",
    val creatorUsername: String = "",
    val moderatorIds: List<String> = emptyList(),
    val privateCircle: Boolean = false,
    val membersCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CircleMember(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val role: String = "member",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OpenLoop(
    @DocumentId val id: String = "",
    val title: String = "",
    val prompt: String = "",
    val creatorId: String = "",
    val creatorUsername: String = "",
    val creatorDisplayName: String = "",
    val invitedUsernames: List<String> = emptyList(),
    val contributorsCount: Long = 1L,
    val contributionsCount: Long = 0L,
    val followersCount: Long = 1L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LoopContribution(
    @DocumentId val id: String = "",
    val loopId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val content: String = "",
    val mediaUrl: String? = null,
    val votesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val reason: String = "",
    val details: String? = null,
    val status: String = "pending",
    val reviewedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
