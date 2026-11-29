package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.CharacterCustomizationConfig
import com.example.data.local.UserProfileLocalRepository
import com.example.data.local.UserProfileProgressDao
import com.example.data.local.UserProfileProgressEntity
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.MembershipTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UserProfileUiState(
    val isLoading: Boolean = true,
    val profiles: List<UserProfileProgressEntity> = emptyList(),
    val activeProfile: UserProfileProgressEntity? = null,
    val characterCustomization: CharacterCustomizationConfig = CharacterCustomizationConfig(),
    val badgesEarned: List<String> = emptyList(),
    val totalPoints: Int = 0,
    val currentStreakDays: Int = 1,
    val quizzesCompleted: Int = 0,
    val accuracyPercent: Int = 0,
    val membershipTier: MembershipTier = MembershipTier.PERUNGGU,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class UserViewModel(
    private val repository: UserProfileLocalRepository,
    private val accountUserId: String
) : ViewModel() {

    constructor(
        userProfileProgressDao: UserProfileProgressDao,
        accountUserId: String
    ) : this(
        repository = UserProfileLocalRepository(userProfileProgressDao),
        accountUserId = accountUserId
    )

    private val _selectedProfileId = MutableStateFlow<String?>(null)
    private val _loadedCustomizationOverride = MutableStateFlow<CharacterCustomizationConfig?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val profilesFlow = repository.observeProfilesForAccount(accountUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            _errorMessage.value = error.message ?: "Gagal memuat profil dari database lokal."
            emit(emptyList())
        }

    val uiState: StateFlow<UserProfileUiState> = combine(
        profilesFlow,
        _selectedProfileId,
        _loadedCustomizationOverride,
        _statusMessage,
        _errorMessage
    ) { profiles, selectedId, customizationOverride, statusMsg, errorMsg ->
        val active = profiles.firstOrNull { it.profileId == selectedId } ?: profiles.firstOrNull()
        val resolvedCustomization = customizationOverride
            ?: active?.characterCustomization
            ?: CharacterCustomizationConfig()
        val totalQuestions = active?.totalQuestionsAnswered ?: 0
        val accuracy = if (totalQuestions == 0) {
            0
        } else {
            ((active?.totalCorrectAnswers ?: 0) * 100) / totalQuestions
        }
        val points = active?.totalPoints ?: 0

        UserProfileUiState(
            isLoading = false,
            profiles = profiles,
            activeProfile = active,
            characterCustomization = resolvedCustomization,
            badgesEarned = active?.badgesEarned ?: emptyList(),
            totalPoints = points,
            currentStreakDays = active?.currentStreakDays ?: 1,
            quizzesCompleted = active?.quizzesCompleted ?: 0,
            accuracyPercent = accuracy,
            membershipTier = MembershipTier.fromPoints(points),
            statusMessage = statusMsg,
            errorMessage = errorMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UserProfileUiState(isLoading = true)
    )

    val characterCustomization: StateFlow<CharacterCustomizationConfig> = uiState
        .map { it.characterCustomization }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CharacterCustomizationConfig()
        )

    val topProfiles: StateFlow<List<UserProfileProgressEntity>> = repository
        .observeTopProfilesByPoints(limit = 20)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun selectProfile(profileId: String) {
        if (_selectedProfileId.value != profileId) {
            _selectedProfileId.value = profileId
            _loadedCustomizationOverride.value = null
        }
    }

    fun loadCharacterCustomization(profileId: String) {
        _selectedProfileId.value = profileId
        viewModelScope.launch {
            try {
                val entity = repository.getProfileById(profileId)
                if (entity != null) {
                    _loadedCustomizationOverride.value = entity.characterCustomization
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Profil tidak ditemukan di penyimpanan lokal."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal memuat kustomisasi karakter."
            }
        }
    }

    fun saveProfile(profile: UserProfileProgressEntity) {
        viewModelScope.launch {
            try {
                repository.upsertProfile(profile)
                _selectedProfileId.value = profile.profileId
                _loadedCustomizationOverride.value = null
                _statusMessage.value = "Profil ${profile.displayName} berhasil disimpan."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal menyimpan profil pengguna."
            }
        }
    }

    fun updateCharacterCustomization(
        species: AvatarSpecies,
        color: AvatarColorOption,
        accessory: AvatarAccessory,
        frame: AvatarFrame
    ) {
        updateCharacterCustomization(
            CharacterCustomizationConfig(
                species = species.name,
                color = color.name,
                accessory = accessory.name,
                frame = frame.name
            )
        )
    }

    fun updateCharacterCustomization(config: CharacterCustomizationConfig) {
        val targetId = _selectedProfileId.value ?: uiState.value.activeProfile?.profileId ?: return
        viewModelScope.launch {
            try {
                repository.updateCharacterCustomization(
                    profileId = targetId,
                    config = config,
                    isSynced = false
                )
                _loadedCustomizationOverride.value = null
                _statusMessage.value = "Kustomisasi karakter berhasil disimpan!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal memperbarui kustomisasi karakter."
            }
        }
    }

    fun updateProgress(
        pointsEarned: Int,
        correctAnswers: Int,
        totalQuestions: Int,
        newBadges: List<String> = emptyList(),
        incrementDailyMission: Boolean = true
    ) {
        val targetId = _selectedProfileId.value ?: uiState.value.activeProfile?.profileId ?: return
        viewModelScope.launch {
            try {
                val current = repository.getProfileById(targetId)
                    ?: uiState.value.activeProfile
                    ?: return@launch

                val safePointsEarned = pointsEarned.coerceAtLeast(0)
                val safeCorrect = correctAnswers.coerceIn(0, totalQuestions.coerceAtLeast(0))
                val safeTotal = totalQuestions.coerceAtLeast(0)

                val nextPoints = (current.totalPoints + safePointsEarned).coerceAtMost(1_000_000)
                val nextQuizzes = current.quizzesCompleted + 1
                val nextStreak = if (nextQuizzes % 2 == 0) {
                    (current.currentStreakDays + 1).coerceAtMost(10_000)
                } else {
                    current.currentStreakDays.coerceAtLeast(1)
                }
                val streakBadge = if (nextStreak >= 3 && !current.badgesEarned.contains("streak_3")) {
                    listOf("streak_3")
                } else {
                    emptyList()
                }
                val mergedBadges = (current.badgesEarned + newBadges + streakBadge)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(30)
                val nextMissionCount = if (incrementDailyMission) {
                    (current.dailyMissionCount + 1).coerceAtMost(10)
                } else {
                    current.dailyMissionCount
                }
                val nextTier = MembershipTier.fromPoints(nextPoints).code

                repository.updateGameProgress(
                    profileId = current.profileId,
                    totalPoints = nextPoints,
                    currentStreakDays = nextStreak,
                    quizzesCompleted = nextQuizzes,
                    totalCorrectAnswers = current.totalCorrectAnswers + safeCorrect,
                    totalQuestionsAnswered = current.totalQuestionsAnswered + safeTotal,
                    dailyMissionCount = nextMissionCount,
                    membershipTier = nextTier,
                    badgesEarned = mergedBadges,
                    isSynced = false
                )
                _statusMessage.value = "Progres berhasil diperbarui (+$safePointsEarned XP)!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal memperbarui progres belajar."
            }
        }
    }

    fun awardBadge(badgeId: String) {
        val cleanBadge = badgeId.trim()
        if (cleanBadge.isEmpty()) return
        val targetId = _selectedProfileId.value ?: uiState.value.activeProfile?.profileId ?: return

        viewModelScope.launch {
            try {
                val current = repository.getProfileById(targetId)
                    ?: uiState.value.activeProfile
                    ?: return@launch
                if (current.badgesEarned.contains(cleanBadge)) return@launch

                val updatedBadges = (current.badgesEarned + cleanBadge).distinct().take(30)
                repository.updateBadgesEarned(
                    profileId = current.profileId,
                    badgesEarned = updatedBadges,
                    isSynced = false
                )
                _statusMessage.value = "Lencana baru terbuka!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal menyimpan lencana baru."
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            try {
                repository.deleteProfileById(profileId)
                if (_selectedProfileId.value == profileId) {
                    _selectedProfileId.value = null
                    _loadedCustomizationOverride.value = null
                }
                _statusMessage.value = "Profil lokal berhasil dihapus."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal menghapus profil."
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    companion object {
        fun provideFactory(
            userProfileProgressDao: UserProfileProgressDao,
            accountUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                UserViewModel(
                    userProfileProgressDao = userProfileProgressDao,
                    accountUserId = accountUserId
                )
            }
        }
    }
}
