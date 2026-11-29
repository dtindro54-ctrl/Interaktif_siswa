package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.BintangPintarDao
import com.example.data.local.BintangPintarDatabase
import com.example.data.local.LocalQuizAttemptEntity
import com.example.data.local.UserProfileProgressDao
import com.example.data.local.UserProfileProgressEntity
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.ClassProgress
import com.example.model.Classroom
import com.example.model.CommunityPost
import com.example.model.LeaderboardEntry
import com.example.model.LearnerProfile
import com.example.model.LiveParticipant
import com.example.model.LiveRoom
import com.example.model.LiveRoomStatus
import com.example.model.MembershipTier
import com.example.model.ProfileRole
import com.example.model.QuizAttempt
import com.example.model.UserAccount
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class BintangPintarRepository(
    private val db: FirebaseFirestore,
    private val localDao: BintangPintarDao,
    private val profileDao: UserProfileProgressDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDao = BintangPintarDatabase.getInstance(context.applicationContext).dao(),
        profileDao = BintangPintarDatabase.getInstance(context.applicationContext).userProfileProgressDao()
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        return cleaned.ifBlank { "id_${UUID.randomUUID().toString().replace("-", "").take(12)}" }.take(120)
    }

    private fun currentMonthKey(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    // --- LOCAL ROOM OBSERVERS (ALWAYS WORK OFFLINE) ---

    fun observeLocalLearners(userId: String): Flow<List<LearnerProfile>> =
        profileDao.observeProfilesForAccount(userId).map { list -> list.map { it.toDomain() } }

    fun observeLocalAttempts(userId: String): Flow<List<QuizAttempt>> =
        localDao.observeAttempts(userId).map { list -> list.map { it.toDomain() } }

    // --- CLOUD REAL-TIME OBSERVERS ---

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId); throw error }
        )
    }

    fun observeCloudLearners(userId: String): Flow<List<LearnerProfile>> = flow {
        val path = "users/$userId/learners"
        emitAll(
            db.collection("users").document(userId).collection("learners")
                .snapshots()
                .map { snap ->
                    val profiles = snap.toObjects(LearnerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (profiles.isNotEmpty()) {
                        profileDao.upsertProfiles(profiles.map { UserProfileProgressEntity.fromDomain(it, synced = true) })
                    }
                    profiles
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeCloudAttempts(userId: String): Flow<List<QuizAttempt>> = flow {
        val path = "users/$userId/quiz_attempts"
        emitAll(
            db.collection("users").document(userId).collection("quiz_attempts")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(QuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    if (list.isNotEmpty()) {
                        localDao.upsertAttempts(
                            list.map {
                                LocalQuizAttemptEntity(
                                    id = it.id,
                                    userId = it.userId,
                                    learnerId = it.learnerId,
                                    learnerName = it.learnerName,
                                    moduleId = it.moduleId,
                                    moduleTitle = it.moduleTitle,
                                    score = it.score,
                                    correctCount = it.correctCount,
                                    totalQuestions = it.totalQuestions,
                                    durationSeconds = it.durationSeconds,
                                    monthKey = it.monthKey,
                                    offlineRecorded = it.offlineRecorded,
                                    createdAtMillis = (it.createdAt?.seconds ?: 0L) * 1000L,
                                    synced = true
                                )
                            }
                        )
                    }
                    list
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.points }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeCommunityPosts(userId: String): Flow<List<CommunityPost>> = flow {
        val path = "community_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeClassrooms(userId: String): Flow<List<Classroom>> = flow {
        val path = "classrooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeClassroomProgressForTeacher(classCode: String, teacherId: String): Flow<List<ClassProgress>> = flow {
        val normalized = sanitizeId(classCode.uppercase(Locale.US))
        val path = "classrooms/$normalized/progress"
        emitAll(
            db.collection("classrooms").document(normalized).collection("progress")
                .whereEqualTo("teacherId", teacherId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.points }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, teacherId); throw error }
        )
    }

    fun observeLiveRooms(userId: String): Flow<List<LiveRoom>> = flow {
        val path = "live_rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeLiveRoom(roomId: String, userId: String): Flow<LiveRoom?> = flow {
        val normalized = sanitizeId(roomId)
        val path = "live_rooms/$normalized"
        emitAll(
            db.collection("live_rooms").document(normalized)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId); throw error }
        )
    }

    fun observeLiveParticipants(roomId: String, userId: String): Flow<List<LiveParticipant>> = flow {
        val normalized = sanitizeId(roomId)
        val path = "live_rooms/$normalized/participants"
        emitAll(
            db.collection("live_rooms").document(normalized).collection("participants")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.score }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    // --- ACCOUNT & MULTI-USER FAMILY BOOTSTRAP ---

    suspend fun ensureAccountAndDefaultLearner(displayName: String, offlineMode: Boolean): Result<LearnerProfile> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanDisplay = displayName.trim().ifBlank { "Keluarga Bintang" }.take(60)
        val defaultLearnerId = "learner_utama"
        val defaultProfile = LearnerProfile(
            id = defaultLearnerId,
            userId = uid,
            name = cleanDisplay.split(" ").firstOrNull()?.take(30)?.ifBlank { "Bintang Cilik" } ?: "Bintang Cilik",
            gradeLevel = "Kelas 4 SD",
            role = ProfileRole.STUDENT.name,
            avatarSpecies = AvatarSpecies.STAR.name,
            avatarColor = AvatarColorOption.ORANGE.name,
            avatarAccessory = AvatarAccessory.GOGGLES.name,
            avatarFrame = AvatarFrame.SKY.name,
            points = 0,
            streakDays = 1,
            quizzesCompleted = 0,
            totalCorrect = 0,
            totalQuestions = 0,
            badges = emptyList(),
            dailyMissionCount = 0,
            praiseStickers = listOf("Semangat Belajar!")
        )

        if (offlineMode) {
            profileDao.upsertProfile(UserProfileProgressEntity.fromDomain(defaultProfile, synced = false))
            return Result.success(defaultProfile)
        }

        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val accountPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanDisplay,
                    "activeLearnerId" to defaultLearnerId,
                    "reminderEnabled" to true,
                    "reminderHour" to 16,
                    "reminderMinute" to 30,
                    "weeklyGoalStars" to 300,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(accountPayload).await()
            }

            val learnersSnap = userRef.collection("learners").get().await()
            if (learnersSnap.isEmpty) {
                val learnerRef = userRef.collection("learners").document(defaultLearnerId)
                learnerRef.set(learnerCreateMap(defaultProfile)).await()
                profileDao.upsertProfile(UserProfileProgressEntity.fromDomain(defaultProfile, synced = true))
                upsertLeaderboardInternal(defaultProfile)
                Result.success(defaultProfile)
            } else {
                val first = learnersSnap.toObjects(
                    LearnerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).first()
                Result.success(first)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            profileDao.upsertProfile(UserProfileProgressEntity.fromDomain(defaultProfile, synced = false))
            Result.failure(e)
        }
    }

    suspend fun updateAccountPreferences(
        activeLearnerId: String? = null,
        reminderEnabled: Boolean? = null,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        weeklyGoalStars: Int? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            if (docRef.get().await().exists()) {
                val updates = buildMap<String, Any> {
                    activeLearnerId?.let { put("activeLearnerId", it.take(120)) }
                    reminderEnabled?.let { put("reminderEnabled", it) }
                    reminderHour?.let { put("reminderHour", it.coerceIn(0, 23)) }
                    reminderMinute?.let { put("reminderMinute", it.coerceIn(0, 59)) }
                    weeklyGoalStars?.let { put("weeklyGoalStars", it.coerceIn(50, 10000)) }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to (auth.currentUser?.displayName?.take(60)?.ifBlank { "Keluarga Bintang" } ?: "Keluarga Bintang"),
                    "activeLearnerId" to (activeLearnerId?.take(120) ?: "learner_utama"),
                    "reminderEnabled" to (reminderEnabled ?: true),
                    "reminderHour" to (reminderHour ?: 16).coerceIn(0, 23),
                    "reminderMinute" to (reminderMinute ?: 30).coerceIn(0, 59),
                    "weeklyGoalStars" to (weeklyGoalStars ?: 300).coerceIn(50, 10000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFamilyLearner(
        name: String,
        gradeLevel: String,
        role: ProfileRole,
        species: AvatarSpecies,
        color: AvatarColorOption,
        offlineMode: Boolean
    ): Result<LearnerProfile> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(40)
        val cleanGrade = gradeLevel.trim().ifBlank { "Kelas 3 SD" }.take(30)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Nama profil tidak boleh kosong"))

        val learnerId = sanitizeId("learner_${UUID.randomUUID().toString().replace("-", "").take(10)}")
        val profile = LearnerProfile(
            id = learnerId,
            userId = uid,
            name = cleanName,
            gradeLevel = cleanGrade,
            role = role.name,
            avatarSpecies = species.name,
            avatarColor = color.name,
            avatarAccessory = AvatarAccessory.GOGGLES.name,
            avatarFrame = AvatarFrame.SKY.name,
            points = 0,
            streakDays = 1,
            quizzesCompleted = 0,
            totalCorrect = 0,
            totalQuestions = 0,
            badges = emptyList(),
            dailyMissionCount = 0,
            praiseStickers = emptyList()
        )

        profileDao.upsertProfile(UserProfileProgressEntity.fromDomain(profile, synced = false))
        if (offlineMode) return Result.success(profile)

        val path = "users/$uid/learners/$learnerId"
        return try {
            db.collection("users").document(uid).collection("learners").document(learnerId)
                .set(learnerCreateMap(profile)).await()
            profileDao.markProfileSynced(learnerId)
            upsertLeaderboardInternal(profile)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLearnerProfile(profile: LearnerProfile, offlineMode: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val updated = profile.copy(userId = uid)
        profileDao.upsertProfile(UserProfileProgressEntity.fromDomain(updated, synced = false))
        if (offlineMode) return Result.success(Unit)

        val path = "users/$uid/learners/${updated.id}"
        return try {
            val docRef = db.collection("users").document(uid).collection("learners").document(updated.id)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(learnerUpdateMap(updated)).await()
            } else {
                docRef.set(learnerCreateMap(updated)).await()
            }
            profileDao.markProfileSynced(updated.id)
            upsertLeaderboardInternal(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- QUIZ COMPLETION (OFFLINE-FIRST + CLOUD SYNC + CLASSROOM REAL-TIME UPDATE) ---

    suspend fun recordQuizCompletion(
        learner: LearnerProfile,
        moduleId: String,
        moduleTitle: String,
        scoreEarned: Int,
        correctCount: Int,
        totalQuestions: Int,
        durationSeconds: Int,
        newBadges: List<String>,
        offlineMode: Boolean
    ): Result<LearnerProfile> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val attemptId = sanitizeId("att_${UUID.randomUUID().toString().replace("-", "").take(12)}")
        val monthKey = currentMonthKey()
        val nextQuizzesCompleted = learner.quizzesCompleted + 1
        val nextStreak = if (nextQuizzesCompleted % 2 == 0) {
            (learner.streakDays + 1).coerceAtMost(10000)
        } else {
            learner.streakDays.coerceAtLeast(1)
        }
        val extraStreakBadge = if (nextStreak >= 3 && !learner.badges.contains("streak_3")) listOf("streak_3") else emptyList()
        val combinedBadges = (learner.badges + newBadges + extraStreakBadge).distinct().take(30)
        val updatedLearner = learner.copy(
            userId = uid,
            points = (learner.points + scoreEarned).coerceAtMost(1_000_000),
            streakDays = nextStreak,
            quizzesCompleted = nextQuizzesCompleted,
            totalCorrect = learner.totalCorrect + correctCount,
            totalQuestions = learner.totalQuestions + totalQuestions,
            badges = combinedBadges,
            dailyMissionCount = (learner.dailyMissionCount + 1).coerceAtMost(10)
        )

        val localAttempt = LocalQuizAttemptEntity(
            id = attemptId,
            userId = uid,
            learnerId = updatedLearner.id,
            learnerName = updatedLearner.name.take(40),
            moduleId = moduleId.take(40),
            moduleTitle = moduleTitle.take(60),
            score = scoreEarned.coerceIn(0, 10000),
            correctCount = correctCount.coerceIn(0, 100),
            totalQuestions = totalQuestions.coerceIn(1, 100),
            durationSeconds = durationSeconds.coerceIn(0, 7200),
            monthKey = monthKey,
            offlineRecorded = offlineMode,
            createdAtMillis = System.currentTimeMillis(),
            synced = false
        )

        // Always persist locally in Room first so offline mode never loses progress
        localDao.upsertAttempt(localAttempt)
        profileDao.upsertProfile(UserProfileProgressEntity.fromDomain(updatedLearner, synced = false))

        if (offlineMode) {
            return Result.success(updatedLearner)
        }

        val attemptPath = "users/$uid/quiz_attempts/$attemptId"
        return try {
            val attemptPayload = mapOf(
                "userId" to uid,
                "learnerId" to updatedLearner.id,
                "learnerName" to updatedLearner.name.take(40),
                "moduleId" to moduleId.take(40),
                "moduleTitle" to moduleTitle.take(60),
                "score" to scoreEarned.coerceIn(0, 10000),
                "correctCount" to correctCount.coerceIn(0, 100),
                "totalQuestions" to totalQuestions.coerceIn(1, 100),
                "durationSeconds" to durationSeconds.coerceIn(0, 7200),
                "monthKey" to monthKey,
                "offlineRecorded" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("quiz_attempts").document(attemptId)
                .set(attemptPayload).await()
            localDao.markAttemptSynced(attemptId)

            val learnerRef = db.collection("users").document(uid).collection("learners").document(updatedLearner.id)
            if (learnerRef.get().await().exists()) {
                learnerRef.update(learnerUpdateMap(updatedLearner)).await()
            } else {
                learnerRef.set(learnerCreateMap(updatedLearner)).await()
            }
            profileDao.markProfileSynced(updatedLearner.id)

            upsertLeaderboardInternal(updatedLearner)

            // Sync real-time progress to school classroom if joined
            val joinedCode = updatedLearner.classCode
            if (!joinedCode.isNullOrBlank()) {
                syncClassroomProgressInternal(updatedLearner, joinedCode, moduleTitle)
            }

            Result.success(updatedLearner)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptPath)
            // Local Room save already succeeded, return updated learner smoothly
            Result.success(updatedLearner)
        }
    }

    suspend fun syncPendingOfflineData(): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        var syncedCount = 0
        return try {
            val unsyncedProfiles = profileDao.getUnsyncedProfiles(uid)
            for (entity in unsyncedProfiles) {
                val domain = entity.toDomain()
                val docRef = db.collection("users").document(uid).collection("learners").document(domain.id)
                if (docRef.get().await().exists()) {
                    docRef.update(learnerUpdateMap(domain)).await()
                } else {
                    docRef.set(learnerCreateMap(domain)).await()
                }
                profileDao.markProfileSynced(domain.id)
                upsertLeaderboardInternal(domain)
                syncedCount++
            }

            val unsyncedAttempts = localDao.getUnsyncedAttempts(uid)
            for (att in unsyncedAttempts) {
                val docRef = db.collection("users").document(uid).collection("quiz_attempts").document(att.id)
                if (!docRef.get().await().exists()) {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "learnerId" to att.learnerId,
                            "learnerName" to att.learnerName.take(40),
                            "moduleId" to att.moduleId.take(40),
                            "moduleTitle" to att.moduleTitle.take(60),
                            "score" to att.score.coerceIn(0, 10000),
                            "correctCount" to att.correctCount.coerceIn(0, 100),
                            "totalQuestions" to att.totalQuestions.coerceIn(1, 100),
                            "durationSeconds" to att.durationSeconds.coerceIn(0, 7200),
                            "monthKey" to att.monthKey,
                            "offlineRecorded" to att.offlineRecorded,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                localDao.markAttemptSynced(att.id)
                syncedCount++
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/sync")
            Result.failure(e)
        }
    }

    // --- COMMUNITY DISCUSSION ---

    suspend fun createCommunityPost(
        learner: LearnerProfile,
        category: String,
        title: String,
        body: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(100)
        val cleanBody = body.trim().take(600)
        if (cleanTitle.length < 2 || cleanBody.length < 2) {
            return Result.failure(IllegalArgumentException("Judul dan isi diskusi minimal 2 karakter."))
        }
        val postId = sanitizeId("post_${UUID.randomUUID().toString().replace("-", "").take(12)}")
        val path = "community_posts/$postId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "authorName" to learner.name.take(40),
                "authorRole" to learner.role,
                "avatarSpecies" to learner.avatarSpecies,
                "avatarColor" to learner.avatarColor,
                "category" to category.take(40),
                "title" to cleanTitle,
                "body" to cleanBody,
                "likesCount" to 0,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("community_posts").document(postId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appreciateCommunityPost(postId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "community_posts/$postId"
        return try {
            db.collection("community_posts").document(postId).update(
                mapOf(
                    "likesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "community_posts/$postId"
        return try {
            db.collection("community_posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SCHOOL CLASSROOMS & REAL-TIME TEACHER REPORTING ---

    suspend fun createClassroom(
        teacherName: String,
        className: String,
        schoolName: String,
        rawCode: String
    ): Result<Classroom> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = sanitizeId(rawCode.trim().uppercase(Locale.US)).take(16)
        val cleanClass = className.trim().take(60)
        val cleanSchool = schoolName.trim().take(80)
        val cleanTeacher = teacherName.trim().ifBlank { "Guru Bintang" }.take(50)
        if (code.length < 3 || cleanClass.length < 2 || cleanSchool.length < 2) {
            return Result.failure(IllegalArgumentException("Kode kelas minimal 3 karakter, nama kelas & sekolah minimal 2 karakter."))
        }

        val path = "classrooms/$code"
        return try {
            val docRef = db.collection("classrooms").document(code)
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalArgumentException("Kode kelas $code sudah digunakan. Pilih kode kelas lain."))
            }
            val payload = mapOf(
                "teacherId" to uid,
                "teacherName" to cleanTeacher,
                "className" to cleanClass,
                "schoolName" to cleanSchool,
                "classCode" to code,
                "studentCount" to 0,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                Classroom(
                    id = code,
                    teacherId = uid,
                    teacherName = cleanTeacher,
                    className = cleanClass,
                    schoolName = cleanSchool,
                    classCode = code,
                    studentCount = 0
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinClassroom(learner: LearnerProfile, rawCode: String): Result<LearnerProfile> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = sanitizeId(rawCode.trim().uppercase(Locale.US)).take(16)
        if (code.length < 3) return Result.failure(IllegalArgumentException("Kode kelas tidak valid."))

        val path = "classrooms/$code"
        return try {
            val classSnap = db.collection("classrooms").document(code).get().await()
            if (!classSnap.exists()) {
                return Result.failure(IllegalArgumentException("Kelas dengan kode $code tidak ditemukan."))
            }
            val teacherId = classSnap.getString("teacherId")
                ?: return Result.failure(IllegalStateException("Data guru kelas tidak valid."))

            db.collection("classrooms").document(code).update(
                mapOf(
                    "studentCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updated = learner.copy(userId = uid, classCode = code)
            updateLearnerProfile(updated, offlineMode = false)
            syncClassroomProgressWithTeacher(updated, code, teacherId, "Baru Bergabung")
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- LIVE INTERACTIVE GAME ROOMS ---

    suspend fun createLiveRoom(
        hostLearner: LearnerProfile,
        moduleId: String,
        moduleTitle: String
    ): Result<LiveRoom> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val code = "BP" + (1000..9999).random()
        val path = "live_rooms/$code"
        return try {
            val payload = mapOf(
                "hostId" to uid,
                "hostName" to hostLearner.name.take(40),
                "roomCode" to code,
                "moduleId" to moduleId.take(40),
                "moduleTitle" to moduleTitle.take(60),
                "status" to LiveRoomStatus.WAITING.name,
                "currentQuestionIndex" to 0,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_rooms").document(code).set(payload).await()
            joinLiveRoom(code, hostLearner)
            Result.success(
                LiveRoom(
                    id = code,
                    hostId = uid,
                    hostName = hostLearner.name,
                    roomCode = code,
                    moduleId = moduleId,
                    moduleTitle = moduleTitle,
                    status = LiveRoomStatus.WAITING.name,
                    currentQuestionIndex = 0
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinLiveRoom(rawRoomCode: String, learner: LearnerProfile): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val roomCode = sanitizeId(rawRoomCode.trim().uppercase(Locale.US)).take(12)
        if (roomCode.length < 4) return Result.failure(IllegalArgumentException("Kode ruang minimal 4 karakter."))

        val participantId = sanitizeId("${uid}_${learner.id}")
        val path = "live_rooms/$roomCode/participants/$participantId"
        return try {
            val roomSnap = db.collection("live_rooms").document(roomCode).get().await()
            if (!roomSnap.exists()) {
                return Result.failure(IllegalArgumentException("Ruang Live $roomCode tidak ditemukan."))
            }
            val partRef = db.collection("live_rooms").document(roomCode)
                .collection("participants").document(participantId)
            if (!partRef.get().await().exists()) {
                partRef.set(
                    mapOf(
                        "userId" to uid,
                        "roomId" to roomCode,
                        "nickname" to learner.name.take(40),
                        "avatarSpecies" to learner.avatarSpecies,
                        "avatarColor" to learner.avatarColor,
                        "score" to 0,
                        "answeredCount" to 0,
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveRoomState(roomCode: String, status: LiveRoomStatus, questionIndex: Int): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val normalized = sanitizeId(roomCode)
        val path = "live_rooms/$normalized"
        return try {
            db.collection("live_rooms").document(normalized).update(
                mapOf(
                    "status" to status.name,
                    "currentQuestionIndex" to questionIndex.coerceIn(0, 20),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun submitLiveAnswer(roomCode: String, learner: LearnerProfile, addedScore: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val normalized = sanitizeId(roomCode)
        val participantId = sanitizeId("${uid}_${learner.id}")
        val path = "live_rooms/$normalized/participants/$participantId"
        return try {
            db.collection("live_rooms").document(normalized)
                .collection("participants").document(participantId)
                .update(
                    mapOf(
                        "score" to FieldValue.increment(addedScore.coerceIn(0, 500).toLong()),
                        "answeredCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    // --- INTERNAL HELPERS ---

    private suspend fun upsertLeaderboardInternal(profile: LearnerProfile) {
        val uid = auth.currentUser?.uid ?: return
        val entryId = sanitizeId("${uid}_${profile.id}")
        val path = "leaderboard/$entryId"
        try {
            val docRef = db.collection("leaderboard").document(entryId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "nickname" to profile.name.take(40),
                    "avatarSpecies" to profile.avatarSpecies,
                    "avatarColor" to profile.avatarColor,
                    "avatarAccessory" to profile.avatarAccessory,
                    "tier" to MembershipTier.fromPoints(profile.points).code,
                    "points" to profile.points.coerceIn(0, 1_000_000),
                    "streakDays" to profile.streakDays.coerceIn(0, 10000),
                    "badgesCount" to profile.badges.size.coerceIn(0, 50),
                    "classCode" to profile.classCode?.take(20)?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updates).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "learnerId" to profile.id,
                    "nickname" to profile.name.take(40),
                    "avatarSpecies" to profile.avatarSpecies,
                    "avatarColor" to profile.avatarColor,
                    "avatarAccessory" to profile.avatarAccessory,
                    "tier" to MembershipTier.fromPoints(profile.points).code,
                    "points" to profile.points.coerceIn(0, 1_000_000),
                    "streakDays" to profile.streakDays.coerceIn(0, 10000),
                    "badgesCount" to profile.badges.size.coerceIn(0, 50),
                    "classCode" to profile.classCode?.take(20)?.takeIf { it.isNotBlank() },
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    private suspend fun syncClassroomProgressInternal(profile: LearnerProfile, classCode: String, lastModuleTitle: String) {
        val code = sanitizeId(classCode.uppercase(Locale.US))
        try {
            val classSnap = db.collection("classrooms").document(code).get().await()
            val teacherId = classSnap.getString("teacherId") ?: return
            syncClassroomProgressWithTeacher(profile, code, teacherId, lastModuleTitle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "classrooms/$code")
        }
    }

    private suspend fun syncClassroomProgressWithTeacher(
        profile: LearnerProfile,
        classCode: String,
        teacherId: String,
        lastModuleTitle: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val progressId = sanitizeId("${uid}_${profile.id}")
        val path = "classrooms/$classCode/progress/$progressId"
        try {
            val docRef = db.collection("classrooms").document(classCode)
                .collection("progress").document(progressId)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "learnerName" to profile.name.take(40),
                        "avatarSpecies" to profile.avatarSpecies,
                        "avatarColor" to profile.avatarColor,
                        "points" to profile.points.coerceIn(0, 1_000_000),
                        "accuracyPercent" to profile.accuracyPercent.coerceIn(0, 100),
                        "quizzesCompleted" to profile.quizzesCompleted.coerceIn(0, 100000),
                        "streakDays" to profile.streakDays.coerceIn(0, 10000),
                        "lastModuleTitle" to lastModuleTitle.take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "teacherId" to teacherId,
                        "classCode" to classCode,
                        "learnerName" to profile.name.take(40),
                        "avatarSpecies" to profile.avatarSpecies,
                        "avatarColor" to profile.avatarColor,
                        "points" to profile.points.coerceIn(0, 1_000_000),
                        "accuracyPercent" to profile.accuracyPercent.coerceIn(0, 100),
                        "quizzesCompleted" to profile.quizzesCompleted.coerceIn(0, 100000),
                        "streakDays" to profile.streakDays.coerceIn(0, 10000),
                        "lastModuleTitle" to lastModuleTitle.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun learnerCreateMap(p: LearnerProfile): Map<String, Any> =
        mutableMapOf<String, Any?>(
            "userId" to p.userId,
            "name" to p.name.take(40),
            "gradeLevel" to p.gradeLevel.take(30),
            "role" to p.role,
            "avatarSpecies" to p.avatarSpecies,
            "avatarColor" to p.avatarColor,
            "avatarAccessory" to p.avatarAccessory,
            "avatarFrame" to p.avatarFrame,
            "points" to p.points.coerceIn(0, 1_000_000),
            "streakDays" to p.streakDays.coerceIn(0, 10000),
            "quizzesCompleted" to p.quizzesCompleted.coerceIn(0, 100000),
            "totalCorrect" to p.totalCorrect.coerceIn(0, 1_000_000),
            "totalQuestions" to p.totalQuestions.coerceIn(0, 1_000_000),
            "badges" to p.badges.take(30),
            "dailyMissionCount" to p.dailyMissionCount.coerceIn(0, 10),
            "praiseStickers" to p.praiseStickers.take(30),
            "classCode" to p.classCode?.take(20)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    private fun learnerUpdateMap(p: LearnerProfile): Map<String, Any> =
        mutableMapOf<String, Any?>(
            "name" to p.name.take(40),
            "gradeLevel" to p.gradeLevel.take(30),
            "role" to p.role,
            "avatarSpecies" to p.avatarSpecies,
            "avatarColor" to p.avatarColor,
            "avatarAccessory" to p.avatarAccessory,
            "avatarFrame" to p.avatarFrame,
            "points" to p.points.coerceIn(0, 1_000_000),
            "streakDays" to p.streakDays.coerceIn(0, 10000),
            "quizzesCompleted" to p.quizzesCompleted.coerceIn(0, 100000),
            "totalCorrect" to p.totalCorrect.coerceIn(0, 1_000_000),
            "totalQuestions" to p.totalQuestions.coerceIn(0, 1_000_000),
            "badges" to p.badges.take(30),
            "dailyMissionCount" to p.dailyMissionCount.coerceIn(0, 10),
            "praiseStickers" to p.praiseStickers.take(30),
            "classCode" to p.classCode?.take(20)?.takeIf { it.isNotBlank() },
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
