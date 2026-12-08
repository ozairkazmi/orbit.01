package com.example.data.repository

import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.LoopContribution
import com.example.data.model.OpenLoop
import com.example.data.model.PublicProfile
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeCircles(): Flow<List<Circle>> = flow {
        val uid = requireUserId()
        val path = "circles"
        emitAll(
            db.collection("circles")
                .whereEqualTo("visibility", "public")
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.membersCount }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCircleMembers(circleId: String): Flow<List<CircleMember>> = flow {
        val uid = requireUserId()
        val path = "circles/$circleId/members"
        emitAll(
            db.collection("circles").document(circleId).collection("members")
                .whereEqualTo("circleId", circleId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CircleMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeOpenLoops(): Flow<List<OpenLoop>> = flow {
        val uid = requireUserId()
        val path = "open_loops"
        emitAll(
            db.collection("open_loops")
                .whereEqualTo("visibility", "public")
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OpenLoop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeLoopContributions(loopId: String): Flow<List<LoopContribution>> = flow {
        val uid = requireUserId()
        val path = "open_loops/$loopId/contributions"
        emitAll(
            db.collection("open_loops").document(loopId).collection("contributions")
                .whereEqualTo("loopId", loopId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LoopContribution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createCircle(
        creator: PublicProfile,
        name: String,
        description: String,
        category: String,
        rules: List<String>,
        privateCircle: Boolean,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("circles").document()
        return try {
            require(name.trim().length in 2..60) { "Circle name must be 2-60 characters." }
            require(description.trim().length in 2..300) { "Description must be 2-300 characters." }
            val cleanRules = rules.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            ref.set(
                mapOf(
                    "name" to name.trim().take(60),
                    "description" to description.trim().take(300),
                    "category" to category.trim().ifEmpty { "Community" }.take(40),
                    "coverKey" to "circle_banner",
                    "rules" to cleanRules,
                    "creatorId" to uid,
                    "creatorUsername" to creator.username,
                    "moderatorIds" to listOf(uid),
                    "privateCircle" to privateCircle,
                    "membersCount" to 1L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.collection("members").document(uid).set(
                mapOf(
                    "circleId" to ref.id,
                    "userId" to uid,
                    "username" to creator.username,
                    "displayName" to creator.displayName,
                    "role" to "owner",
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinCircle(circle: Circle, user: PublicProfile, isMember: Boolean): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val circleRef = db.collection("circles").document(circle.id)
        val memberRef = circleRef.collection("members").document(uid)
        return try {
            if (isMember) {
                memberRef.delete().await()
                if (circle.membersCount > 0) {
                    circleRef.update(mapOf("membersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
                Result.success(false)
            } else {
                memberRef.set(
                    mapOf(
                        "circleId" to circle.id,
                        "userId" to uid,
                        "username" to user.username,
                        "displayName" to user.displayName,
                        "role" to "member",
                        "status" to "active",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                circleRef.update(mapOf("membersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCircleMemberRole(circleId: String, targetUserId: String, newRole: String): Result<Unit> {
        val memberRef = db.collection("circles").document(circleId).collection("members").document(targetUserId)
        return try {
            memberRef.update(mapOf("role" to newRole, "status" to "active")).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeCircleMember(circle: Circle, targetUserId: String): Result<Unit> {
        val circleRef = db.collection("circles").document(circle.id)
        val memberRef = circleRef.collection("members").document(targetUserId)
        return try {
            memberRef.delete().await()
            if (circle.membersCount > 0) {
                circleRef.update(mapOf("membersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun createOpenLoop(
        creator: PublicProfile,
        title: String,
        prompt: String,
        invitedUsernames: List<String>,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("open_loops").document()
        return try {
            require(title.trim().length in 3..120) { "Loop title must be 3-120 characters." }
            require(prompt.trim().length in 3..600) { "Prompt must be 3-600 characters." }
            val cleanInvites = invitedUsernames.map { it.trim().removePrefix("@").lowercase() }
                .filter { it.isNotEmpty() }.take(20)
            ref.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "prompt" to prompt.trim().take(600),
                    "creatorId" to uid,
                    "creatorUsername" to creator.username,
                    "creatorDisplayName" to creator.displayName,
                    "invitedUsernames" to cleanInvites,
                    "contributorsCount" to 1L,
                    "contributionsCount" to 0L,
                    "followersCount" to 1L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.collection("followers").document(uid)
                .set(mapOf("loopId" to ref.id, "userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addLoopContribution(
        loop: OpenLoop,
        author: PublicProfile,
        content: String,
        mediaUrl: String? = null,
        isNewContributor: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val loopRef = db.collection("open_loops").document(loop.id)
        val contribRef = loopRef.collection("contributions").document()
        return try {
            require(content.trim().length in 2..600) { "Contribution must be 2-600 characters." }
            val payload = mapOf(
                "loopId" to loop.id,
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorDisplayName" to author.displayName,
                "content" to content.trim().take(600),
                "mediaUrl" to mediaUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "votesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            contribRef.set(payload).await()
            loopRef.update(
                mapOf(
                    "contributionsCount" to FieldValue.increment(1),
                    "contributorsCount" to FieldValue.increment(if (isNewContributor) 1L else 0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, contribRef.path)
            Result.failure(e)
        }
    }

    suspend fun voteLoopContribution(loopId: String, contributionId: String): Result<Unit> {
        val ref = db.collection("open_loops").document(loopId).collection("contributions").document(contributionId)
        return try {
            ref.update(mapOf("votesCount" to FieldValue.increment(1))).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun isFollowingLoop(loopId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return runCatching {
            db.collection("open_loops").document(loopId).collection("followers").document(uid).get().await().exists()
        }.getOrDefault(false)
    }

    suspend fun toggleFollowLoop(loop: OpenLoop): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val loopRef = db.collection("open_loops").document(loop.id)
        val followerRef = loopRef.collection("followers").document(uid)
        return try {
            val exists = followerRef.get().await().exists()
            if (exists) {
                followerRef.delete().await()
                if (loop.followersCount > 0) {
                    loopRef.update(mapOf("followersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
                Result.success(false)
            } else {
                followerRef.set(mapOf("loopId" to loop.id, "userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                loopRef.update(mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, followerRef.path)
            Result.failure(e)
        }
    }

    private fun unwrapAndThrow(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }
}
