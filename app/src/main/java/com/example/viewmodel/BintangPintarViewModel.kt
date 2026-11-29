package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.BintangPintarRepository
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.ClassProgress
import com.example.model.Classroom
import com.example.model.CommunityPost
import com.example.model.CurriculumCatalog
import com.example.model.LeaderboardEntry
import com.example.model.LearnerProfile
import com.example.model.LearningModule
import com.example.model.LiveParticipant
import com.example.model.LiveRoom
import com.example.model.LiveRoomStatus
import com.example.model.MembershipTier
import com.example.model.ProfileRole
import com.example.model.QuizAttempt
import com.example.model.UiState
import com.example.model.UserAccount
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

data class QuizResultSummary(
    val module: LearningModule,
    val scoreEarned: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val newlyUnlockedBadges: List<String>,
    val savedOffline: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class BintangPintarViewModel(
    private val repository: BintangPintarRepository,
    val currentUserId: String,
    userDisplayName: String
) : ViewModel() {

    private val _offlineMode = MutableStateFlow(false)
    val offlineMode: StateFlow<Boolean> = _offlineMode.asStateFlow()

    private val _selectedLearnerId = MutableStateFlow<String?>(null)
    private val _selectedTeacherClassCode = MutableStateFlow<String?>(null)
    val selectedTeacherClassCode: StateFlow<String?> = _selectedTeacherClassCode.asStateFlow()

    private val _activeLiveRoomCode = MutableStateFlow<String?>(null)
    val activeLiveRoomCode: StateFlow<String?> = _activeLiveRoomCode.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _lastQuizResult = MutableStateFlow<QuizResultSummary?>(null)
    val lastQuizResult: StateFlow<QuizResultSummary?> = _lastQuizResult.asStateFlow()

    // Account preferences synced via Firestore
    val userAccount: StateFlow<UserAccount?> = repository.observeUserAccount(currentUserId)
        .catch { error ->
            unwrapOrThrowCancellation(error, "userAccount")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Family multi-user learner profiles (Cloud merged with Room offline cache)
    private val cloudLearners: StateFlow<List<LearnerProfile>> = repository.observeCloudLearners(currentUserId)
        .catch { error ->
            unwrapOrThrowCancellation(error, "cloudLearners")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val localLearners: StateFlow<List<LearnerProfile>> = repository.observeLocalLearners(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val learners: StateFlow<List<LearnerProfile>> = combine(localLearners, cloudLearners, _offlineMode) { local, cloud, offline ->
        if (offline || cloud.isEmpty()) local.ifEmpty { cloud } else cloud
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeLearner: StateFlow<LearnerProfile?> = combine(learners, _selectedLearnerId, userAccount) { list, manualId, account ->
        val targetId = manualId ?: account?.activeLearnerId
        list.firstOrNull { it.id == targetId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Quiz attempts history (Room + Cloud merged for offline reliability & parent monthly reports)
    private val cloudAttempts: StateFlow<List<QuizAttempt>> = repository.observeCloudAttempts(currentUserId)
        .catch { error ->
            unwrapOrThrowCancellation(error, "cloudAttempts")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val localAttempts: StateFlow<List<QuizAttempt>> = repository.observeLocalAttempts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quizAttempts: StateFlow<List<QuizAttempt>> = combine(localAttempts, cloudAttempts) { local, cloud ->
        val merged = linkedMapOf<String, QuizAttempt>()
        cloud.forEach { merged[it.id] = it }
        local.forEach { if (!merged.containsKey(it.id)) merged[it.id] = it }
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Public Leaderboard
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId)
            .toUiStateFlow("leaderboard")

    // Community Discussion Posts
    val communityState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts(currentUserId)
            .toUiStateFlow("community")

    // Classrooms (School Mode)
    val classroomsState: StateFlow<UiState<List<Classroom>>> =
        repository.observeClassrooms(currentUserId)
            .toUiStateFlow("classrooms")

    // Real-Time Student Progress for Teacher's selected classroom
    val teacherClassProgress: StateFlow<UiState<List<ClassProgress>>> =
        _selectedTeacherClassCode.flatMapLatest { code ->
            if (code.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeClassroomProgressForTeacher(code, currentUserId)
                    .map<List<ClassProgress>, UiState<List<ClassProgress>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapOrThrowCancellation(error, "teacherProgress")
                        emit(UiState.Error(root.message ?: "Gagal memuat progres kelas"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    // Live Game Interactive Rooms
    val liveRoomsState: StateFlow<UiState<List<LiveRoom>>> =
        repository.observeLiveRooms(currentUserId)
            .toUiStateFlow("liveRooms")

    val currentLiveRoom: StateFlow<LiveRoom?> =
        _activeLiveRoomCode.flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(null)
            else repository.observeLiveRoom(code, currentUserId).catch { err ->
                unwrapOrThrowCancellation(err, "currentLiveRoom")
                emit(null)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val currentLiveParticipants: StateFlow<List<LiveParticipant>> =
        _activeLiveRoomCode.flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(emptyList())
            else repository.observeLiveParticipants(code, currentUserId).catch { err ->
                unwrapOrThrowCancellation(err, "liveParticipants")
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureAccountAndDefaultLearner(userDisplayName, _offlineMode.value)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearQuizResult() {
        _lastQuizResult.value = null
    }

    fun toggleOfflineMode(enabled: Boolean) {
        _offlineMode.value = enabled
        if (!enabled) {
            syncOfflineNow()
        } else {
            _statusMessage.value = "Mode Offline aktif! Kuis tetap bisa dimainkan tanpa internet."
        }
    }

    fun syncOfflineNow() {
        viewModelScope.launch {
            val result = repository.syncPendingOfflineData()
            result.onSuccess { count ->
                _statusMessage.value = if (count > 0) {
                    "Sinkronisasi selesai! $count data offline tersimpan aman di cloud."
                } else {
                    "Semua progres sudah tersinkronisasi di cloud."
                }
            }.onFailure {
                _statusMessage.value = "Sinkronisasi tertunda (periksa koneksi internet)."
            }
        }
    }

    fun selectLearner(learnerId: String) {
        _selectedLearnerId.value = learnerId
        if (!_offlineMode.value) {
            viewModelScope.launch {
                repository.updateAccountPreferences(activeLearnerId = learnerId)
            }
        }
    }

    fun addFamilyMember(
        name: String,
        gradeLevel: String,
        role: ProfileRole,
        species: AvatarSpecies,
        color: AvatarColorOption
    ) {
        viewModelScope.launch {
            repository.addFamilyLearner(name, gradeLevel, role, species, color, _offlineMode.value)
                .onSuccess { created ->
                    _selectedLearnerId.value = created.id
                    _statusMessage.value = "Profil ${created.name} berhasil ditambahkan!"
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Gagal menambah profil anggota keluarga."
                }
        }
    }

    fun saveAvatarCustomization(
        species: AvatarSpecies,
        color: AvatarColorOption,
        accessory: AvatarAccessory,
        frame: AvatarFrame
    ) {
        val current = activeLearner.value ?: return
        val updated = current.copy(
            avatarSpecies = species.name,
            avatarColor = color.name,
            avatarAccessory = accessory.name,
            avatarFrame = frame.name
        )
        viewModelScope.launch {
            repository.updateLearnerProfile(updated, _offlineMode.value)
                .onSuccess {
                    _statusMessage.value = "Karakter ${updated.name} berhasil diperbarui!"
                }
                .onFailure {
                    _statusMessage.value = "Karakter disimpan secara lokal (offline)."
                }
        }
    }

    fun completeQuiz(
        module: LearningModule,
        correctCount: Int,
        totalQuestions: Int,
        comboBonus: Int,
        durationSeconds: Int
    ) {
        val current = activeLearner.value ?: LearnerProfile(
            id = "learner_utama",
            userId = currentUserId,
            name = "Bintang Cilik",
            gradeLevel = "Kelas 4 SD"
        )
        val tierBonusMultiplier = if (current.membershipTier == MembershipTier.EMAS || current.membershipTier == MembershipTier.BERLIAN) 1.2 else 1.0
        val baseScore = (correctCount * 20) + comboBonus
        val finalScore = (baseScore * tierBonusMultiplier).toInt().coerceAtLeast(10)

        val earnedBadges = buildList {
            if (!current.badges.contains(module.badgeId)) add(module.badgeId)
            if (correctCount == totalQuestions && !current.badges.contains("perfect_score")) add("perfect_score")
            val nextQuizzes = current.quizzesCompleted + 1
            val projectedStreak = if (nextQuizzes % 2 == 0) current.streakDays + 1 else current.streakDays.coerceAtLeast(1)
            if (projectedStreak >= 3 && !current.badges.contains("streak_3")) add("streak_3")
        }

        viewModelScope.launch {
            repository.recordQuizCompletion(
                learner = current,
                moduleId = module.id,
                moduleTitle = module.title,
                scoreEarned = finalScore,
                correctCount = correctCount,
                totalQuestions = totalQuestions,
                durationSeconds = durationSeconds,
                newBadges = earnedBadges,
                offlineMode = _offlineMode.value
            )
            _lastQuizResult.value = QuizResultSummary(
                module = module,
                scoreEarned = finalScore,
                correctCount = correctCount,
                totalQuestions = totalQuestions,
                newlyUnlockedBadges = earnedBadges,
                savedOffline = _offlineMode.value
            )
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateAccountPreferences(
                reminderEnabled = enabled,
                reminderHour = hour,
                reminderMinute = minute
            )
            _statusMessage.value = if (enabled) {
                "Pengingat harian diatur pukul %02d:%02d!".format(hour, minute)
            } else {
                "Pengingat harian dinonaktifkan."
            }
        }
    }

    fun updateWeeklyGoal(goalStars: Int) {
        viewModelScope.launch {
            repository.updateAccountPreferences(weeklyGoalStars = goalStars)
            _statusMessage.value = "Target mingguan diperbarui menjadi $goalStars Bintang!"
        }
    }

    fun sendPraiseSticker(sticker: String) {
        val current = activeLearner.value ?: return
        val updatedStickers = (listOf(sticker) + current.praiseStickers).distinct().take(20)
        viewModelScope.launch {
            repository.updateLearnerProfile(current.copy(praiseStickers = updatedStickers), _offlineMode.value)
            _statusMessage.value = "Stiker \"$sticker\" dikirim untuk ${current.name}!"
        }
    }

    // --- COMMUNITY ---

    fun publishCommunityPost(category: String, title: String, body: String) {
        val current = activeLearner.value ?: return
        viewModelScope.launch {
            repository.createCommunityPost(current, category, title, body)
                .onSuccess {
                    if (!current.badges.contains("community_friend")) {
                        val updated = current.copy(badges = (current.badges + "community_friend").distinct())
                        repository.updateLearnerProfile(updated, _offlineMode.value)
                    }
                    _statusMessage.value = "Diskusi berhasil dibagikan ke komunitas!"
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Gagal mengirim diskusi."
                }
        }
    }

    fun likeCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.appreciateCommunityPost(postId)
                .onFailure { _statusMessage.value = "Gagal mengirim apresiasi." }
        }
    }

    fun removeCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess { _statusMessage.value = "Diskusi dihapus." }
                .onFailure { _statusMessage.value = "Gagal menghapus diskusi." }
        }
    }

    // --- SCHOOL CLASSROOMS ---

    fun createSchoolClassroom(className: String, schoolName: String, code: String) {
        val current = activeLearner.value
        val teacherName = current?.name ?: "Guru Bintang"
        viewModelScope.launch {
            repository.createClassroom(teacherName, className, schoolName, code)
                .onSuccess { classroom ->
                    _selectedTeacherClassCode.value = classroom.classCode
                    _statusMessage.value = "Kelas ${classroom.className} (Kode: ${classroom.classCode}) siap digunakan!"
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Gagal membuat kelas sekolah."
                }
        }
    }

    fun selectTeacherClassroom(classCode: String) {
        _selectedTeacherClassCode.value = classCode
    }

    fun joinSchoolClassroom(code: String) {
        val current = activeLearner.value ?: return
        viewModelScope.launch {
            repository.joinClassroom(current, code)
                .onSuccess {
                    _statusMessage.value = "Berhasil bergabung ke kelas ${it.classCode}!"
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Gagal bergabung ke kelas."
                }
        }
    }

    // --- LIVE INTERACTIVE GAME ---

    fun createLiveGameRoom(moduleId: String) {
        val current = activeLearner.value ?: return
        val module = CurriculumCatalog.findModule(moduleId)
        viewModelScope.launch {
            repository.createLiveRoom(current, module.id, module.title)
                .onSuccess { room ->
                    _activeLiveRoomCode.value = room.roomCode
                    awardLiveBadgeIfNeeded(current)
                    _statusMessage.value = "Ruang Live ${room.roomCode} dibuat! Bagikan kode ke teman atau kelas."
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Gagal membuat ruang Live."
                }
        }
    }

    fun joinLiveGameRoom(roomCode: String) {
        val current = activeLearner.value ?: return
        viewModelScope.launch {
            repository.joinLiveRoom(roomCode, current)
                .onSuccess { code ->
                    _activeLiveRoomCode.value = code
                    awardLiveBadgeIfNeeded(current)
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Gagal bergabung ke ruang Live."
                }
        }
    }

    fun leaveLiveGameRoom() {
        _activeLiveRoomCode.value = null
    }

    fun advanceLiveRoom(status: LiveRoomStatus, questionIndex: Int) {
        val code = _activeLiveRoomCode.value ?: return
        viewModelScope.launch {
            repository.updateLiveRoomState(code, status, questionIndex)
                .onFailure { _statusMessage.value = "Gagal memperbarui status ruang Live." }
        }
    }

    fun submitLiveRoomAnswer(isCorrect: Boolean) {
        val code = _activeLiveRoomCode.value ?: return
        val current = activeLearner.value ?: return
        val points = if (isCorrect) 100 else 10
        viewModelScope.launch {
            repository.submitLiveAnswer(code, current, points)
        }
    }

    private fun awardLiveBadgeIfNeeded(learner: LearnerProfile) {
        if (!learner.badges.contains("live_champ")) {
            viewModelScope.launch {
                repository.updateLearnerProfile(
                    learner.copy(badges = (learner.badges + "live_champ").distinct()),
                    _offlineMode.value
                )
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapOrThrowCancellation(error, tag)
                emit(UiState.Error(root.message ?: "Gagal memuat data $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun unwrapOrThrowCancellation(error: Throwable, tag: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("BintangPintarVM", "Stream error [$tag]", rootError)
        return rootError
    }
}
