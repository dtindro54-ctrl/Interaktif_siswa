package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.LearnerProfile
import com.example.model.QuizAttempt

@Entity(tableName = "local_learners")
data class LocalLearnerEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val gradeLevel: String,
    val role: String,
    val avatarSpecies: String,
    val avatarColor: String,
    val avatarAccessory: String,
    val avatarFrame: String,
    val points: Int,
    val streakDays: Int,
    val quizzesCompleted: Int,
    val totalCorrect: Int,
    val totalQuestions: Int,
    val badgesCsv: String,
    val dailyMissionCount: Int,
    val praiseStickersCsv: String,
    val classCode: String?,
    val synced: Boolean
) {
    fun toDomain(): LearnerProfile = LearnerProfile(
        id = id,
        userId = userId,
        name = name,
        gradeLevel = gradeLevel,
        role = role,
        avatarSpecies = avatarSpecies,
        avatarColor = avatarColor,
        avatarAccessory = avatarAccessory,
        avatarFrame = avatarFrame,
        points = points,
        streakDays = streakDays,
        quizzesCompleted = quizzesCompleted,
        totalCorrect = totalCorrect,
        totalQuestions = totalQuestions,
        badges = badgesCsv.split("|").filter { it.isNotBlank() },
        dailyMissionCount = dailyMissionCount,
        praiseStickers = praiseStickersCsv.split("|").filter { it.isNotBlank() },
        classCode = classCode
    )

    companion object {
        fun fromDomain(profile: LearnerProfile, synced: Boolean): LocalLearnerEntity =
            LocalLearnerEntity(
                id = profile.id,
                userId = profile.userId,
                name = profile.name,
                gradeLevel = profile.gradeLevel,
                role = profile.role,
                avatarSpecies = profile.avatarSpecies,
                avatarColor = profile.avatarColor,
                avatarAccessory = profile.avatarAccessory,
                avatarFrame = profile.avatarFrame,
                points = profile.points,
                streakDays = profile.streakDays,
                quizzesCompleted = profile.quizzesCompleted,
                totalCorrect = profile.totalCorrect,
                totalQuestions = profile.totalQuestions,
                badgesCsv = profile.badges.joinToString("|"),
                dailyMissionCount = profile.dailyMissionCount,
                praiseStickersCsv = profile.praiseStickers.joinToString("|"),
                classCode = profile.classCode,
                synced = synced
            )
    }
}

@Entity(tableName = "local_quiz_attempts")
data class LocalQuizAttemptEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val learnerId: String,
    val learnerName: String,
    val moduleId: String,
    val moduleTitle: String,
    val score: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val monthKey: String,
    val offlineRecorded: Boolean,
    val createdAtMillis: Long,
    val synced: Boolean
) {
    fun toDomain(): QuizAttempt = QuizAttempt(
        id = id,
        userId = userId,
        learnerId = learnerId,
        learnerName = learnerName,
        moduleId = moduleId,
        moduleTitle = moduleTitle,
        score = score,
        correctCount = correctCount,
        totalQuestions = totalQuestions,
        durationSeconds = durationSeconds,
        monthKey = monthKey,
        offlineRecorded = offlineRecorded
    )
}
