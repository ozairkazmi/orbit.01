package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BranchContribution
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.LoopContribution
import com.example.data.model.OpenLoop
import com.example.data.model.PublicProfile
import com.example.data.model.TopicBranch
import com.example.data.model.UiState
import com.example.data.model.World
import com.example.data.model.WorldTopic
import com.example.data.remote.friendlyFirestoreErrorMessage
import com.example.data.repository.CommunityRepository
import com.example.data.repository.WorldRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WorldsCirclesViewModel(
    private val worldRepository: WorldRepository,
    private val communityRepository: CommunityRepository,
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _followedWorldIds = MutableStateFlow<Set<String>>(emptySet())
    val followedWorldIds: StateFlow<Set<String>> = _followedWorldIds.asStateFlow()

    private val _followedLoopIds = MutableStateFlow<Set<String>>(emptySet())
    val followedLoopIds: StateFlow<Set<String>> = _followedLoopIds.asStateFlow()

    private val _selectedCircleId = MutableStateFlow<String?>(null)
    private val _selectedLoopId = MutableStateFlow<String?>(null)

    val worlds: StateFlow<UiState<List<World>>> = worldRepository.observeWorlds()
        .toUiStateFlow("observeWorlds")

    val topics: StateFlow<UiState<List<WorldTopic>>> = worldRepository.observeTopics()
        .toUiStateFlow("observeTopics")

    val branches: StateFlow<UiState<List<TopicBranch>>> = worldRepository.observeBranches()
        .toUiStateFlow("observeBranches")

    val branchContributions: StateFlow<UiState<List<BranchContribution>>> = worldRepository.observeContributions()
        .toUiStateFlow("observeBranchContributions")

    val circles: StateFlow<UiState<List<Circle>>> = communityRepository.observeCircles()
        .toUiStateFlow("observeCircles")

    val openLoops: StateFlow<UiState<List<OpenLoop>>> = communityRepository.observeOpenLoops()
        .toUiStateFlow("observeOpenLoops")

    val selectedCircleMembers: StateFlow<UiState<List<CircleMember>>> = _selectedCircleId
        .flatMapLatest { circleId ->
            if (circleId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else communityRepository.observeCircleMembers(circleId).toUiStateFlow("observeCircleMembers")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val selectedLoopContributions: StateFlow<UiState<List<LoopContribution>>> = _selectedLoopId
        .flatMapLatest { loopId ->
            if (loopId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else communityRepository.observeLoopContributions(loopId).toUiStateFlow("observeLoopContributions")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun selectCircle(circleId: String?) {
        _selectedCircleId.value = circleId
    }

    fun selectLoop(loopId: String?) {
        _selectedLoopId.value = loopId
    }

    fun syncWorldMemberships(worldList: List<World>) {
        viewModelScope.launch {
            val followed = mutableSetOf<String>()
            worldList.take(30).forEach { w ->
                if (worldRepository.isFollowingWorld(w.id)) followed.add(w.id)
            }
            _followedWorldIds.value = followed
        }
    }

    fun syncLoopMemberships(loopList: List<OpenLoop>) {
        viewModelScope.launch {
            val followed = mutableSetOf<String>()
            loopList.take(30).forEach { l ->
                if (communityRepository.isFollowingLoop(l.id)) followed.add(l.id)
            }
            _followedLoopIds.value = followed
        }
    }

    fun bootstrapStarterWorlds(author: PublicProfile) {
        viewModelScope.launch {
            worldRepository.bootstrapStarterWorlds(author)
                .onSuccess { _actionMessage.value = "Starter Orbit Worlds & branching topics launched!" }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleFollowWorld(world: World) {
        viewModelScope.launch {
            worldRepository.toggleFollowWorld(world)
                .onSuccess { joined ->
                    _followedWorldIds.value = if (joined) _followedWorldIds.value + world.id else _followedWorldIds.value - world.id
                    _actionMessage.value = if (joined) "Joined ${world.name}" else "Left ${world.name}"
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun createWorld(name: String, description: String, category: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            worldRepository.createWorld(name, description, category)
                .onSuccess { id ->
                    _followedWorldIds.value = _followedWorldIds.value + id
                    _actionMessage.value = "Created $name"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun createTopicWithBranches(
        world: World,
        author: PublicProfile,
        title: String,
        summary: String,
        branches: List<Pair<String, String>>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            worldRepository.createTopicWithInitialBranches(world, author, title, summary, branches)
                .onSuccess {
                    _actionMessage.value = "Topic published to ${world.name}"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun createBranch(
        topic: WorldTopic,
        author: PublicProfile,
        stanceTitle: String,
        description: String,
        accentType: String,
        parentBranchId: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            worldRepository.createBranch(topic, author, stanceTitle, description, accentType, parentBranchId)
                .onSuccess {
                    _actionMessage.value = "Perspective branch added"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun addBranchContribution(branch: TopicBranch, author: PublicProfile, content: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            worldRepository.addBranchContribution(branch, author, content)
                .onSuccess {
                    _actionMessage.value = "Perspective added"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun upvoteBranch(branchId: String) {
        viewModelScope.launch {
            worldRepository.upvoteBranch(branchId)
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun upvoteContribution(contributionId: String) {
        viewModelScope.launch {
            worldRepository.upvoteContribution(contributionId)
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun createCircle(
        creator: PublicProfile,
        name: String,
        description: String,
        category: String,
        rules: List<String>,
        privateCircle: Boolean,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            communityRepository.createCircle(creator, name, description, category, rules, privateCircle)
                .onSuccess {
                    _actionMessage.value = "Created Circle: $name"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleJoinCircle(circle: Circle, user: PublicProfile, isMember: Boolean) {
        viewModelScope.launch {
            communityRepository.toggleJoinCircle(circle, user, isMember)
                .onSuccess { joined ->
                    _actionMessage.value = if (joined) "Joined ${circle.name}" else "Left ${circle.name}"
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun updateCircleMemberRole(circleId: String, targetUserId: String, newRole: String) {
        viewModelScope.launch {
            communityRepository.updateCircleMemberRole(circleId, targetUserId, newRole)
                .onSuccess { _actionMessage.value = "Member role updated to $newRole" }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun removeCircleMember(circle: Circle, targetUserId: String) {
        viewModelScope.launch {
            communityRepository.removeCircleMember(circle, targetUserId)
                .onSuccess { _actionMessage.value = "Member removed" }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun createOpenLoop(
        creator: PublicProfile,
        title: String,
        prompt: String,
        invitedUsernames: List<String>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            communityRepository.createOpenLoop(creator, title, prompt, invitedUsernames)
                .onSuccess { id ->
                    _followedLoopIds.value = _followedLoopIds.value + id
                    _actionMessage.value = "Open Loop started!"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun addLoopContribution(
        loop: OpenLoop,
        author: PublicProfile,
        content: String,
        mediaUrl: String?,
        existingContributors: Set<String>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val isNew = author.userId !in existingContributors
            communityRepository.addLoopContribution(loop, author, content, mediaUrl, isNew)
                .onSuccess {
                    _actionMessage.value = "Contribution added to Loop"
                    onSuccess()
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun voteLoopContribution(loopId: String, contributionId: String) {
        viewModelScope.launch {
            communityRepository.voteLoopContribution(loopId, contributionId)
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
        }
    }

    fun toggleFollowLoop(loop: OpenLoop) {
        viewModelScope.launch {
            communityRepository.toggleFollowLoop(loop)
                .onSuccess { following ->
                    _followedLoopIds.value = if (following) _followedLoopIds.value + loop.id else _followedLoopIds.value - loop.id
                    _actionMessage.value = if (following) "Following Open Loop" else "Unfollowed Open Loop"
                }
                .onFailure { _actionMessage.value = friendlyFirestoreErrorMessage(it) }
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
                Log.w("WorldsCirclesVM", "Error in $tag", rootError)
                emit(UiState.Error(friendlyFirestoreErrorMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
