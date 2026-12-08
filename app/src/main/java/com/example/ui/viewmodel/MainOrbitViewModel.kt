package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Bookmark
import com.example.data.model.Comment
import com.example.data.model.OrbitNotification
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.data.model.SafetyReport
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserRelation
import com.example.data.model.UserSettings
import com.example.data.remote.ThemePreferences
import com.example.data.remote.friendlyFirestoreErrorMessage
import com.example.data.repository.FeedRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.SafetyRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainOrbitViewModel(
    private val currentUserId: String,
    private val profileRepository: ProfileRepository,
    private val feedRepository: FeedRepository,
    private val safetyRepository: SafetyRepository,
    private val themePreferences: ThemePreferences,
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _pollVotesByPostId = MutableStateFlow<Map<String, Int>>(emptyMap())
    val pollVotesByPostId: StateFlow<Map<String, Int>> = _pollVotesByPostId.asStateFlow()

    private val _selectedPostForComments = MutableStateFlow<String?>(null)

    val myProfile: StateFlow<UiState<PublicProfile?>> = profileRepository.observeMyProfile(currentUserId)
        .toUiStateFlow("observeMyProfile")

    val allProfiles: StateFlow<UiState<List<PublicProfile>>> = profileRepository.observeAllProfiles()
        .toUiStateFlow("observeAllProfiles")

    val mySettings: StateFlow<UiState<UserSettings?>> = profileRepository.observeMySettings(currentUserId)
        .toUiStateFlow("observeMySettings")

    val following: StateFlow<List<UserRelation>> = profileRepository.observeFollowing(currentUserId)
        .catch { e -> handleStreamFallback(e, "following"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blocks: StateFlow<List<UserRelation>> = profileRepository.observeBlocks(currentUserId)
        .catch { e -> handleStreamFallback(e, "blocks"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mutes: StateFlow<List<UserRelation>> = profileRepository.observeMutes(currentUserId)
        .catch { e -> handleStreamFallback(e, "mutes"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookmarks: StateFlow<List<Bookmark>> = profileRepository.observeBookmarks(currentUserId)
        .catch { e -> handleStreamFallback(e, "bookmarks"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicPosts: StateFlow<UiState<List<Post>>> = combine(
        feedRepository.observePublicPosts(),
        blocks,
        mutes,
    ) { posts, blockedList, mutedList ->
        val hiddenIds = (blockedList.map { it.targetUserId } + mutedList.map { it.targetUserId }).toSet()
        posts.filter { it.authorId !in hiddenIds }
    }.toUiStateFlow("observePublicPosts")

    val chronologicalFollowingPosts: StateFlow<UiState<List<Post>>> = combine(
        publicPosts,
        following,
    ) { postsState, followingList ->
        when (postsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> postsState
            is UiState.Success -> {
                val followedIds = followingList.map { it.targetUserId }.toSet() + currentUserId
                val chronological = postsState.data
                    .filter { it.authorId in followedIds }
                UiState.Success(chronological)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notifications: StateFlow<UiState<List<OrbitNotification>>> = safetyRepository.observeNotifications(currentUserId)
        .toUiStateFlow("observeNotifications")

    val selectedPostComments: StateFlow<UiState<List<Comment>>> = _selectedPostForComments
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else feedRepository.observePostComments(postId).toUiStateFlow("observeComments")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val adminReports: StateFlow<UiState<List<SafetyReport>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else safetyRepository.observeAdminReports().toUiStateFlow("observeAdminReports")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            _isAdmin.value = safetyRepository.checkIsAdmin()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    fun openCommentsForPost(postId: String?) {
        _selectedPostForComments.value = postId
    }

    fun syncPostInteractions(posts: List<Post>) {
        viewModelScope.launch {
            val liked = mutableSetOf<String>()
            val voted = mutableMapOf<String, Int>()
            posts.take(40).forEach { post ->
                if (feedRepository.hasUserLikedPost(post.id)) liked.add(post.id)
                if (post.postType == "poll") {
                    feedRepository.getUserPollVote(post.id)?.let { voted[post.id] = it }
                }
            }
            _likedPostIds.value = liked
            _pollVotesByPostId.value = voted
        }
    }

    fun completeOnboarding(displayName: String, username: String, bio: String, interests: List<String>) {
        viewModelScope.launch {
            val res = profileRepository.ensureInitialProfile(displayName, username, bio, interests)
            res.onSuccess { _feedbackMessage.value = "Welcome to your Orbit, @$username!" }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun updateProfile(
        current: PublicProfile,
        displayName: String,
        username: String,
        bio: String,
        location: String,
        website: String,
        interests: List<String>,
        avatarUrl: String?,
        showLikesPublicly: Boolean,
        privateAccount: Boolean,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = profileRepository.updateProfile(
                current, displayName, username, bio, location, website,
                interests, avatarUrl, showLikesPublicly, privateAccount
            )
            res.onSuccess {
                _feedbackMessage.value = "Profile updated"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = friendlyFirestoreErrorMessage(it)
            }
        }
    }

    fun createPost(
        author: PublicProfile,
        postType: String,
        text: String,
        mediaUrl: String?,
        worldId: String?,
        worldName: String?,
        circleId: String?,
        circleName: String?,
        pollQuestion: String?,
        pollOptions: List<String>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = feedRepository.createPost(
                author, postType, text, mediaUrl, worldId, worldName,
                circleId, circleName, pollQuestion, pollOptions
            )
            res.onSuccess {
                _feedbackMessage.value = "Posted to Orbit"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = friendlyFirestoreErrorMessage(it)
            }
        }
    }

    fun toggleLike(actor: PublicProfile, post: Post) {
        viewModelScope.launch {
            val res = feedRepository.toggleLike(actor, post)
            res.onSuccess { nowLiked ->
                _likedPostIds.value = if (nowLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
            }.onFailure {
                _feedbackMessage.value = friendlyFirestoreErrorMessage(it)
            }
        }
    }

    fun addComment(actor: PublicProfile, post: Post, text: String, parentCommentId: String? = null) {
        viewModelScope.launch {
            val res = feedRepository.addComment(actor, post, text, parentCommentId)
            res.onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun voteOnPoll(post: Post, optionIndex: Int) {
        viewModelScope.launch {
            val res = feedRepository.voteOnPoll(post, optionIndex)
            res.onSuccess {
                _pollVotesByPostId.value = _pollVotesByPostId.value + (post.id to optionIndex)
                _feedbackMessage.value = "Vote recorded"
            }.onFailure {
                _feedbackMessage.value = friendlyFirestoreErrorMessage(it)
            }
        }
    }

    fun incrementShare(postId: String) {
        viewModelScope.launch {
            feedRepository.incrementShare(postId)
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            feedRepository.deletePost(postId)
                .onSuccess { _feedbackMessage.value = "Post removed" }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleBookmark(postId: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            profileRepository.toggleBookmark(postId, currentlyBookmarked)
                .onSuccess {
                    _feedbackMessage.value = if (currentlyBookmarked) "Removed from saved" else "Saved to bookmarks"
                }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleFollow(myProfile: PublicProfile, target: PublicProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            profileRepository.toggleFollow(myProfile, target, currentlyFollowing)
                .onSuccess {
                    _feedbackMessage.value = if (currentlyFollowing) "Unfollowed @${target.username}" else "Following @${target.username}"
                }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleBlock(target: PublicProfile, currentlyBlocked: Boolean) {
        viewModelScope.launch {
            profileRepository.toggleBlock(target, currentlyBlocked)
                .onSuccess {
                    _feedbackMessage.value = if (currentlyBlocked) "Unblocked @${target.username}" else "Blocked @${target.username}"
                }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleMute(target: PublicProfile, currentlyMuted: Boolean) {
        viewModelScope.launch {
            profileRepository.toggleMute(target, currentlyMuted)
                .onSuccess {
                    _feedbackMessage.value = if (currentlyMuted) "Unmuted @${target.username}" else "Muted @${target.username}"
                }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            safetyRepository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun markAllNotificationsRead(unreadIds: List<String>) {
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            safetyRepository.markAllNotificationsRead(currentUserId, unreadIds)
                .onSuccess { _feedbackMessage.value = "All notifications marked as read" }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String?) {
        viewModelScope.launch {
            safetyRepository.submitReport(targetType, targetId, reason, details)
                .onSuccess { _feedbackMessage.value = "Report submitted for safety review" }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun resolveAdminReport(report: SafetyReport, status: String, removeContent: Boolean) {
        viewModelScope.launch {
            safetyRepository.resolveReport(report, status, removeContent)
                .onSuccess { _feedbackMessage.value = "Report marked $status" }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun updateSettings(
        notifyMentions: Boolean,
        notifyFollows: Boolean,
        notifyLikesComments: Boolean,
        notifyWorldActivity: Boolean,
        themeMode: ThemeMode,
    ) {
        viewModelScope.launch {
            themePreferences.setThemeMode(themeMode)
            profileRepository.updateSettings(
                notifyMentions, notifyFollows, notifyLikesComments, notifyWorldActivity, themeMode
            ).onSuccess {
                _feedbackMessage.value = "Preferences saved"
            }.onFailure {
                _feedbackMessage.value = friendlyFirestoreErrorMessage(it)
            }
        }
    }

    fun setDeactivated(deactivated: Boolean) {
        viewModelScope.launch {
            profileRepository.setDeactivated(deactivated)
                .onSuccess {
                    _feedbackMessage.value = if (deactivated) "Account deactivated" else "Account reactivated"
                }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun deleteAccountData(username: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            profileRepository.deleteAccountData(username)
                .onSuccess { onDeleted() }
                .onFailure { _feedbackMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MainOrbitVM", "Error in $tag", rootError)
                emit(UiState.Error(friendlyFirestoreErrorMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun handleStreamFallback(error: Throwable, name: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("MainOrbitVM", "Stream $name fallback", firestoreError ?: error)
    }
}
