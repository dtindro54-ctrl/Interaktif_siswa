package com.example

import com.example.data.local.CharacterCustomizationConfig
import com.example.data.local.UserProfileProgressDao
import com.example.data.local.UserProfileProgressEntity
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.MembershipTier
import com.example.viewmodel.UserViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UserViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_loadsProfilesAndCharacterCustomizationsFromDao() = runTest {
        val fakeDao = FakeUserProfileProgressDao(
            listOf(
                UserProfileProgressEntity(
                    profileId = "profile_1",
                    accountUserId = "uid_test",
                    displayName = "Alya",
                    totalPoints = 450,
                    currentStreakDays = 2,
                    quizzesCompleted = 3,
                    totalCorrectAnswers = 16,
                    totalQuestionsAnswered = 20,
                    badgesEarned = listOf("math_master"),
                    characterCustomization = CharacterCustomizationConfig(
                        species = AvatarSpecies.CAT.name,
                        color = AvatarColorOption.TEAL.name,
                        accessory = AvatarAccessory.GRAD_CAP.name,
                        frame = AvatarFrame.GARDEN.name
                    )
                ),
                UserProfileProgressEntity(
                    profileId = "profile_2",
                    accountUserId = "uid_test",
                    displayName = "Bima",
                    totalPoints = 950,
                    badgesEarned = listOf("science_explorer", "perfect_score"),
                    characterCustomization = CharacterCustomizationConfig(
                        species = AvatarSpecies.ROBOT.name,
                        color = AvatarColorOption.INDIGO.name,
                        accessory = AvatarAccessory.CROWN.name,
                        frame = AvatarFrame.DIAMOND.name
                    )
                )
            )
        )

        val viewModel = UserViewModel(userProfileProgressDao = fakeDao, accountUserId = "uid_test")
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        val customizationJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.characterCustomization.collect {}
        }

        advanceUntilIdle()

        val initialState = viewModel.uiState.value
        assertFalse(initialState.isLoading)
        assertEquals(2, initialState.profiles.size)
        assertEquals("profile_1", initialState.activeProfile?.profileId)
        assertEquals(AvatarSpecies.CAT.name, initialState.characterCustomization.species)
        assertEquals(AvatarColorOption.TEAL.name, viewModel.characterCustomization.value.color)
        assertEquals(80, initialState.accuracyPercent)
        assertEquals(MembershipTier.PERAK, initialState.membershipTier)

        // Switching profile loads the second profile's character customization & badges
        viewModel.selectProfile("profile_2")
        advanceUntilIdle()

        val switchedState = viewModel.uiState.value
        assertEquals("profile_2", switchedState.activeProfile?.profileId)
        assertEquals(AvatarSpecies.ROBOT.name, switchedState.characterCustomization.species)
        assertEquals(AvatarAccessory.CROWN.name, switchedState.characterCustomization.accessory)
        assertEquals(listOf("science_explorer", "perfect_score"), switchedState.badgesEarned)
        assertEquals(MembershipTier.EMAS, switchedState.membershipTier)

        collectJob.cancel()
        customizationJob.cancel()
    }

    @Test
    fun updateCharacterCustomization_andUpdateProgress_persistViaDaoAndRefreshUiState() = runTest {
        val fakeDao = FakeUserProfileProgressDao(
            listOf(
                UserProfileProgressEntity(
                    profileId = "profile_main",
                    accountUserId = "uid_test",
                    displayName = "Nadia",
                    totalPoints = 700,
                    currentStreakDays = 2,
                    quizzesCompleted = 3,
                    totalCorrectAnswers = 15,
                    totalQuestionsAnswered = 18,
                    badgesEarned = listOf("math_master"),
                    characterCustomization = CharacterCustomizationConfig(
                        species = AvatarSpecies.STAR.name,
                        color = AvatarColorOption.ORANGE.name,
                        accessory = AvatarAccessory.GOGGLES.name,
                        frame = AvatarFrame.SKY.name
                    )
                )
            )
        )

        val viewModel = UserViewModel(userProfileProgressDao = fakeDao, accountUserId = "uid_test")
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        // Update character customization
        viewModel.updateCharacterCustomization(
            species = AvatarSpecies.OWL,
            color = AvatarColorOption.ROSE,
            accessory = AvatarAccessory.ANTENNA,
            frame = AvatarFrame.GALAXY
        )
        advanceUntilIdle()

        val afterCustomization = viewModel.uiState.value
        assertEquals(
            CharacterCustomizationConfig(
                species = AvatarSpecies.OWL.name,
                color = AvatarColorOption.ROSE.name,
                accessory = AvatarAccessory.ANTENNA.name,
                frame = AvatarFrame.GALAXY.name
            ),
            afterCustomization.characterCustomization
        )
        val storedAfterCustomization = fakeDao.getProfileById("profile_main")
        assertNotNull(storedAfterCustomization)
        assertEquals(AvatarSpecies.OWL.name, storedAfterCustomization?.characterCustomization?.species)

        // Update game progress (points cross EMAS threshold of 800, 4th quiz increments streak to 3 -> unlocks streak_3)
        viewModel.updateProgress(
            pointsEarned = 150,
            correctAnswers = 6,
            totalQuestions = 6,
            newBadges = listOf("perfect_score")
        )
        advanceUntilIdle()

        val afterProgress = viewModel.uiState.value
        assertEquals(850, afterProgress.totalPoints)
        assertEquals(4, afterProgress.quizzesCompleted)
        assertEquals(3, afterProgress.currentStreakDays)
        assertEquals(87, afterProgress.accuracyPercent) // 21 / 24 = 87%
        assertEquals(MembershipTier.EMAS, afterProgress.membershipTier)
        assertTrue(afterProgress.badgesEarned.contains("math_master"))
        assertTrue(afterProgress.badgesEarned.contains("perfect_score"))
        assertTrue(afterProgress.badgesEarned.contains("streak_3"))

        // Awarding an extra badge persists without duplicates
        viewModel.awardBadge("community_friend")
        viewModel.awardBadge("community_friend")
        advanceUntilIdle()

        assertEquals(4, viewModel.uiState.value.badgesEarned.size)
        assertTrue(viewModel.uiState.value.badgesEarned.contains("community_friend"))

        collectJob.cancel()
    }
}

