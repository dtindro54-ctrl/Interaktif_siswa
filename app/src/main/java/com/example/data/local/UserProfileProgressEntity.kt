package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.LearnerProfile
import com.example.model.MembershipTier
import com.example.model.ProfileRole

data class CharacterCustomizationConfig(
    @ColumnInfo(name = "species") val species: String = AvatarSpecies.STAR.name,
    @ColumnInfo(name = "color") val color: String = AvatarColorOption.ORANGE.name,
    @ColumnInfo(name = "accessory") val accessory: String = AvatarAccessory.GOGGLES.name,
    @ColumnInfo(name = "frame") val frame: String = AvatarFrame.SKY.name
)

@Entity(tableName = "user_profile_progress")
data class UserProfileProgressEntity(
    @PrimaryKey
    @ColumnInfo(name = "profile_id")
    val profileId: String,

    @ColumnInfo(name = "account_user_id")
    val accountUserId: String,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "grade_level")
    val gradeLevel: String = "Kelas 3 SD",

    @ColumnInfo(name = "role")
    val role: String = ProfileRole.STUDENT.name,

    @ColumnInfo(name = "class_code")
    val classCode: String? = null,

    // Game Progress
    @ColumnInfo(name = "total_points")
    val totalPoints: Int = 0,

    @ColumnInfo(name = "current_streak_days")
    val currentStreakDays: Int = 1,

    @ColumnInfo(name = "quizzes_completed")
    val quizzesCompleted: Int = 0,

    @ColumnInfo(name = "total_correct_answers")
    val totalCorrectAnswers: Int = 0,

    @ColumnInfo(name = "total_questions_answered")
    val totalQuestionsAnswered: Int = 0,

    @ColumnInfo(name = "daily_mission_count")
    val dailyMissionCount: Int = 0,

    @ColumnInfo(name = "membership_tier")
    val membershipTier: String = MembershipTier.PERUNGGU.code,

    // Badges Earned & Praise Stickers
    @ColumnInfo(name = "badges_earned")
    val badgesEarned: List<String> = emptyList(),

    @ColumnInfo(name = "praise_stickers")
    val praiseStickers: List<String> = emptyList(),

    // Current Character Customization Settings
    @Embedded(prefix = "avatar_")
    val characterCustomization: CharacterCustomizationConfig = CharacterCustomizationConfig(),

    // Local Offline Sync Metadata
    @ColumnInfo(name = "last_played_at_millis")
    val lastPlayedAtMillis: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false
) {
    fun toDomain(): LearnerProfile = LearnerProfile(
        id = profileId,
        userId = accountUserId,
        name = displayName,
        gradeLevel = gradeLevel,
        role = role,
        avatarSpecies = characterCustomization.species,
        avatarColor = characterCustomization.color,
        avatarAccessory = characterCustomization.accessory,
        avatarFrame = characterCustomization.frame,
        points = totalPoints,
        streakDays = currentStreakDays,
        quizzesCompleted = quizzesCompleted,
        totalCorrect = totalCorrectAnswers,
        totalQuestions = totalQuestionsAnswered,
        badges = badgesEarned,
        dailyMissionCount = dailyMissionCount,
        praiseStickers = praiseStickers,
        classCode = classCode
    )

    companion object {
        fun fromDomain(profile: LearnerProfile, synced: Boolean): UserProfileProgressEntity =
            UserProfileProgressEntity(
                profileId = profile.id,
                accountUserId = profile.userId,
                displayName = profile.name,
                gradeLevel = profile.gradeLevel,
                role = profile.role,
                classCode = profile.classCode,
                totalPoints = profile.points,
                currentStreakDays = profile.streakDays,
                quizzesCompleted = profile.quizzesCompleted,
                totalCorrectAnswers = profile.totalCorrect,
                totalQuestionsAnswered = profile.totalQuestions,
                dailyMissionCount = profile.dailyMissionCount,
                membershipTier = MembershipTier.fromPoints(profile.points).code,
                badgesEarned = profile.badges,
                praiseStickers = profile.praiseStickers,
                characterCustomization = CharacterCustomizationConfig(
                    species = profile.avatarSpecies,
                    color = profile.avatarColor,
                    accessory = profile.avatarAccessory,
                    frame = profile.avatarFrame
                ),
                updatedAtMillis = System.currentTimeMillis(),
                isSynced = synced
            )
    }
}
