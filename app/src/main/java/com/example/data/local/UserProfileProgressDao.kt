package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileProgressDao {

    @Query("SELECT * FROM user_profile_progress WHERE account_user_id = :accountUserId ORDER BY display_name ASC")
    fun observeProfilesForAccount(accountUserId: String): Flow<List<UserProfileProgressEntity>>

    @Query("SELECT * FROM user_profile_progress WHERE profile_id = :profileId LIMIT 1")
    fun observeProfileById(profileId: String): Flow<UserProfileProgressEntity?>

    @Query("SELECT * FROM user_profile_progress ORDER BY total_points DESC LIMIT :limit")
    fun observeTopProfilesByPoints(limit: Int = 20): Flow<List<UserProfileProgressEntity>>

    @Query("SELECT * FROM user_profile_progress WHERE profile_id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): UserProfileProgressEntity?

    @Query("SELECT * FROM user_profile_progress WHERE account_user_id = :accountUserId AND is_synced = 0")
    suspend fun getUnsyncedProfiles(accountUserId: String): List<UserProfileProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfiles(profiles: List<UserProfileProgressEntity>)

    @Query(
        """
        UPDATE user_profile_progress
        SET total_points = :totalPoints,
            current_streak_days = :currentStreakDays,
            quizzes_completed = :quizzesCompleted,
            total_correct_answers = :totalCorrectAnswers,
            total_questions_answered = :totalQuestionsAnswered,
            daily_mission_count = :dailyMissionCount,
            membership_tier = :membershipTier,
            badges_earned = :badgesEarned,
            last_played_at_millis = :lastPlayedAtMillis,
            updated_at_millis = :updatedAtMillis,
            is_synced = :isSynced
        WHERE profile_id = :profileId
        """
    )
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
        lastPlayedAtMillis: Long = System.currentTimeMillis(),
        updatedAtMillis: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query(
        """
        UPDATE user_profile_progress
        SET avatar_species = :species,
            avatar_color = :color,
            avatar_accessory = :accessory,
            avatar_frame = :frame,
            updated_at_millis = :updatedAtMillis,
            is_synced = :isSynced
        WHERE profile_id = :profileId
        """
    )
    suspend fun updateCharacterCustomization(
        profileId: String,
        species: String,
        color: String,
        accessory: String,
        frame: String,
        updatedAtMillis: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query(
        """
        UPDATE user_profile_progress
        SET badges_earned = :badgesEarned,
            updated_at_millis = :updatedAtMillis,
            is_synced = :isSynced
        WHERE profile_id = :profileId
        """
    )
    suspend fun updateBadgesEarned(
        profileId: String,
        badgesEarned: List<String>,
        updatedAtMillis: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query("UPDATE user_profile_progress SET is_synced = 1 WHERE profile_id = :profileId")
    suspend fun markProfileSynced(profileId: String)

    @Query("DELETE FROM user_profile_progress WHERE profile_id = :profileId")
    suspend fun deleteProfileById(profileId: String)
}