private class FakeUserProfileProgressDao(
    initial: List<UserProfileProgressEntity> = emptyList()
) : UserProfileProgressDao {

    private val store = MutableStateFlow(initial.associateBy { it.profileId })

    override fun observeProfilesForAccount(accountUserId: String): Flow<List<UserProfileProgressEntity>> =
        store.map { map ->
            map.values
                .filter { it.accountUserId == accountUserId }
                .sortedBy { it.displayName }
        }

    override fun observeProfileById(profileId: String): Flow<UserProfileProgressEntity?> =
        store.map { it[profileId] }

    override fun observeTopProfilesByPoints(limit: Int): Flow<List<UserProfileProgressEntity>> =
        store.map { map -> map.values.sortedByDescending { it.totalPoints }.take(limit) }

    override suspend fun getProfileById(profileId: String): UserProfileProgressEntity? =
        store.value[profileId]

    override suspend fun getUnsyncedProfiles(accountUserId: String): List<UserProfileProgressEntity> =
        store.value.values.filter { it.accountUserId == accountUserId && !it.isSynced }

    override suspend fun upsertProfile(profile: UserProfileProgressEntity) {
        store.update { it + (profile.profileId to profile) }
    }

    override suspend fun upsertProfiles(profiles: List<UserProfileProgressEntity>) {
        store.update { current -> current + profiles.associateBy { it.profileId } }
    }

    override suspend fun updateGameProgress(
        profileId: String,
        totalPoints: Int,
        currentStreakDays: Int,
        quizzesCompleted: Int,
        totalCorrectAnswers: Int,
        totalQuestionsAnswered: Int,
        dailyMissionCount: Int,
        membershipTier: String,
        badgesEarned: List<String>,
        lastPlayedAtMillis: Long,
        updatedAtMillis: Long,
        isSynced: Boolean
    ) {
        store.update { current ->
            val existing = current[profileId] ?: return@update current
            current + (
                profileId to existing.copy(
                    totalPoints = totalPoints,
                    currentStreakDays = currentStreakDays,
                    quizzesCompleted = quizzesCompleted,
                    totalCorrectAnswers = totalCorrectAnswers,
                    totalQuestionsAnswered = totalQuestionsAnswered,
                    dailyMissionCount = dailyMissionCount,
                    membershipTier = membershipTier,
                    badgesEarned = badgesEarned,
                    lastPlayedAtMillis = lastPlayedAtMillis,
                    updatedAtMillis = updatedAtMillis,
                    isSynced = isSynced
                )
            )
        }
    }

    override suspend fun updateCharacterCustomization(
        profileId: String,
        species: String,
        color: String,
        accessory: String,
        frame: String,
        updatedAtMillis: Long,
        isSynced: Boolean
    ) {
        store.update { current ->
            val existing = current[profileId] ?: return@update current
            current + (
                profileId to existing.copy(
                    characterCustomization = CharacterCustomizationConfig(
                        species = species,
                        color = color,
                        accessory = accessory,
                        frame = frame
                    ),
                    updatedAtMillis = updatedAtMillis,
                    isSynced = isSynced
                )
            )
        }
    }

    override suspend fun updateBadgesEarned(
        profileId: String,
        badgesEarned: List<String>,
        updatedAtMillis: Long,
        isSynced: Boolean
    ) {
        store.update { current ->
            val existing = current[profileId] ?: return@update current
            current + (
                profileId to existing.copy(
                    badgesEarned = badgesEarned,
                    updatedAtMillis = updatedAtMillis,
                    isSynced = isSynced
                )
            )
        }
    }

    override suspend fun markProfileSynced(profileId: String) {
        store.update { current ->
            val existing = current[profileId] ?: return@update current
            current + (profileId to existing.copy(isSynced = true))
        }
    }

    override suspend fun deleteProfileById(profileId: String) {
        store.update { it - profileId }
    }
}
