package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProfileRole(val labelId: String) {
    STUDENT("Siswa / Anak"),
    PARENT("Orang Tua"),
    TEACHER("Guru / Sekolah");

    companion object {
        fun fromRaw(raw: String?): ProfileRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class MembershipTier(
    val code: String,
    val title: String,
    val minPoints: Int,
    val perkSummary: String
) {
    PERUNGGU("PERUNGGU", "Bintang Perunggu", 0, "5 modul dasar & 3 kostum ceria"),
    PERAK("PERAK", "Bintang Perak", 300, "Aksesori Kacamata Explorer & Topi Wisuda"),
    EMAS("EMAS", "Bintang Emas", 800, "Mahkota Emas, Latar Galaksi & Bonus +20% XP"),
    BERLIAN("BERLIAN", "Bintang Berlian", 1500, "Semua item eksklusif & Bingkai Berlian Juara");

    companion object {
        fun fromPoints(points: Int): MembershipTier = when {
            points >= 1500 -> BERLIAN
            points >= 800 -> EMAS
            points >= 300 -> PERAK
            else -> PERUNGGU
        }

        fun nextTier(current: MembershipTier): MembershipTier? = when (current) {
            PERUNGGU -> PERAK
            PERAK -> EMAS
            EMAS -> BERLIAN
            BERLIAN -> null
        }

        fun fromCode(code: String?): MembershipTier =
            entries.firstOrNull { it.code == code } ?: PERUNGGU
    }
}

enum class AvatarSpecies(val label: String) {
    STAR("Bintang"),
    CAT("Kucing"),
    DINO("Dino"),
    ROBOT("Robot"),
    OWL("Burung Hantu");

    companion object {
        fun fromRaw(raw: String?): AvatarSpecies =
            entries.firstOrNull { it.name == raw } ?: STAR
    }
}

enum class AvatarColorOption(val label: String, val hex: Long) {
    ORANGE("Mentari", 0xFFFF7A2F),
    TEAL("Samudra", 0xFF0096A6),
    EMERALD("Rimba", 0xFF1EB980),
    INDIGO("Galaksi", 0xFF5E60CE),
    ROSE("Ceria", 0xFFEF476F),
    GOLD("Emas", 0xFFFFB703);

    companion object {
        fun fromRaw(raw: String?): AvatarColorOption =
            entries.firstOrNull { it.name == raw } ?: ORANGE
    }
}

enum class AvatarAccessory(val label: String, val requiredTier: MembershipTier) {
    NONE("Polos", MembershipTier.PERUNGGU),
    GOGGLES("Kacamata", MembershipTier.PERUNGGU),
    BOW("Pita Pelangi", MembershipTier.PERUNGGU),
    GRAD_CAP("Topi Wisuda", MembershipTier.PERAK),
    ANTENNA("Antena Pintar", MembershipTier.PERAK),
    CROWN("Mahkota Emas", MembershipTier.EMAS);

    companion object {
        fun fromRaw(raw: String?): AvatarAccessory =
            entries.firstOrNull { it.name == raw } ?: GOGGLES
    }
}

enum class AvatarFrame(val label: String, val requiredTier: MembershipTier) {
    SKY("Langit Cerah", MembershipTier.PERUNGGU),
    GARDEN("Taman Bunga", MembershipTier.PERUNGGU),
    GALAXY("Luar Angkasa", MembershipTier.PERAK),
    DIAMOND("Berlian Juara", MembershipTier.EMAS);

    companion object {
        fun fromRaw(raw: String?): AvatarFrame =
            entries.firstOrNull { it.name == raw } ?: SKY
    }
}

data class BadgeDefinition(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String
)

val ALL_BADGES = listOf(
    BadgeDefinition("math_master", "Ahli Matematika", "Menyelesaikan modul Matematika Seru", "math"),
    BadgeDefinition("science_explorer", "Penjelajah Sains", "Menyelesaikan modul Sains & Alam", "science"),
    BadgeDefinition("language_star", "Bintang Bahasa", "Menyelesaikan modul Bahasa & Cerita", "language"),
    BadgeDefinition("nusantara_hero", "Cinta Nusantara", "Menyelesaikan modul Nusantara & Dunia", "world"),
    BadgeDefinition("logic_architect", "Arsitek Logika", "Menyelesaikan modul Logika & Koding", "logic"),
    BadgeDefinition("perfect_score", "Nilai Sempurna!", "Menjawab 100% benar dalam satu kuis", "perfect"),
    BadgeDefinition("streak_3", "Rajin 3 Hari", "Belajar rutin 3 hari berturut-turut", "streak"),
    BadgeDefinition("live_champ", "Bintang Live Arena", "Ikut serta dalam Live Game Interaktif", "live"),
    BadgeDefinition("community_friend", "Sahabat Komunitas", "Berbagi cerita atau tips di Komunitas", "community")
)

val PRAISE_STICKER_PRESETS = listOf(
    "Hebat Sekali!",
    "Pantang Menyerah!",
    "Bintang Hari Ini!",
    "Ayah & Ibu Bangga!",
    "Makin Pintar!"
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Keluarga Bintang",
    val activeLearnerId: String = "",
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 16,
    val reminderMinute: Int = 30,
    val weeklyGoalStars: Int = 300,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearnerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Bintang Cilik",
    val gradeLevel: String = "Kelas 3 SD",
    val role: String = ProfileRole.STUDENT.name,
    val avatarSpecies: String = AvatarSpecies.STAR.name,
    val avatarColor: String = AvatarColorOption.ORANGE.name,
    val avatarAccessory: String = AvatarAccessory.GOGGLES.name,
    val avatarFrame: String = AvatarFrame.SKY.name,
    val points: Int = 0,
    val streakDays: Int = 1,
    val quizzesCompleted: Int = 0,
    val totalCorrect: Int = 0,
    val totalQuestions: Int = 0,
    val badges: List<String> = emptyList(),
    val dailyMissionCount: Int = 0,
    val praiseStickers: List<String> = emptyList(),
    val classCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalQuestions <= 0) 0 else ((totalCorrect * 100) / totalQuestions).coerceIn(0, 100)

    val membershipTier: MembershipTier
        get() = MembershipTier.fromPoints(points)
}

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val learnerId: String = "",
    val learnerName: String = "",
    val moduleId: String = "",
    val moduleTitle: String = "",
    val score: Int = 0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 1,
    val durationSeconds: Int = 0,
    val monthKey: String = "2026-11",
    val offlineRecorded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalQuestions <= 0) 0 else ((correctCount * 100) / totalQuestions).coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val learnerId: String = "",
    val nickname: String = "",
    val avatarSpecies: String = AvatarSpecies.STAR.name,
    val avatarColor: String = AvatarColorOption.ORANGE.name,
    val avatarAccessory: String = AvatarAccessory.GOGGLES.name,
    val tier: String = MembershipTier.PERUNGGU.code,
    val points: Int = 0,
    val streakDays: Int = 1,
    val badgesCount: Int = 0,
    val classCode: String? = null,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorRole: String = ProfileRole.STUDENT.name,
    val avatarSpecies: String = AvatarSpecies.STAR.name,
    val avatarColor: String = AvatarColorOption.ORANGE.name,
    val category: String = "Tips Belajar",
    val title: String = "",
    val body: String = "",
    val likesCount: Int = 0,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Classroom(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val className: String = "",
    val schoolName: String = "",
    val classCode: String = "",
    val studentCount: Int = 0,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teacherId: String = "",
    val classCode: String = "",
    val learnerName: String = "",
    val avatarSpecies: String = AvatarSpecies.STAR.name,
    val avatarColor: String = AvatarColorOption.ORANGE.name,
    val points: Int = 0,
    val accuracyPercent: Int = 0,
    val quizzesCompleted: Int = 0,
    val streakDays: Int = 0,
    val lastModuleTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LiveRoomStatus {
    WAITING, ACTIVE, FINISHED;

    companion object {
        fun fromRaw(raw: String?): LiveRoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

@Keep
@IgnoreExtraProperties
data class LiveRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val roomCode: String = "",
    val moduleId: String = "math",
    val moduleTitle: String = "Matematika Seru",
    val status: String = LiveRoomStatus.WAITING.name,
    val currentQuestionIndex: Int = 0,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val nickname: String = "",
    val avatarSpecies: String = AvatarSpecies.STAR.name,
    val avatarColor: String = AvatarColorOption.ORANGE.name,
    val score: Int = 0,
    val answeredCount: Int = 0,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
