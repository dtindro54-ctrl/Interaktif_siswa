package com.example.data.local

import kotlinx.coroutines.flow.Flow

class UserProfileLocalRepository(
    private val userProfileProgressDao: UserProfileProgressDao
) {
    fun observeProfilesForAccount(accountUserId: String): Flow<List<UserProfileProgressEntity>> =
        userProfileProgressDao.observeProfilesForAccount(accountUserId)

    fun observeProfileById(profileId: String): Flow<UserProfileProgressEntity?> =
        userProfileProgressDao.observeProfileById(profileId)

    fun observeTopProfilesByPoints(limit: Int = 20): Flow<List<UserProfileProgressEntity>> =
        userProfileProgressDao.observeTopProfilesByPoints(limit)

    suspend fun getProfileById(profileId: String): UserProfileProgressEntity? =
        userProfileProgressDao.getProfileById(profileId)

    suspend fun upsertProfile(profile: UserProfileProgressEntity) {
        userProfileProgressDao.upsertProfile(profile)
    }

    suspend fun updateCharacterCustomization(
        profileId: String,
        config: CharacterCustomizationConfig,
        isSynced: Boolean = false
    ) {
        userProfileProgressDao.updateCharacterCustomization(
            profileId = profileId,
            species = config.species,
            color = config.color,
            accessory = config.accessory,
            frame = config.frame,
            updatedAtMillis = System.currentTimeMillis(),
            isSynced = isSynced
        )
    }

    suspend fun updateGameProgress(
        profileId: String,
        totalPoints: Int,
        currentStreakDays: Int,
        quizzesCompleted: Int,
        totalCorrectAnswers: Int,
        totalQuestionsAnswered: Int,
        dailyMissionCount: Int,
        membershipTier: String,
        badgesEarned: List<String>,
        isSynced: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        userProfileProgressDao.updateGameProgress(
            profileId = profileId,
            totalPoints = totalPoints,
            currentStreakDays = currentStreakDays,
            quizzesCompleted = quizzesCompleted,
            totalCorrectAnswers = totalCorrectAnswers,
            totalQuestionsAnswered = totalQuestionsAnswered,
            dailyMissionCount = dailyMissionCount,
            membershipTier = membershipTier,
            badgesEarned = badgesEarned,
            lastPlayedAtMillis = now,
            updatedAtMillis = now,
            isSynced = isSynced
        )
    }

    suspend fun updateBadgesEarned(
        profileId: String,
        badgesEarned: List<String>,
        isSynced: Boolean = false
    ) {
        userProfileProgressDao.updateBadgesEarned(
            profileId = profileId,
            badgesEarned = badgesEarned,
            updatedAtMillis = System.currentTimeMillis(),
            isSynced = isSynced
        )
    }

    suspend fun deleteProfileById(profileId: String) {
        userProfileProgressDao.deleteProfileById(profileId)
    }
}
