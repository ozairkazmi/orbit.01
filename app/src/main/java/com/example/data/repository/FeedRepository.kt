package com.example.data.repository

import com.example.data.model.Comment
import com.example.data.model.PollVote
import com.example.data.model.Post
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

class FeedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observePublicPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePostComments(postId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun hasUserLikedPost(postId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return runCatching {
            db.collection("posts").document(postId).collection("likes").document(uid).get().await().exists()
        }.getOrDefault(false)
    }

    suspend fun getUserPollVote(postId: String): Int? {
        val uid = auth.currentUser?.uid ?: return null
        return runCatching {
            val doc = db.collection("posts").document(postId).collection("poll_votes").document(uid).get().await()
            if (doc.exists()) (doc.getLong("optionIndex"))?.toInt() else null
        }.getOrNull()
    }

    suspend fun createPost(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("posts").document()
        return try {
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty() || !mediaUrl.isNullOrBlank() || !pollQuestion.isNullOrBlank()) {
                "Post cannot be empty."
            }
            val cleanPollOptions = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
            if (postType == "poll") {
                require(!pollQuestion.isNullOrBlank() && cleanPollOptions.size >= 2) {
                    "Polls require a question and at least 2 options."
                }
            }

            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorDisplayName" to author.displayName,
                "authorAvatarUrl" to author.avatarUrl?.take(500),
                "postType" to postType,
                "text" to cleanText,
                "mediaUrl" to mediaUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "worldId" to worldId?.takeIf { it.isNotBlank() },
                "worldName" to worldName?.take(60)?.takeIf { it.isNotBlank() },
                "circleId" to circleId?.takeIf { it.isNotBlank() },
                "circleName" to circleName?.take(60)?.takeIf { it.isNotBlank() },
                "visibility" to "public",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "pollQuestion" to pollQuestion?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "pollOptions" to cleanPollOptions.takeIf { it.isNotEmpty() },
                "pollVoteCounts" to if (cleanPollOptions.isNotEmpty()) List(cleanPollOptions.size) { 0L } else null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            db.collection("public_profiles").document(uid)
                .update(mapOf("postsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(actor: PublicProfile, post: Post): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val postRef = db.collection("posts").document(post.id)
        val likeRef = postRef.collection("likes").document(uid)
        return try {
            val exists = likeRef.get().await().exists()
            if (exists) {
                likeRef.delete().await()
                if (post.likesCount > 0) {
                    postRef.update(mapOf("likesCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
                Result.success(false)
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                postRef.update(mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()

                if (post.authorId != uid) {
                    val notifId = "like_${post.id}_$uid"
                    runCatching {
                        db.collection("users").document(post.authorId)
                            .collection("notifications").document(notifId)
                            .set(
                                mapOf(
                                    "recipientId" to post.authorId,
                                    "actorId" to uid,
                                    "actorUsername" to actor.username,
                                    "actorDisplayName" to actor.displayName,
                                    "type" to "like",
                                    "targetId" to post.id,
                                    "message" to "@${actor.username} liked your post",
                                    "read" to false,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                )
                            ).await()
                    }
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, likeRef.path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        actor: PublicProfile,
        post: Post,
        text: String,
        parentCommentId: String? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        val postRef = db.collection("posts").document(post.id)
        val commentRef = postRef.collection("comments").document()
        return try {
            val payload = mapOf(
                "postId" to post.id,
                "authorId" to uid,
                "authorUsername" to actor.username,
                "authorDisplayName" to actor.displayName,
                "parentCommentId" to parentCommentId?.takeIf { it.isNotBlank() },
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            commentRef.set(payload).await()
            postRef.update(mapOf("commentsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()

            if (post.authorId != uid) {
                val notifRef = db.collection("users").document(post.authorId).collection("notifications").document()
                val type = if (parentCommentId != null) "reply" else "comment"
                notifRef.set(
                    mapOf(
                        "recipientId" to post.authorId,
                        "actorId" to uid,
                        "actorUsername" to actor.username,
                        "actorDisplayName" to actor.displayName,
                        "type" to type,
                        "targetId" to post.id,
                        "message" to "@${actor.username} commented: \"${cleanText.take(60)}\"",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun voteOnPoll(post: Post, optionIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (optionIndex !in post.pollOptions.indices) {
            return Result.failure(IllegalArgumentException("Invalid poll option."))
        }
        val postRef = db.collection("posts").document(post.id)
        val voteRef = postRef.collection("poll_votes").document(uid)
        return try {
            val existingVote = voteRef.get().await()
            if (existingVote.exists()) {
                return Result.failure(IllegalStateException("You have already voted on this poll."))
            }
            voteRef.set(
                mapOf(
                    "userId" to uid,
                    "postId" to post.id,
                    "optionIndex" to optionIndex.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val currentCounts = if (post.pollVoteCounts.size == post.pollOptions.size) {
                post.pollVoteCounts.toMutableList()
            } else {
                MutableList(post.pollOptions.size) { 0L }
            }
            currentCounts[optionIndex] = currentCounts[optionIndex] + 1L
            postRef.update(
                mapOf(
                    "pollVoteCounts" to currentCounts,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, voteRef.path)
            Result.failure(e)
        }
    }

    suspend fun incrementShare(postId: String): Result<Unit> {
        val postRef = db.collection("posts").document(postId)
        return try {
            postRef.update(mapOf("sharesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val postRef = db.collection("posts").document(postId)
        return try {
            postRef.update(mapOf("visibility" to "removed", "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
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
