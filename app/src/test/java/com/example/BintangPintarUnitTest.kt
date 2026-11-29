package com.example

import com.example.data.local.CharacterCustomizationConfig
import com.example.data.local.LocalLearnerEntity
import com.example.data.local.LocalQuizAttemptEntity
import com.example.data.local.RoomTypeConverters
import com.example.data.local.UserProfileProgressEntity
import com.example.model.ALL_BADGES
import com.example.model.AvatarAccessory
import com.example.model.AvatarColorOption
import com.example.model.AvatarFrame
import com.example.model.AvatarSpecies
import com.example.model.CurriculumCatalog
import com.example.model.LearnerProfile
import com.example.model.LiveRoomStatus
import com.example.model.MembershipTier
import com.example.model.PRAISE_STICKER_PRESETS
import com.example.model.ProfileRole
import com.example.model.QuizAttempt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BintangPintarUnitTest {

    @Test
    fun curriculumCatalog_hasFiveCompleteModulesWithValidQuestionsAndBadges() {
        val modules = CurriculumCatalog.modules
        assertEquals(5, modules.size)
        val badgeIds = ALL_BADGES.map { it.id }.toSet()

        modules.forEach { module ->
            assertTrue("Module ${module.id} must have at least 6 questions", module.questions.size >= 6)
            assertTrue("Module ${module.id} badge must exist in ALL_BADGES", badgeIds.contains(module.badgeId))
            module.questions.forEach { q ->
                assertTrue("Question prompt cannot be blank", q.prompt.isNotBlank())
                assertTrue("Fun fact cannot be blank", q.funFact.isNotBlank())
                assertEquals("Each question must have 4 answer options", 4, q.options.size)
                assertTrue("correctIndex must be within 0..3", q.correctIndex in q.options.indices)
            }
        }
        assertEquals("math", CurriculumCatalog.findModule("unknown_id").id)
        assertEquals("logic", CurriculumCatalog.findModule("logic").id)
    }

    @Test
    fun membershipTier_andLearnerAccuracy_computeCorrectly() {
        assertEquals(MembershipTier.PERUNGGU, MembershipTier.fromPoints(0))
        assertEquals(MembershipTier.PERAK, MembershipTier.fromPoints(300))
        assertEquals(MembershipTier.EMAS, MembershipTier.fromPoints(800))
        assertEquals(MembershipTier.BERLIAN, MembershipTier.fromPoints(1500))
        assertEquals(MembershipTier.PERAK, MembershipTier.nextTier(MembershipTier.PERUNGGU))
        assertNull(MembershipTier.nextTier(MembershipTier.BERLIAN))

        val learner = LearnerProfile(
            name = "Raka",
            points = 850,
            totalCorrect = 9,
            totalQuestions = 10
        )
        assertEquals(90, learner.accuracyPercent)
        assertEquals(MembershipTier.EMAS, learner.membershipTier)

        val attempt = QuizAttempt(correctCount = 5, totalQuestions = 6)
        assertEquals(83, attempt.accuracyPercent)
    }

    @Test
    fun offlineRoomEntities_roundTripDomainModelsLosslessly() {
        val original = LearnerProfile(
            id = "learner_utama",
            userId = "uid_123",
            name = "Nadia",
            gradeLevel = "Kelas 4 SD",
            role = ProfileRole.STUDENT.name,
            avatarSpecies = AvatarSpecies.DINO.name,
            avatarColor = AvatarColorOption.EMERALD.name,
            avatarAccessory = AvatarAccessory.CROWN.name,
            avatarFrame = AvatarFrame.DIAMOND.name,
            points = 1200,
            streakDays = 5,
            quizzesCompleted = 10,
            totalCorrect = 54,
            totalQuestions = 60,
            badges = listOf("math_master", "perfect_score", "streak_3"),
            dailyMissionCount = 3,
            praiseStickers = listOf(PRAISE_STICKER_PRESETS.first()),
            classCode = "SD5A"
        )

        val entity = LocalLearnerEntity.fromDomain(original, synced = false)
        val restored = entity.toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.points, restored.points)
        assertEquals(original.badges, restored.badges)
        assertEquals(original.praiseStickers, restored.praiseStickers)
        assertEquals(original.classCode, restored.classCode)

        val attemptEntity = LocalQuizAttemptEntity(
            id = "att_1",
            userId = "uid_123",
            learnerId = "learner_utama",
            learnerName = "Nadia",
            moduleId = "science",
            moduleTitle = "Sains & Alam",
            score = 150,
            correctCount = 6,
            totalQuestions = 6,
            durationSeconds = 55,
            monthKey = "2026-11",
            offlineRecorded = true,
            createdAtMillis = 1_700_000_000_000L,
            synced = false
        )
        val attemptDomain = attemptEntity.toDomain()
        assertEquals(100, attemptDomain.accuracyPercent)
        assertTrue(attemptDomain.offlineRecorded)
    }

    @Test
    fun enumSafeDeserialization_fallsBackWithoutCrashingOnUnknownValues() {
        assertEquals(ProfileRole.STUDENT, ProfileRole.fromRaw("UNKNOWN_ROLE"))
        assertEquals(AvatarSpecies.STAR, AvatarSpecies.fromRaw("UNKNOWN_SPECIES"))
        assertEquals(AvatarColorOption.ORANGE, AvatarColorOption.fromRaw("UNKNOWN_COLOR"))
        assertEquals(AvatarAccessory.GOGGLES, AvatarAccessory.fromRaw("UNKNOWN_ACC"))
        assertEquals(AvatarFrame.SKY, AvatarFrame.fromRaw("UNKNOWN_FRAME"))
        assertEquals(MembershipTier.PERUNGGU, MembershipTier.fromCode("UNKNOWN_TIER"))
        assertEquals(LiveRoomStatus.WAITING, LiveRoomStatus.fromRaw("UNKNOWN_STATUS"))
    }

    @Test
    fun roomTypeConverters_andUserProfileProgressEntity_preserveBadgesAndCharacterCustomization() {
        val converters = RoomTypeConverters()
        assertEquals("", converters.fromStringList(emptyList()))
        assertEquals(emptyList<String>(), converters.toStringList(""))
        assertEquals(listOf("math_master"), converters.toStringList(converters.fromStringList(listOf("math_master"))))

        val badges = listOf("math_master", "science_explorer", "streak_3")
        val encoded = converters.fromStringList(badges)
        assertEquals(badges, converters.toStringList(encoded))

        val original = LearnerProfile(
            id = "learner_bintang",
            userId = "uid_999",
            name = "Alya",
            gradeLevel = "Kelas 5 SD",
            role = ProfileRole.STUDENT.name,
            avatarSpecies = AvatarSpecies.OWL.name,
            avatarColor = AvatarColorOption.INDIGO.name,
            avatarAccessory = AvatarAccessory.GRAD_CAP.name,
            avatarFrame = AvatarFrame.DIAMOND.name,
            points = 1650,
            streakDays = 7,
            quizzesCompleted = 14,
            totalCorrect = 78,
            totalQuestions = 84,
            badges = badges,
            dailyMissionCount = 4,
            praiseStickers = listOf(PRAISE_STICKER_PRESETS.first()),
            classCode = "SD5B"
        )

        val entity = UserProfileProgressEntity.fromDomain(original, synced = true)
        assertEquals(original.id, entity.profileId)
        assertEquals(original.userId, entity.accountUserId)
        assertEquals(badges, entity.badgesEarned)
        assertEquals(
            CharacterCustomizationConfig(
                species = AvatarSpecies.OWL.name,
                color = AvatarColorOption.INDIGO.name,
                accessory = AvatarAccessory.GRAD_CAP.name,
                frame = AvatarFrame.DIAMOND.name
            ),
            entity.characterCustomization
        )
        assertEquals(MembershipTier.BERLIAN.code, entity.membershipTier)
        assertTrue(entity.isSynced)

        val restored = entity.toDomain()
        assertEquals(original.id, restored.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.points, restored.points)
        assertEquals(original.streakDays, restored.streakDays)
        assertEquals(original.badges, restored.badges)
        assertEquals(original.avatarSpecies, restored.avatarSpecies)
        assertEquals(original.avatarColor, restored.avatarColor)
        assertEquals(original.avatarAccessory, restored.avatarAccessory)
        assertEquals(original.avatarFrame, restored.avatarFrame)
        assertEquals(original.classCode, restored.classCode)
    }
}
