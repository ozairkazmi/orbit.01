package com.example.data.repository

import com.example.data.model.BranchContribution
import com.example.data.model.PublicProfile
import com.example.data.model.TopicBranch
import com.example.data.model.World
import com.example.data.model.WorldTopic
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

class WorldRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeWorlds(): Flow<List<World>> = flow {
        val uid = requireUserId()
        val path = "worlds"
        emitAll(
            db.collection("worlds")
                .whereEqualTo("visibility", "public")
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(World::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.membersCount }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeTopics(): Flow<List<WorldTopic>> = flow {
        val uid = requireUserId()
        val path = "world_topics"
        emitAll(
            db.collection("world_topics")
                .whereEqualTo("visibility", "public")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorldTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeBranches(): Flow<List<TopicBranch>> = flow {
        val uid = requireUserId()
        val path = "topic_branches"
        emitAll(
            db.collection("topic_branches")
                .whereEqualTo("visibility", "public")
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TopicBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.votesCount }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeContributions(): Flow<List<BranchContribution>> = flow {
        val uid = requireUserId()
        val path = "branch_contributions"
        emitAll(
            db.collection("branch_contributions")
                .whereEqualTo("visibility", "public")
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BranchContribution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.upvotesCount }
                }
                .catch { error -> unwrapAndThrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun isFollowingWorld(worldId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return runCatching {
            db.collection("worlds").document(worldId).collection("members").document(uid).get().await().exists()
        }.getOrDefault(false)
    }

    suspend fun toggleFollowWorld(world: World): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val worldRef = db.collection("worlds").document(world.id)
        val memberRef = worldRef.collection("members").document(uid)
        return try {
            val exists = memberRef.get().await().exists()
            if (exists) {
                memberRef.delete().await()
                if (world.membersCount > 0) {
                    worldRef.update(mapOf("membersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
                Result.success(false)
            } else {
                memberRef.set(
                    mapOf("worldId" to world.id, "userId" to uid, "createdAt" to FieldValue.serverTimestamp())
                ).await()
                worldRef.update(mapOf("membersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun createWorld(name: String, description: String, category: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("worlds").document()
        return try {
            require(name.trim().length in 2..60) { "World name must be 2-60 characters." }
            require(description.trim().length in 2..300) { "Description must be 2-300 characters." }
            docRef.set(
                mapOf(
                    "name" to name.trim().take(60),
                    "description" to description.trim().take(300),
                    "category" to category.trim().ifEmpty { "General" }.take(40),
                    "coverKey" to "tech_banner",
                    "creatorId" to uid,
                    "membersCount" to 1L,
                    "topicsCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            docRef.collection("members").document(uid)
                .set(mapOf("worldId" to docRef.id, "userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createTopicWithInitialBranches(
        world: World,
        author: PublicProfile,
        title: String,
        summary: String,
        initialBranches: List<Pair<String, String>>,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val topicRef = db.collection("world_topics").document()
        return try {
            require(title.trim().length in 3..140) { "Topic title must be 3-140 characters." }
            val cleanBranches = initialBranches.filter { it.first.isNotBlank() }
            topicRef.set(
                mapOf(
                    "worldId" to world.id,
                    "worldName" to world.name,
                    "title" to title.trim().take(140),
                    "summary" to summary.trim().take(400),
                    "creatorId" to uid,
                    "creatorUsername" to author.username,
                    "branchesCount" to cleanBranches.size.toLong(),
                    "contributionsCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("worlds").document(world.id)
                .update(mapOf("topicsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                .await()

            cleanBranches.forEach { (stance, accent) ->
                db.collection("topic_branches").document().set(
                    mapOf(
                        "topicId" to topicRef.id,
                        "worldId" to world.id,
                        "stanceTitle" to stance.trim().take(120),
                        "description" to "Explore and build arguments for this perspective.",
                        "accentType" to accent,
                        "creatorId" to uid,
                        "creatorUsername" to author.username,
                        "votesCount" to 0L,
                        "contributionsCount" to 0L,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(topicRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, topicRef.path)
            Result.failure(e)
        }
    }

    suspend fun createBranch(
        topic: WorldTopic,
        author: PublicProfile,
        stanceTitle: String,
        description: String,
        accentType: String,
        parentBranchId: String? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val branchRef = db.collection("topic_branches").document()
        return try {
            require(stanceTitle.trim().length in 2..120) { "Perspective title must be 2-120 characters." }
            val payload = mapOf(
                "topicId" to topic.id,
                "worldId" to topic.worldId,
                "stanceTitle" to stanceTitle.trim().take(120),
                "description" to description.trim().take(300),
                "accentType" to accentType,
                "parentBranchId" to parentBranchId?.takeIf { it.isNotBlank() },
                "creatorId" to uid,
                "creatorUsername" to author.username,
                "votesCount" to 0L,
                "contributionsCount" to 0L,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            branchRef.set(payload).await()
            db.collection("world_topics").document(topic.id)
                .update(mapOf("branchesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, branchRef.path)
            Result.failure(e)
        }
    }

    suspend fun addBranchContribution(
        branch: TopicBranch,
        author: PublicProfile,
        content: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("branch_contributions").document()
        return try {
            require(content.trim().length in 2..600) { "Argument must be 2-600 characters." }
            ref.set(
                mapOf(
                    "branchId" to branch.id,
                    "topicId" to branch.topicId,
                    "worldId" to branch.worldId,
                    "authorId" to uid,
                    "authorUsername" to author.username,
                    "authorDisplayName" to author.displayName,
                    "content" to content.trim().take(600),
                    "upvotesCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("topic_branches").document(branch.id)
                .update(mapOf("contributionsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            db.collection("world_topics").document(branch.topicId)
                .update(mapOf("contributionsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun upvoteBranch(branchId: String): Result<Unit> {
        val ref = db.collection("topic_branches").document(branchId)
        return try {
            ref.update(mapOf("votesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun upvoteContribution(contributionId: String): Result<Unit> {
        val ref = db.collection("branch_contributions").document(contributionId)
        return try {
            ref.update(mapOf("upvotesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun bootstrapStarterWorlds(author: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val starterWorlds = listOf(
                Triple("Technology World", "AI, robotics, open-source software, and the future of computing.", "Technology"),
                Triple("Science World", "Space exploration, physics, biotech, and empirical breakthroughs.", "Science"),
                Triple("Education World", "Reimagining learning, classrooms, tools, and global mentorship.", "Education"),
                Triple("Creativity World", "Visual design, architecture, writing, and digital craft.", "Creativity"),
                Triple("Music World", "Production, live soundscapes, theory, and independent artists.", "Music"),
                Triple("Business World", "Founders, sustainable models, product strategy, and leadership.", "Business"),
            )
            val worldIds = mutableListOf<Pair<String, String>>()
            starterWorlds.forEach { (name, desc, cat) ->
                val ref = db.collection("worlds").document()
                ref.set(
                    mapOf(
                        "name" to name,
                        "description" to desc,
                        "category" to cat,
                        "coverKey" to "tech_banner",
                        "creatorId" to uid,
                        "membersCount" to 1L,
                        "topicsCount" to if (name == "Education World" || name == "Technology World") 1L else 0L,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                ref.collection("members").document(uid)
                    .set(mapOf("worldId" to ref.id, "userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                    .await()
                worldIds.add(ref.id to name)
            }

            // Create the signature connected-branch topic: "Will AI change education?"
            val eduWorld = worldIds.first { it.second == "Education World" }
            val topicRef = db.collection("world_topics").document()
            topicRef.set(
                mapOf(
                    "worldId" to eduWorld.first,
                    "worldName" to eduWorld.second,
                    "title" to "Will AI change education?",
                    "summary" to "Explore how intelligent tools reshape classrooms, student agency, and the role of educators.",
                    "creatorId" to uid,
                    "creatorUsername" to author.username,
                    "branchesCount" to 4L,
                    "contributionsCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val branches = listOf(
                Triple("AI will improve education", "Personalized tutoring and instant feedback unlock mastery for every learner.", "pro"),
                Triple("AI will create new problems", "Over-reliance on automated answers risks weakening critical thinking and equity.", "caution"),
                Triple("AI should support teachers", "Automating grading and prep frees educators for deeper human mentorship.", "support"),
                Triple("AI should not replace teachers", "Empathy, classroom community, and lived inspiration remain irreducibly human.", "preserve"),
            )
            var rootBranchId: String? = null
            branches.forEachIndexed { idx, (stance, desc, accent) ->
                val bRef = db.collection("topic_branches").document()
                val payload = mapOf(
                    "topicId" to topicRef.id,
                    "worldId" to eduWorld.first,
                    "stanceTitle" to stance,
                    "description" to desc,
                    "accentType" to accent,
                    "parentBranchId" to if (idx >= 2) rootBranchId else null,
                    "creatorId" to uid,
                    "creatorUsername" to author.username,
                    "votesCount" to (4 - idx).toLong(),
                    "contributionsCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                bRef.set(payload).await()
                if (idx == 0) rootBranchId = bRef.id
            }

            // Also seed one topic in Technology World
            val techWorld = worldIds.first { it.second == "Technology World" }
            val techTopicRef = db.collection("world_topics").document()
            techTopicRef.set(
                mapOf(
                    "worldId" to techWorld.first,
                    "worldName" to techWorld.second,
                    "title" to "Open-source vs closed frontier models",
                    "summary" to "Comparing transparency, safety governance, and community innovation.",
                    "creatorId" to uid,
                    "creatorUsername" to author.username,
                    "branchesCount" to 2L,
                    "contributionsCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            listOf(
                Triple("Open ecosystems accelerate safety", "Shared auditing uncovers flaws faster than closed teams.", "pro"),
                Triple("Gated releases prevent misuse", "Staged access allows safeguards to mature before broad release.", "caution"),
            ).forEach { (stance, desc, accent) ->
                db.collection("topic_branches").document().set(
                    mapOf(
                        "topicId" to techTopicRef.id,
                        "worldId" to techWorld.first,
                        "stanceTitle" to stance,
                        "description" to desc,
                        "accentType" to accent,
                        "creatorId" to uid,
                        "creatorUsername" to author.username,
                        "votesCount" to 2L,
                        "contributionsCount" to 0L,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "worlds")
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
