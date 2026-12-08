package com.example.data.repository

import com.example.data.model.Bookmark
import com.example.data.model.PublicProfile
import com.example.data.model.ThemeMode
import com.example.data.model.UserRelation
import com.example.data.model.UserSettings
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

class ProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeMyProfile(userId: String): Flow<PublicProfile?> = flow {
        val path = "public_profiles/$userId"
        emitAll(
            db.collection("public_profiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeAllProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("deactivated", false)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeMySettings(userId: String): Flow<UserSettings?> = flow {
        val path = "user_settings/$userId"
        emitAll(
            db.collection("user_settings").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndThrow(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeFollowing(userId: String): Flow<List<UserRelation>> = flow {
        val path = "users/$userId/following"
        emitAll(
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { it.toObjects(UserRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeBlocks(userId: String): Flow<List<UserRelation>> = flow {
        val path = "users/$userId/blocks"
        emitAll(
            db.collection("users").document(userId).collection("blocks")
                .snapshots()
                .map { it.toObjects(UserRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMutes(userId: String): Flow<List<UserRelation>> = flow {
        val path = "users/$userId/mutes"
        emitAll(
            db.collection("users").document(userId).collection("mutes")
                .snapshots()
                .map { it.toObjects(UserRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Bookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun ensureInitialProfile(
        displayNameInput: String,
        usernameInput: String,
        bioInput: String?,
        interestsInput: List<String>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            val cleanUsername = usernameInput.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            require(cleanUsername.length in 3..30) { "Username must be 3-30 lowercase letters, numbers, or underscores." }
            val cleanDisplay = displayNameInput.trim().take(50)
            require(cleanDisplay.isNotEmpty()) { "Display name is required." }

            val usernameRef = db.collection("usernames").document(cleanUsername)
            val existingClaim = usernameRef.get().await()
            if (existingClaim.exists() && existingClaim.getString("userId") != uid) {
                return Result.failure(IllegalStateException("Username @$cleanUsername is already taken."))
            }

            val profileRef = db.collection("public_profiles").document(uid)
            val existingProfile = profileRef.get().await()
            if (!existingClaim.exists()) {
                usernameRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to cleanUsername,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (!existingProfile.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "displayName" to cleanDisplay,
                    "bio" to bioInput?.trim()?.take(220)?.takeIf { it.isNotEmpty() },
                    "interests" to interestsInput.take(10),
                    "avatarUrl" to auth.currentUser?.photoUrl?.toString()?.take(500),
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "postsCount" to 0L,
                    "showLikesPublicly" to false,
                    "privateAccount" to false,
                    "deactivated" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                profileRef.set(payload).await()
            }

            val settingsRef = db.collection("user_settings").document(uid)
            if (!settingsRef.get().await().exists()) {
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "email" to auth.currentUser?.email?.take(200),
                    "notifyMentions" to true,
                    "notifyFollows" to true,
                    "notifyLikesComments" to true,
                    "notifyWorldActivity" to true,
                    "themeMode" to ThemeMode.SYSTEM.wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                settingsRef.set(settingsPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        currentProfile: PublicProfile,
        displayName: String,
        username: String,
        bio: String,
        location: String,
        website: String,
        interests: List<String>,
        avatarUrl: String?,
        showLikesPublicly: Boolean,
        privateAccount: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            require(cleanUsername.length in 3..30) { "Username must be 3-30 lowercase characters." }
            val cleanDisplay = displayName.trim().take(50)
            require(cleanDisplay.isNotEmpty()) { "Display name cannot be empty." }

            if (cleanUsername != currentProfile.username) {
                val newClaimRef = db.collection("usernames").document(cleanUsername)
                val claimSnap = newClaimRef.get().await()
                if (claimSnap.exists() && claimSnap.getString("userId") != uid) {
                    return Result.failure(IllegalStateException("Username @$cleanUsername is already taken."))
                }
                newClaimRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to cleanUsername,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                if (currentProfile.username.isNotBlank()) {
                    runCatching { db.collection("usernames").document(currentProfile.username).delete().await() }
                }
            }

            val updates = mutableMapOf<String, Any>(
                "username" to cleanUsername,
                "displayName" to cleanDisplay,
                "bio" to bio.trim().take(220),
                "location" to location.trim().take(60),
                "website" to website.trim().take(120),
                "interests" to interests.map { it.trim() }.filter { it.isNotEmpty() }.take(10),
                "showLikesPublicly" to showLikesPublicly,
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!avatarUrl.isNullOrBlank()) {
                updates["avatarUrl"] = avatarUrl.take(500)
            }
            db.collection("public_profiles").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        myProfile: PublicProfile,
        targetProfile: PublicProfile,
        currentlyFollowing: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetProfile.userId == uid) return Result.success(Unit)
        val path = "users/$uid/following/${targetProfile.userId}"
        return try {
            val followRef = db.collection("users").document(uid)
                .collection("following").document(targetProfile.userId)
            val myRef = db.collection("public_profiles").document(uid)
            val targetRef = db.collection("public_profiles").document(targetProfile.userId)

            if (currentlyFollowing) {
                followRef.delete().await()
                if (myProfile.followingCount > 0) {
                    myRef.update(mapOf("followingCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
                if (targetProfile.followersCount > 0) {
                    targetRef.update(mapOf("followersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            } else {
                followRef.set(
                    mapOf(
                        "targetUserId" to targetProfile.userId,
                        "targetUsername" to targetProfile.username,
                        "targetDisplayName" to targetProfile.displayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                myRef.update(mapOf("followingCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
                targetRef.update(mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()

                // Deterministic ID prevents duplicate follow notifications
                val notifId = "follow_${uid}"
                runCatching {
                    db.collection("users").document(targetProfile.userId)
                        .collection("notifications").document(notifId)
                        .set(
                            mapOf(
                                "recipientId" to targetProfile.userId,
                                "actorId" to uid,
                                "actorUsername" to myProfile.username,
                                "actorDisplayName" to myProfile.displayName,
                                "type" to "follow",
                                "targetId" to uid,
                                "message" to "@${myProfile.username} started following your orbit",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBlock(targetUser: PublicProfile, currentlyBlocked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/blocks/${targetUser.userId}"
        return try {
            val ref = db.collection("users").document(uid).collection("blocks").document(targetUser.userId)
            if (currentlyBlocked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "targetUserId" to targetUser.userId,
                        "targetUsername" to targetUser.username,
                        "targetDisplayName" to targetUser.displayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMute(targetUser: PublicProfile, currentlyMuted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/mutes/${targetUser.userId}"
        return try {
            val ref = db.collection("users").document(uid).collection("mutes").document(targetUser.userId)
            if (currentlyMuted) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "targetUserId" to targetUser.userId,
                        "targetUsername" to targetUser.username,
                        "targetDisplayName" to targetUser.displayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(postId: String, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/bookmarks/$postId"
        return try {
            val ref = db.collection("users").document(uid).collection("bookmarks").document(postId)
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                ref.set(mapOf("postId" to postId, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        notifyMentions: Boolean,
        notifyFollows: Boolean,
        notifyLikesComments: Boolean,
        notifyWorldActivity: Boolean,
        themeMode: ThemeMode,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "user_settings/$uid"
        return try {
            db.collection("user_settings").document(uid).update(
                mapOf(
                    "notifyMentions" to notifyMentions,
                    "notifyFollows" to notifyFollows,
                    "notifyLikesComments" to notifyLikesComments,
                    "notifyWorldActivity" to notifyWorldActivity,
                    "themeMode" to themeMode.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDeactivated(deactivated: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            db.collection("public_profiles").document(uid).update(
                mapOf("deactivated" to deactivated, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(username: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            if (username.isNotBlank()) {
                runCatching { db.collection("usernames").document(username).delete().await() }
            }
            runCatching { db.collection("user_settings").document(uid).delete().await() }
            db.collection("public_profiles").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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
